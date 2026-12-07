# 01 — Multi-Tenant PostgreSQL Schema & Relational Integrity (9 Tables)

[<- ADR Decisions](../01-system-design/04-adr-decisions.md) | [Index](../README.md) | Next: [Indexing, Queries & Flyway ->](./02-indexing-queries-and-flyway.md)

---

## 1. Multi-Tenant Nine-Table Architecture

The schema separates **Platform Reference Data** (`markets`), **Tenant Root & Identity** (`tenants`, `advisors`, `refresh_tokens`), **Tenant Actuarial & Commercial State** (`tariff_plans`, `leads`, `lead_events`), and **Tenant Reliability Queues** (`outbox_messages`, `idempotency_records`).

```mermaid
erDiagram
    MARKETS ||--o{ TENANTS : "default_market (RESTRICT)"
    TENANTS ||--o{ TARIFF_PLANS : "owns (RESTRICT)"
    TENANTS ||--o{ ADVISORS : "employs (RESTRICT)"
    TENANTS ||--o{ LEADS : "owns (RESTRICT)"
    ADVISORS ||--o{ REFRESH_TOKENS : "sessions (CASCADE)"
    TARIFF_PLANS ||--o{ LEADS : "(id, tenant_id, country, tier) composite FK"
    ADVISORS ||--o{ LEADS : "(id, tenant_id) composite FK"
    LEADS ||--|{ LEAD_EVENTS : "(id, tenant_id) audit (CASCADE)"
    LEADS ||--o{ OUTBOX_MESSAGES : "(id, tenant_id) notify (CASCADE)"

    TENANTS {
        uuid id PK
        varchar slug UK "URL-safe brokerage slug"
        varchar name
        varchar default_country_code FK
        boolean active
        timestamptz created_at
        timestamptz updated_at
    }

    MARKETS {
        varchar country_code PK "BJ | CI | SN | CM | GH"
        varchar country_name
        varchar currency "XOF | XAF | GHS"
        smallint currency_minor_units "0 or 2"
        varchar dial_prefix "+229..+233"
        varchar timezone
        boolean active
    }

    TARIFF_PLANS {
        uuid id PK
        uuid tenant_id FK
        varchar country_code FK
        varchar coverage_tier "ESSENTIAL | BALANCED | COMPREHENSIVE"
        int plan_version ">= 1"
        numeric base_monthly_amount
        numeric dependent_monthly_amount
        numeric age_band_30_54_factor
        numeric age_band_55_plus_factor
        numeric family_discount_pct
        boolean active "Partial UNIQUE per (tenant, country, tier)"
        timestamptz effective_from
    }

    ADVISORS {
        uuid id PK
        uuid tenant_id FK
        varchar email UK "Lowercase enforced"
        varchar password_hash "BCrypt (cost 12)"
        varchar full_name
        varchar role "ADVISOR | SUPERVISOR"
        varchar primary_country_code FK
        boolean active
        timestamptz created_at
        timestamptz updated_at
    }

    REFRESH_TOKENS {
        uuid id PK
        uuid tenant_id FK
        uuid advisor_id FK
        varchar token_hash UK "SHA-256 of opaque token"
        timestamptz expires_at
        timestamptz revoked_at
        timestamptz created_at
    }

    LEADS {
        uuid id PK
        uuid tenant_id FK
        varchar tracking_token UK "Public status token (no PII)"
        varchar country_code FK
        uuid tariff_plan_id FK
        varchar coverage_tier
        varchar currency
        varchar full_name
        varchar phone_e164 "Strict E.164"
        varchar preferred_channel "WHATSAPP | PHONE_CALL"
        varchar email
        smallint birth_year
        smallint dependents_count
        numeric estimated_monthly_premium
        varchar status "NEW..CONVERTED/LOST"
        uuid assigned_advisor_id FK
        timestamptz assigned_at
        timestamptz first_contacted_at
        timestamptz next_callback_at
        text notes
        bigint version "JPA @Version"
        timestamptz created_at
        timestamptz updated_at
    }

    LEAD_EVENTS {
        uuid id PK
        uuid tenant_id FK
        uuid lead_id FK
        uuid actor_advisor_id FK
        varchar event_type "CREATED | ASSIGNED | REASSIGNED | STATUS_CHANGED | NOTE_ADDED"
        varchar previous_status
        varchar new_status
        varchar note
        timestamptz occurred_at
    }

    OUTBOX_MESSAGES {
        uuid id PK
        uuid tenant_id FK
        uuid lead_id FK
        varchar event_type
        varchar channel "WHATSAPP | SMS"
        jsonb payload
        varchar status "PENDING | SENT | FAILED"
        smallint attempt_count
        timestamptz next_attempt_at
        varchar last_error
        timestamptz created_at
        timestamptz processed_at
    }

    IDEMPOTENCY_RECORDS {
        uuid tenant_id PK
        varchar idempotency_key PK "Composite PK (tenant_id, idempotency_key)"
        varchar endpoint
        varchar request_hash "SHA-256"
        smallint response_status
        jsonb response_body
        uuid created_lead_id FK
        timestamptz created_at
        timestamptz expires_at
    }
```

---

## 2. Engine-Enforced Cross-Tenant & Financial Invariants

1. **Composite Cross-Tenant Foreign Keys (Zero Cross-Tenant Reference Leak):**
   ```sql
   CONSTRAINT fk_leads_tariff_tenant_country_tier
       FOREIGN KEY (tariff_plan_id, tenant_id, country_code, coverage_tier)
       REFERENCES tariff_plans (id, tenant_id, country_code, coverage_tier) ON DELETE RESTRICT,

   CONSTRAINT fk_leads_assigned_advisor_tenant
       FOREIGN KEY (assigned_advisor_id, tenant_id)
       REFERENCES advisors (id, tenant_id) ON DELETE RESTRICT
   ```
   PostgreSQL guarantees that a lead belonging to Tenant A can **never** reference a tariff plan or advisor belonging to Tenant B.
2. **Tenant-Scoped Active Tariff Uniqueness:**
   ```sql
   CREATE UNIQUE INDEX uq_tariff_plans_active_tenant_market_tier
       ON tariff_plans (tenant_id, country_code, coverage_tier)
       WHERE active = TRUE;
   ```
3. **Tenant-Scoped Idempotency (`PRIMARY KEY (tenant_id, idempotency_key)`):** Prevents key collisions or side-channel probing across distinct brokerage agencies.
4. **Zero-Decimal CFA Franc & E.164 Phone Integrity:** `chk_leads_zero_decimal_currencies` rejects fractional `XOF`/`XAF` amounts, while `chk_leads_phone_e164` enforces strict E.164 phone numbers.

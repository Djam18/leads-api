# 02 — Indexing Strategy, Keyset & SKIP LOCKED Queries & Flyway Rules

[<- Schema & Integrity](./01-schema-and-integrity.md) | [Index](../README.md) | Next: [REST Contract & Errors ->](../03-api-design/01-rest-contract-and-errors.md)

---

## 1. Precision Index Catalog

Every composite B-Tree index orders columns as **Equality Predicates -> Sort / Range Columns -> Unique Tie-Breaker (`id DESC`)**, enabling pure index scans with zero `Sort` nodes. Partial indexes (`WHERE ...`) keep index trees compact and minimize write amplification during high-volume public ingestion.

| Index Name | Table & Definition | Workload Served & Engineering Rationale |
| :--- | :--- | :--- |
| `uq_tariff_plans_active_market_tier` | `UNIQUE (country_code, coverage_tier) WHERE active = TRUE` on `tariff_plans` | **Partial unique index**: allows unlimited historical rate versions (`active = FALSE`) while guaranteeing at most one active plan per market and tier |
| `advisors_email_key` | `UNIQUE (email)` on `advisors` | `O(log N)` login lookup on `POST /api/v1/auth/login` |
| `idx_leads_country_status_cursor` | `(country_code, status, created_at DESC, id DESC)` on `leads` | Regional advisor queue filtered by market and status (`country_code = 'BJ' AND status = 'NEW'`) |
| `idx_leads_status_cursor` | `(status, created_at DESC, id DESC)` on `leads` | Cross-market queue filtered by status (`status = 'NEW'`) |
| `idx_leads_all_cursor` | `(created_at DESC, id DESC)` on `leads` | Supervisor global queue across all markets and statuses |
| `idx_leads_advisor_status_cursor` | `(assigned_advisor_id, status, updated_at DESC, id DESC) WHERE assigned_advisor_id IS NOT NULL` on `leads` | **Partial B-Tree index**: excludes unassigned `NEW` leads, speeding up `"My Assigned Leads"` without taxing public lead inserts |
| `idx_leads_country_phone_recent` | `(country_code, phone_e164, created_at DESC)` on `leads` | Fast repeat-caller detection and lookup by E.164 phone number |
| `idx_lead_events_lead_occurred` | `(lead_id, occurred_at ASC, id ASC)` on `lead_events` | Ordered timeline fetch for `GET /api/v1/leads/{id}` |
| `idx_outbox_pending_due` | `(next_attempt_at ASC) WHERE status = 'PENDING'` on `outbox_messages` | **Partial queue index**: keeps outbox polling constant-time even as millions of historical `SENT` rows accumulate |
| `idx_idempotency_expires_at` | `(expires_at)` on `idempotency_records` | Bounded TTL cleanup (`DELETE ... WHERE expires_at < NOW()`) without table scans |

---

## 2. Critical SQL Query Patterns

### A. Composite Keyset Pagination (`GET /api/v1/leads?countryCode=BJ&status=NEW&limit=20`)

Fetching `limit + 1` rows (`21`) computes `hasMore` without running `COUNT(*)`:

```sql
SELECT id, country_code, tariff_plan_id, full_name, phone_e164, preferred_channel,
       coverage_tier, estimated_monthly_premium, currency, status,
       assigned_advisor_id, assigned_at, first_contacted_at, version, created_at
FROM leads
WHERE country_code = :countryCode
  AND status = :status
  AND (created_at, id) < (:cursorCreatedAt, :cursorId)
ORDER BY created_at DESC, id DESC
LIMIT :limitPlusOne;
```

* **Target `EXPLAIN (ANALYZE, BUFFERS)` plan:** `Limit -> Index Scan using idx_leads_country_status_cursor on leads` (`0` Sort nodes, `0` Seq Scans).

### B. Multi-Worker Outbox Claim (`OutboxRelayWorker`)

```sql
SELECT id, lead_id, event_type, channel, payload, attempt_count
FROM outbox_messages
WHERE status = 'PENDING'
  AND next_attempt_at <= :now
ORDER BY next_attempt_at ASC
LIMIT 20
FOR UPDATE SKIP LOCKED;
```

* **Target `EXPLAIN` plan:** `Limit -> LockRows -> Index Scan using idx_outbox_pending_due`. Concurrent API replicas skip already-locked rows immediately with zero blocking.

---

## 3. Flyway Migration Governance

* **Strict Schema Validation:** Hibernate runs with `spring.jpa.hibernate.ddl-auto=validate`; Flyway owns 100% of DDL (`V1__init_schema.sql`, `V2__seed_markets_tariffs_and_advisors.sql`).
* **Immutable History & Zero-Downtime Discipline:** Committed migrations are never modified. Schema changes follow *expand -> dual-read/write deploy -> batch backfill -> contract* across distinct migrations, using `CREATE INDEX CONCURRENTLY` for large live tables in production.

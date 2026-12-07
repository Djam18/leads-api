# 03 — Concurrency, Idempotency, Transactional Outbox & Resilience

[<- Capacity & Architecture](./02-capacity-and-architecture.md) | [Index](../README.md) | Next: [ADR Decisions ->](./04-adr-decisions.md)

---

## 1. Optimistic Concurrency Control (`@Version`)

Every lead representation includes its integer `version`. Claiming or updating a lead requires sending that `version` back:

```mermaid
sequenceDiagram
    participant A as Advisor Cotonou
    participant B as Advisor Abidjan
    participant API as LeadService
    participant DB as PostgreSQL 16

    Note over A,B: Both load Lead #42 (BJ, 18 500 XOF, status = NEW, version = 0)
    par Simultaneous Claim Requests
        A->>API: POST /api/v1/leads/42/assign { "version": 0 }
        B->>API: POST /api/v1/leads/42/assign { "version": 0 }
    end
    API->>DB: Tx A: UPDATE leads SET status='ASSIGNED', assigned_advisor_id=A, version=1 WHERE id=42 AND version=0
    DB-->>API: 1 row updated (Tx A inserts LeadEvent ASSIGNED & commits)
    API-->>A: 200 OK (version = 1)
    API->>DB: Tx B: UPDATE leads SET status='ASSIGNED', assigned_advisor_id=B, version=1 WHERE id=42 AND version=0
    DB-->>API: 0 rows updated -> ObjectOptimisticLockingFailureException
    API-->>B: 409 Conflict (application/problem+json)
```

---

## 2. Atomic Idempotency + Transactional Outbox on Lead Ingestion

To keep `POST /api/v1/leads` both **duplicate-proof under 3G/4G retries** and **isolated from slow external WhatsApp/SMS gateways**, four writes happen atomically inside one PostgreSQL transaction, while external delivery happens asynchronously:

```mermaid
sequenceDiagram
    participant Client as Mobile Prospect
    participant API as LeadService
    participant DB as PostgreSQL 16
    participant Worker as OutboxRelayWorker
    participant WA as WhatsApp / SMS Gateway

    Client->>API: POST /api/v1/leads (Idempotency-Key: K1, Payload P)
    API->>DB: Check idempotency_records WHERE idempotency_key = K1
    alt First request for K1
        API->>DB: Single ACID Tx:<br/>1. INSERT leads (tariff_plan_id snapshot)<br/>2. INSERT lead_events (CREATED)<br/>3. INSERT outbox_messages (PENDING)<br/>4. INSERT idempotency_records (K1, hash(P), 201, body)
        DB-->>API: Commit (< 15 ms)
        API-->>Client: 201 Created
    else Duplicate retry (same K1 & same hash)
        API-->>Client: 201 Created (Replay stored JSON, 0 new rows, 0 duplicate WhatsApp messages)
    else Key misused (same K1 & different hash)
        API-->>Client: 422 Unprocessable Content (RFC 7807)
    end

    loop Async Poll (SELECT ... FOR UPDATE SKIP LOCKED LIMIT 20)
        Worker->>DB: Claim due PENDING outbox_messages
        Worker->>WA: Send WhatsApp/SMS confirmation (outside DB Tx, 3s timeout)
        alt Delivery 2xx
            Worker->>DB: Mark status = 'SENT', processed_at = NOW()
        else Transient Failure (attempt < 5)
            Worker->>DB: Increment attempt_count, next_attempt_at = NOW() + backoff_with_jitter
        else Poison / Exhausted (attempt == 5)
            Worker->>DB: Mark status = 'FAILED' (Dead-Letter visible to Supervisors)
        end
    end
```

### Why `FOR UPDATE SKIP LOCKED` Matters

If two API containers run `OutboxRelayWorker` concurrently, `FOR UPDATE SKIP LOCKED` ensures Container 2 immediately skips rows locked by Container 1 instead of blocking or double-sending the same WhatsApp confirmation.

---

## 3. Edge Rate Limiting & Bulkhead Timeouts

* **Token-Bucket Quotas (`RateLimitFilter`):**
  * `POST /api/v1/auth/login`: `5 req / 60 s / IP`
  * `POST /api/v1/leads`: `10 req / 60 s / IP`
  * `POST /api/v1/quotes/simulate`: `30 req / 60 s / IP`
  * Authenticated `/api/v1/leads/**`: `120 req / 60 s / advisorId`
  * Exhausted buckets fail fast with `429 Too Many Requests` (RFC 7807) + `Retry-After`.
* **Bounded Resource Pools:** HikariCP connection acquisition (`3 s`), MVC request processing, and outbound gateway timeouts (`3 s` connect/read) are strictly bounded so downstream slowness cannot cause thread-pool starvation.

---

## 4. Production Anti-Patterns Explicitly Prevented

| Anti-Pattern | Prevention in `leads-api` |
| :--- | :--- |
| **Hardcoded currencies / tariffs in code** | Database-driven `markets` (`XOF`, `XAF`, `GHS`) and versioned `tariff_plans` |
| **Fractional amounts on zero-decimal CFA Francs** | `currency_minor_units` rounding + SQL `CHECK (... = trunc(...))` for `XOF`/`XAF` |
| **Historical quote corruption on tariff change** | Immutable `tariff_plan_id` FK (`ON DELETE RESTRICT`) + stored `estimated_monthly_premium` |
| **External HTTP calls inside `@Transactional`** | Transactional Outbox (`outbox_messages`) + async `SKIP LOCKED` relay worker |
| **`OFFSET` pagination lag & duplicate rows** | Composite keyset cursor `(created_at DESC, id DESC)` |
| **DB hammering on public pricing sliders** | Read-through Caffeine cache + `ETag` / `304 Not Modified` on `GET /api/v1/markets` |
| **IDOR / BOLA across sales advisors** | `UUID` keys + service-layer ABAC ownership check (`assignedAdvisorId == actorId`) |
| **Leaking prospect phone/email in logs or caches** | `Cache-Control: no-store` + masked E.164 logging (`+229******1890`) |

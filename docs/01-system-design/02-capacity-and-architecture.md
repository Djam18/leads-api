# 02 — Capacity Estimation, Caching & System Architecture

[<- Context & Requirements](./01-context-and-requirements.md) | [Index](../README.md) | Next: [Concurrency, Outbox & Resilience ->](./03-concurrency-idempotency-resilience.md)

---

## 1. Workload Asymmetry & Back-of-the-Envelope Math

Sizing models a regional brokerage operating across **5 African markets** (`BJ`, `CI`, `SN`, `CM`, `GH`) with **80 concurrent advisors** and mobile social/WhatsApp ad campaigns generating sharp daytime bursts.

### Read/Write Asymmetry (`10:1` Simulation-to-Submission Ratio)

* **Market Metadata & Quote Simulations (`GET /markets`, `POST /quotes/simulate`):** `60,000 / day` (**peak campaign burst `70 RPS`**). Every landing-page visitor tweaks coverage tiers and dependent counts 4–6 times before submitting.
* **Lead Submissions (`POST /leads`):** `6,000 / day` (**peak burst `15 RPS`**). Each new lead writes `1` row each to `leads`, `lead_events`, `idempotency_records`, and `outbox_messages` in a single local ACID transaction.
* **Advisor Floor Reads & Updates:** `80` active advisors polling/paginating and claiming leads -> **peak `25 RPS` reads** and **`8 RPS` writes**.
* **Aggregate Peak Throughput:** **~`95 RPS` reads/simulations** and **~`23 TPS` database writes**.

### 3-Year Storage Projection

| Table | Avg Row Size (incl. indexes) | Annual Growth | 3-Year Footprint |
| :--- | :--- | :--- | :--- |
| `markets` & `tariff_plans` | `< 1 KB` | `< 200` versioned rows | `< 1 MB` (100% cache-resident) |
| `advisors` | `~0.6 KB` | `< 500` rows | `< 1 MB` |
| `leads` | `~1.1 KB` | `2,190,000` rows | **~`7.2 GB`** |
| `lead_events` | `~0.5 KB` (~4 events/lead) | `8,760,000` rows | **~`13.1 GB`** |
| `outbox_messages` | `~0.9 KB` (archived/purged after 14d `SENT`) | Rolling `84,000` rows | **~`80 MB` steady state** |
| `idempotency_records` | `~1.2 KB` (24h TTL purged hourly) | Rolling `6,000` rows | **~`8 MB` steady state** |

**Total 3-year footprint:** **~`20.5 GB`**. The active hot working set (last 30 days of leads + B-Tree indexes, `< 450 MB`) fits entirely inside PostgreSQL `shared_buffers` on a single `2 vCPU / 4 GB RAM` primary node.

---

## 2. Caching Strategy (Eliminating Redundant Tariff Reads)

Because `markets` (`5` rows) and active `tariff_plans` (`15` rows: 5 markets x 3 tiers) change at most a few times per quarter—while `POST /quotes/simulate` runs up to `70 RPS`—hitting PostgreSQL on every simulation is wasteful:

1. **Application Read-Through Cache (Caffeine):** Active `markets` and `tariff_plans` are cached in memory (`TTL = 10 min`, max `500` entries) keyed by `(countryCode, coverageTier)`. Cache hit ratio exceeds `99.9%`, keeping quote simulation CPU-only (`< 1 ms`).
2. **HTTP Conditional Caching (`ETag`):** `GET /api/v1/markets` computes a deterministic weak/strong `ETag` from the active tariff versions and emits `Cache-Control: public, max-age=300, stale-while-revalidate=60`. Returning visitors receive `304 Not Modified` with zero payload transfer over mobile data.
3. **Private / PII Endpoints (`Cache-Control: no-store`):** All `/api/v1/leads/**` and `/api/v1/auth/**` endpoints strictly forbid browser and proxy caching.

---

## 3. Right-Sized Topology (Stateless Modular Monolith)

At `~23 TPS` peak writes and `< 21 GB` 3-year storage, splitting into microservices or running a Kafka cluster would introduce distributed failure modes and operational cost without improving throughput.

```mermaid
flowchart TB
    Client["Mobile & Desktop Browsers (Next.js 15)"]
    subgraph App["Stateless Spring Boot 3.4 Modular Monolith (1..N Replicas)"]
        MarketMod["market & quote\n(Caffeine Cache + BigDecimal)"]
        AuthMod["auth & advisor\n(Stateless JWT + ABAC)"]
        LeadMod["lead\n(@Version, Idempotency, Audit)"]
        OutboxMod["notification\n(SKIP LOCKED Outbox Relay)"]
    end
    PG[("PostgreSQL 16 Primary\n(ACID + Partial/Composite B-Tree Indexes)")]

    Client -->|"HTTPS /api/v1"| App
    MarketMod & AuthMod & LeadMod & OutboxMod -->|"HikariCP"| PG
```

---

## 4. CAP Trade-Offs & Horizontal Scaling Triggers

* **CAP Positioning (`CP` on State Mutations):** Lead deduplication and advisor assignment require linearizable single-primary consistency. Conflicting writes fail fast (`409` / `503`) rather than diverging across eventually consistent replicas.
* **Multi-Replica Readiness (`N > 1` API Containers):**
  * JWT validation is stateless.
  * `@Version` and `idempotency_records` coordinate safely through PostgreSQL ACID constraints.
  * Outbox workers coordinate safely through PostgreSQL `FOR UPDATE SKIP LOCKED`.
  * When scaling beyond `1` API replica, only `RateLimitFilter` buckets and tariff cache invalidation shift from local memory to **Redis**.

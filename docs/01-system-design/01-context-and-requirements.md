# 01 — Domain Context, African Market Realities & Requirements

[Back to Documentation Index](../README.md) | Next: [Capacity & Architecture ->](./02-capacity-and-architecture.md)

---

## 1. Business & Regional Operational Context

Health-insurance penetration across West and Central Africa (`BJ` Benin, `CI` Cote d'Ivoire, `SN` Senegal, `CM` Cameroon, `GH` Ghana) relies heavily on mobile digital acquisition paired with human advisor follow-up over **WhatsApp** and voice calls. Prospects simulate family or individual monthly coverage online and request a callback; advisors on a regional brokerage floor compete to claim and contact fresh leads within minutes (**Speed-to-Lead**).

Building this system for production in African markets imposes five concrete data and infrastructure constraints:

1. **Multi-Currency Minor-Unit Rules (`XOF`, `XAF` vs `GHS`):** CFA Francs (`XOF`, `XAF`) are zero-decimal currencies (`minor_units = 0`, e.g., `18 500 XOF`), whereas the Ghanaian Cedi (`GHS`) uses two decimal places (`minor_units = 2`, e.g., `340.50 GHS`). Hardcoding a single two-decimal currency or allowing fractional `XOF` corrupts accounting and downstream carrier exports.
2. **Phone & WhatsApp as Primary Identity (E.164):** Email is optional for many B2C prospects, whereas mobile numbers (including national numbering evolutions such as Benin's 10-digit `+22901...` format) and preferred contact channel (`WHATSAPP` vs `PHONE_CALL`) are mandatory operational fields.
3. **Intermittent Mobile Connectivity (`3G/4G` Retries):** Packet loss and high tail latency trigger duplicate HTTP POST retries from mobile browsers; ingestion must be strictly idempotent.
4. **Unreliable External Telecom/WhatsApp Gateways:** Confirmation messages sent via regional SMS/WhatsApp providers experience latency spikes (`500 ms – 5 s`) and transient failures; they must never execute synchronously inside database transactions.
5. **High-Contention Advisor Floor:** Multiple advisors viewing the queue simultaneously must never double-claim the same prospect.

---

## 2. Actors & Capabilities

| Actor | Authentication | Primary Capabilities |
| :--- | :--- | :--- |
| **Prospect** | Anonymous (Public) | Load active African markets (`ETag` cached), simulate family/individual premiums, and submit an idempotent callback request |
| **Advisor (`ADVISOR`)** | Bearer JWT | Browse `NEW` leads (filterable by `countryCode`), atomically claim leads (`@Version`), and update status/notes on leads assigned to them |
| **Supervisor (`SUPERVISOR`)** | Bearer JWT | Monitor all markets and advisors, track `first_contacted_at` speed-to-lead SLAs, inspect notification status, and override lead status |

---

## 3. Functional Requirements

* **FR-1 — Database-Driven Multi-Market Pricing:** Compute premiums from active versioned `tariff_plans` per `(countryCode, coverageTier)` using `BigDecimal` rounded strictly to the market's ISO-4217 `currency_minor_units` (`0` or `2`), applying age-band multipliers and family discounts (`>= 3` dependents).
* **FR-2 — Immutable Tariff Snapshotting & Idempotent Lead Creation:** Persist each lead with a foreign key to the exact `tariff_plan_id` quoted, enforce at-most-once creation via `Idempotency-Key`, and enqueue an asynchronous WhatsApp/SMS confirmation in the same ACID transaction.
* **FR-3 — Market-Aware Keyset Queue:** Paginate leads newest-first (`created_at DESC, id DESC`) using composite opaque cursors with optional `countryCode`, `status`, and `assignedToMe` filters.
* **FR-4 — Conflict-Free Claiming (`@Version`):** Transition a `NEW` lead to `ASSIGNED` for exactly one advisor, rejecting concurrent claims with `409 Conflict` (`application/problem+json`).
* **FR-5 — Resource-Scoped Lifecycle, SLA Tracking & Audit Trail:** Stamp `first_contacted_at` automatically when a lead first enters `CONTACTED` or `QUALIFIED`, enforce per-resource ABAC ownership, and append an immutable `lead_events` record on every state change.

---

## 4. Explicit Non-Goals (v1 Scope Boundaries)

* Policy underwriting issuance, Mobile Money (`MTN MoMo`, `Wave`, `Orange Money`) premium collection, and claims adjudication.
* Real-time WebSocket push (short-interval polling + instant `409 Conflict` UX recovery avoids stateful sticky-session infrastructure).

---

## 5. Service-Level Objectives (SLOs)

| Metric / Property | Target Objective | Architectural Mechanism |
| :--- | :--- | :--- |
| **Market & Quote Simulation Latency** | `p95 < 40 ms` | Read-through Caffeine cache on active `markets` & `tariff_plans` + HTTP `ETag` |
| **Queue Read Latency (`GET /leads`)** | `p95 < 80 ms` | Composite and partial PostgreSQL B-Tree indexes (zero in-memory `Sort`) |
| **Lead Ingestion Latency (`POST /leads`)** | `p95 < 100 ms` | Local ACID commit + Transactional Outbox (zero external HTTP in critical path) |
| **Concurrency & Idempotency Accuracy** | `0` double claims / `0` duplicate leads | JPA `@Version` + `idempotency_records` PK + SQL `CHECK` constraints |
| **Notification Durability** | `0` silently dropped confirmations | `outbox_messages` table with `FOR UPDATE SKIP LOCKED`, backoff, and `FAILED` state |
| **Monetary & Privacy Integrity** | `0` currency scale bugs / `0` PII in logs | SQL `trunc()` check on `XOF`/`XAF`; E.164 phone redaction in structured logs |

# 04 — Architecture Decision Records (ADRs)

[<- Concurrency, Outbox & Resilience](./03-concurrency-idempotency-resilience.md) | [Index](../README.md) | Next: [Database Schema & Integrity ->](../02-database-design/01-schema-and-integrity.md)

---

## ADR-001: Stateless Modular Monolith over Microservices

* **Context:** Peak workload across five African markets is `< 100 RPS` reads and `< 25 TPS` writes, with strong transactional coupling between lead creation, audit logging, idempotency, and notification queueing.
* **Decision:** Deploy a **stateless Spring Boot 3.4 modular monolith** (`market`, `quote`, `advisor`, `auth`, `lead`, `notification` packages) over one PostgreSQL 16 primary.
* **Consequences:** Single-transaction ACID guarantees without 2PC or distributed Saga complexity, low hosting cost, and horizontal scalability across stateless API replicas.

---

## ADR-002: JPA Optimistic Locking (`@Version`) over Pessimistic Row Locks

* **Context:** Multiple advisors view the same `NEW` leads simultaneously and race to claim high-intent prospects.
* **Decision:** Use **JPA `@Version` (`BIGINT`)** requiring callers to submit the observed `version` on `POST /assign` and `PATCH /status`.
* **Consequences:** Zero lock contention during read-heavy queue browsing, deterministic `409 Conflict` detection on concurrent or stale updates, and zero external Redis lock drift.

---

## ADR-003: Composite Keyset Cursor Pagination over `OFFSET / LIMIT`

* **Context:** Continuous public lead arrivals shift row offsets downward while advisors paginate through the live queue.
* **Decision:** Paginate exclusively with a **Base64URL composite cursor `(created_at, id)`** using SQL tuple comparison `WHERE (created_at, id) < (:c_at, :c_id) ORDER BY created_at DESC, id DESC`.
* **Consequences:** Constant `O(log N)` B-Tree index seeks, zero skipped or duplicated rows under concurrent inserts, and deterministic tie-breaking when two leads share the exact same microsecond timestamp.

---

## ADR-004: Database-Versioned Multi-Currency Tariffs (`XOF`, `XAF`, `GHS`) with Immutable Snapshots

* **Context:** African markets operate under distinct currencies with different ISO-4217 minor-unit scales (`0` decimals for `XOF`/`XAF` vs `2` decimals for `GHS`), and insurers revise rates periodically without invalidating quotes already promised to prospects.
* **Decision:** Store markets and versioned rate cards in PostgreSQL (`markets`, `tariff_plans` with partial unique index `WHERE active = TRUE`), cache active tariffs in memory, round premiums to `markets.currency_minor_units`, and record `tariff_plan_id` (`ON DELETE RESTRICT`) on every `leads` row.
* **Consequences:** Rate updates require no code changes, quote simulations remain sub-millisecond via read-through cache, `XOF`/`XAF` amounts never carry invalid decimals, and historical quotes remain permanently auditable.

---

## ADR-005: PostgreSQL Transactional Outbox (`FOR UPDATE SKIP LOCKED`) over Synchronous HTTP or Kafka

* **Context:** Every newly created lead requires an outbound WhatsApp/SMS prospect confirmation, but regional telecom gateways exhibit variable latency and transient failures.
* **Decision:** Write an `outbox_messages` row in the same ACID transaction as `leads`, and dispatch asynchronously via a scheduled worker using `SELECT ... FOR UPDATE SKIP LOCKED`, exponential backoff with jitter, and a `FAILED` dead-letter status after 5 attempts (with supervisor replay).
* **Consequences:** Eliminates dual-write message loss, shields HikariCP database connections from external HTTP latency, supports multi-replica workers safely, and avoids operating a dedicated Kafka/RabbitMQ cluster at `< 25 TPS`.

---

## ADR-006: Shared-Schema Multi-Tenancy with Composite Tenant Foreign Keys & JWT `tid` Binding

* **Context:** Multiple independent African insurance brokerages (`tenants`) operate on the SaaS platform, each managing its own tariff plans, advisors, leads, and notifications.
* **Options Considered:**
  1. Separate PostgreSQL database per tenant.
  2. Separate PostgreSQL schema per tenant.
  3. Shared PostgreSQL schema with mandatory `tenant_id UUID` discriminator, composite `(id, tenant_id)` foreign keys, and JWT `tid`-bound repository queries.
* **Decision:** Option 3 — **Shared-Schema Discriminator + Composite Tenant Foreign Keys**.
* **Consequences:** Flyway migrations remain `O(1)` regardless of tenant count, HikariCP pools stay compact, and PostgreSQL composite foreign keys (`FOREIGN KEY (assigned_advisor_id, tenant_id) REFERENCES advisors (id, tenant_id)`) make cross-tenant data corruption mathematically impossible even under application bugs. Public prospect routes scope strictly via `/api/v1/public/tenants/{slug}/...`, whereas authenticated staff routes read `tenantId` exclusively from the signed JWT `tid` claim.

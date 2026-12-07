# Leads API — Multi-Tenant Pan-African Health Insurance Quote & Lead Distribution SaaS

Production-grade multi-tenant B2B2C brokerage platform built for West and Central African health-insurance operations (`XOF`, `XAF`, `GHS`). Independent insurance brokerages onboard isolated workspaces (`/t/{tenantSlug}`), publish versioned insurer rate cards, absorb mobile-first public quote simulations and callback requests under `3G/4G` retries, and coordinate real-time advisor floors via Server-Sent Events (`SSE`) and JPA optimistic locking (`@Version`).

---

## Table of Contents

1. [Engineering Challenges & System Design Guarantees](#1-engineering-challenges--system-design-guarantees)
2. [System Architecture](#2-system-architecture)
3. [Technical Documentation (`docs/`)](#3-technical-documentation-docs)
4. [PostgreSQL Data Model (7 Tables)](#4-postgresql-data-model-7-tables)
5. [REST API Contract (`/api/v1`)](#5-rest-api-contract-apiv1)
6. [Technology Stack](#6-technology-stack)
7. [Quick Start](#7-quick-start)
8. [Automated Verification & Concurrency Tests](#8-automated-verification--concurrency-tests)
9. [Repository Layout](#9-repository-layout)

---

## 1. Engineering Challenges & System Design Guarantees

Operating a high-volume insurance brokerage across African mobile networks (`3G/4G` retries, WhatsApp-first customer callbacks, multi-currency zero-decimal vs two-decimal markets, and concurrent advisor floors) requires deliberate system design patterns:

| Production Challenge | System Design Pattern Applied | Guarantee Provided |
| :--- | :--- | :--- |
| **High simulation-to-lead read ratio (`10:1`) during mobile ad bursts** | Database-backed versioned `tariff_plans` + **Read-Through Cache (Caffeine)** + HTTP **`ETag` (`304 Not Modified`)** on `GET /api/v1/markets` | Tariff updates require zero code deploys; quote simulations resolve from memory in `< 5 ms` without saturating PostgreSQL |
| **Multi-currency African monetary rules (`XOF`, `XAF` vs `GHS`)** | ISO-4217 `currency_minor_units` (`0` for CFA Francs, `2` for Cedi) enforced in `BigDecimal` pricing and PostgreSQL `CHECK` constraints, plus immutable `tariff_plan_id` snapshot on every lead | Zero fractional-cent corruption on `XOF`/`XAF`, zero IEEE-754 floating-point drift, and historical leads remain unaffected by future rate changes |
| **Duplicate submissions over high-latency mobile networks** | Mandatory `Idempotency-Key` header on `POST /api/v1/leads`, SHA-256 canonical payload hashing, and atomic PostgreSQL persistence | Exact replay of the original `201 Created` response when retried; `422 Unprocessable Content` when the same key is reused with altered inputs |
| **Two advisors clicking "Claim" on the same lead simultaneously** | JPA optimistic concurrency control (`@Version`) paired with SQL state-consistency `CHECK` invariants | Exactly one advisor wins `200 OK` (`version + 1`); concurrent callers immediately receive `409 Conflict` without holding pessimistic row locks |
| **Slow WhatsApp / SMS telecom gateways blocking lead creation** | **Transactional Outbox (`outbox_messages`)** polled via **`SELECT ... FOR UPDATE SKIP LOCKED`** with exponential backoff and dead-letter (`FAILED`) isolation | `POST /api/v1/leads` commits in `< 25 ms` without external HTTP calls inside DB transactions; zero lost notifications on crash and safe multi-container polling |
| **Queue degradation & pagination drift under continuous inserts** | Composite **Keyset Cursor Pagination** `(created_at DESC, id DESC)` over composite and partial B-Tree indexes | Constant `O(log N)` index scans with zero `Sort` nodes and zero skipped or duplicated leads across pages |
| **Cross-advisor unauthorized mutations (IDOR / BOLA)** | Stateless JWT (`Spring Security 6`) + per-resource **ABAC** ownership verification + uniform **RFC 7807 (`application/problem+json`)** responses | Advisors can only mutate leads assigned to them; supervisors retain floor-wide control and speed-to-lead SLA visibility |

---

## 2. System Architecture

The backend runs as a **stateless modular monolith** over **PostgreSQL 16**. Every pattern below—read-through tariff caching, atomic idempotency, `@Version` optimistic locking, and `SKIP LOCKED` transactional outbox relaying—operates safely across multiple horizontally scaled API containers without premature microservice or Kafka overhead.

```mermaid
flowchart LR
    subgraph Clients["Web Clients (Next.js 15 / React 19)"]
        PublicUI["Public Mobile-First Quote Wizard"]
        AdvisorUI["Brokerage Floor Desk (Advisor / Supervisor)"]
    end

    subgraph Backend["Stateless API Tier (Java 21 / Spring Boot 4.0.6)"]
        Filters["Edge Filters: CorrelationId -> RateLimit (429) -> JwtAuth (401)"]
        Controllers["Controllers: DTO Validation + ETag + RFC 7807"]
        Cache["Read-Through Cache: Active Markets & Tariff Plans"]
        Services["Domain Services: BigDecimal Pricing, ACID Tx, ABAC"]
        Worker["Outbox Relay Worker (FOR UPDATE SKIP LOCKED + Backoff)"]
    end

    subgraph Storage["PostgreSQL 16 (Flyway Managed)"]
        PG[("markets, tariff_plans, advisors,\nleads (@Version), lead_events,\nidempotency_records, outbox_messages")]
    end

    Gateway["WhatsApp / SMS Notification Gateway"]

    PublicUI -->|"GET /markets (ETag)\nPOST /quotes/simulate\nPOST /leads (Idempotency-Key)"| Filters
    AdvisorUI -->|"POST /auth/login\nGET/POST/PATCH /leads (Bearer JWT)"| Filters
    Filters --> Controllers --> Services
    Services <--> Cache
    Services --> PG
    Worker <-->|"Poll PENDING & mark SENT/FAILED"| PG
    Worker -->|"Async dispatch outside DB Tx"| Gateway
```

---

## 3. Technical Documentation (`docs/`)

Engineering specifications are organized into focused documents inside [`docs/`](./docs/README.md):

* **[Documentation Index](./docs/README.md)** — Role-based reading guide and architecture map.
* **Product Vision, User Stories & Flows (`docs/00-product-and-flows/`)**
  * [`01-multi-tenant-product-vision.md`](./docs/00-product-and-flows/01-multi-tenant-product-vision.md) — Multi-tenant SaaS isolation model, personas, JTBD, and KPIs.
  * [`02-user-stories-catalog.md`](./docs/00-product-and-flows/02-user-stories-catalog.md) — Complete catalog of **22 User Stories** across Onboarding, Public Funnel, Auth, Advisor Floor, and Supervisor Governance.
  * [`03-application-user-flows.md`](./docs/00-product-and-flows/03-application-user-flows.md) — End-to-end Mermaid User Flow diagrams.
* **[Technology Stack & Pinned Versions](./docs/00-tech-stack-and-versions.md)** — Java 21, Spring Boot 4.0.6 BOM, PostgreSQL 16.6, Next.js 15, and Maven Wrapper governance.
* **System Design (`docs/01-system-design/`)**
  * [`01-context-and-requirements.md`](./docs/01-system-design/01-context-and-requirements.md) — Pan-African brokerage workflows, E.164/WhatsApp realities, actors, scope boundaries, and SLOs.
  * [`02-capacity-and-architecture.md`](./docs/01-system-design/02-capacity-and-architecture.md) — Throughput and 3-year storage math, read-through caching, modular monolith rationale, and CAP (**CP**) trade-offs.
  * [`03-concurrency-idempotency-resilience.md`](./docs/01-system-design/03-concurrency-idempotency-resilience.md) — Sequence flows for `@Version`, `Idempotency-Key`, Transactional Outbox (`SKIP LOCKED`), rate limiting, and avoided anti-patterns.
  * [`04-adr-decisions.md`](./docs/01-system-design/04-adr-decisions.md) — Architecture Decision Records (`ADR-001` through `ADR-005`).
* **Database Design (`docs/02-database-design/`)**
  * [`01-schema-and-integrity.md`](./docs/02-database-design/01-schema-and-integrity.md) — 7-table ERD, versioned `tariff_plans`, `XOF`/`XAF` vs `GHS` monetary invariants, E.164 constraints, and `ON DELETE RESTRICT`.
  * [`02-indexing-queries-and-flyway.md`](./docs/02-database-design/02-indexing-queries-and-flyway.md) — Partial unique tariff index, composite keyset indexes, `SKIP LOCKED` outbox index, `EXPLAIN` targets, and Flyway rules.
* **API Design (`docs/03-api-design/`)**
  * [`01-rest-contract-and-errors.md`](./docs/03-api-design/01-rest-contract-and-errors.md) — `/api/v1` endpoints, `ETag` / `Cache-Control` rules, composite cursor tokens, and RFC 7807 error catalog.
  * [`02-security-jwt-abac-and-privacy.md`](./docs/03-api-design/02-security-jwt-abac-and-privacy.md) — Stateless JWT flow, RBAC/ABAC anti-IDOR matrix, rate-limit buckets, and PII masking rules.
  * [`openapi.yaml`](./docs/03-api-design/openapi.yaml) — Formal **OpenAPI 3.1** contract.
* **Frontend & Operations (`docs/04-frontend-and-ops/`)**
  * [`01-frontend-architecture-and-ux.md`](./docs/04-frontend-and-ops/01-frontend-architecture-and-ux.md) — Next.js 15 module boundaries, semantic design tokens, market/currency selector, idempotent retry, and `409` recovery UX.
  * [`02-docker-ci-and-observability.md`](./docs/04-frontend-and-ops/02-docker-ci-and-observability.md) — Hardened multi-stage non-root Dockerfiles, Actuator health probes, outbox lag metrics, and GitHub Actions CI.

---

## 4. PostgreSQL Data Model (7 Tables)

All schema changes are governed by versioned **Flyway** migrations (`V1__init_schema.sql`, `V2__seed_markets_tariffs_and_advisors.sql`) with Hibernate locked to `ddl-auto: validate`:

1. **`markets`** — Active African markets (`BJ` Benin, `CI` Cote d'Ivoire, `SN` Senegal in `XOF`; `CM` Cameroon in `XAF`; `GH` Ghana in `GHS`), dial prefixes (`+229`, `+225`, `+221`, `+237`, `+233`), `currency_minor_units` (`0` or `2`), and IANA timezones.
2. **`tariff_plans`** — Versioned actuarial health-coverage rate cards per `(country_code, coverage_tier)`. A PostgreSQL partial unique index (`WHERE active = TRUE`) guarantees at most one live rate card per tier while preserving historical versions.
3. **`advisors`** — Sales advisors and floor supervisors (`UUID`, lowercase-enforced email, BCrypt hash, `ADVISOR | SUPERVISOR` role, `primary_country_code`).
4. **`leads`** — Prospect callback requests storing normalized `phone_e164` (`+22901...`), `preferred_channel` (`WHATSAPP | PHONE_CALL`), immutable `tariff_plan_id` snapshot, `estimated_monthly_premium` (`CHECK` enforcing integer amounts for `XOF`/`XAF`), `first_contacted_at` speed-to-lead timestamp, `version BIGINT` (`@Version`), and strict assignment consistency constraints.
5. **`lead_events`** — Immutable append-only audit log written in the same ACID transaction as every lead creation, claim, and status transition.
6. **`idempotency_records`** — Inbound request deduplication table (`idempotency_key`, SHA-256 `request_hash`, cached `JSONB` response, indexed `expires_at`).
7. **`outbox_messages`** — Transactional outbox queue ensuring reliable asynchronous WhatsApp/SMS confirmation delivery with retry backoff and `FAILED` dead-letter visibility.

---

## 5. REST API Contract (`/api/v1`)

| Method & URI | Access | Key Mechanism | Primary Status Codes |
| :--- | :--- | :--- | :--- |
| `GET /api/v1/markets` | Public | Read-through cached active markets & tiers + `ETag` | `200 OK`, `304 Not Modified` |
| `POST /api/v1/quotes/simulate` | Public | Market-aware `BigDecimal` pricing rounded to `currency_minor_units` | `200 OK`, `404`, `422` |
| `POST /api/v1/leads` | Public | Mandatory `Idempotency-Key` + atomic `lead_events` & `outbox_messages` write | `201 Created`, `400`, `422`, `429` |
| `POST /api/v1/auth/login` | Public | BCrypt check, stateless JWT issuance + IP rate limit | `200 OK`, `401`, `429` |
| `GET /api/v1/leads` | JWT (`ADVISOR`, `SUPERVISOR`) | Keyset `cursor` pagination + `countryCode`, `status`, `assignedToMe` filters | `200 OK`, `400`, `401` |
| `GET /api/v1/leads/{id}` | JWT (`ADVISOR`, `SUPERVISOR`) | Lead detail, tariff snapshot, outbox notification state & `lead_events` timeline | `200 OK`, `401`, `404` |
| `POST /api/v1/leads/{id}/assign` | JWT (`ADVISOR`, `SUPERVISOR`) | Optimistic locking via `@Version` (`version` required in body) | `200 OK`, `404`, `409 Conflict` |
| `PATCH /api/v1/leads/{id}/status` | JWT (Assignee or `SUPERVISOR`) | Per-resource ABAC check + `@Version` + `first_contacted_at` SLA stamp | `200 OK`, `403 Forbidden`, `409` |

### Sample Lead Payload (`BJ` Market — Zero-Decimal `XOF`)

```json
{
  "id": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "countryCode": "BJ",
  "fullName": "Koffi Mensah",
  "phoneE164": "+2290166421890",
  "preferredChannel": "WHATSAPP",
  "coverageTier": "BALANCED",
  "tariffPlanId": "8b2e4d10-9a41-4c71-8f2a-1d904b8f1021",
  "estimatedMonthlyPremium": 18500,
  "currency": "XOF",
  "status": "NEW",
  "assignedAdvisorId": null,
  "version": 0,
  "createdAt": "2026-12-07T14:22:10.125400Z"
}
```

### Sample Concurrent Claim Rejection (`409 Conflict` — RFC 7807)

```http
HTTP/1.1 409 Conflict
Content-Type: application/problem+json
X-Correlation-Id: 7c9e6679-7425-40de-944b-e07fc1f90ae7

{
  "type": "urn:problem-type:leads-api:concurrent-modification",
  "title": "Concurrent modification conflict",
  "status": 409,
  "detail": "Lead has already been claimed or modified by another advisor (expected version: 0).",
  "instance": "/api/v1/leads/3fa85f64-5717-4562-b3fc-2c963f66afa6/assign"
}
```

---

## 6. Technology Stack

* **Backend:** Java 21 (LTS), Spring Boot 4.0.6 (Spring WebMVC 7, Data JPA / Hibernate 7.2, Validation, Cache / Caffeine, Security 7, Actuator, Flyway 11), JJWT, Contract-First OpenAPI 3.1 / Swagger UI.
* **Database:** PostgreSQL 16 (partial unique indexes, composite keyset B-Tree indexes, `FOR UPDATE SKIP LOCKED` outbox queue, `UUID`, `NUMERIC(14,2)`, `TIMESTAMPTZ`, `JSONB`).
* **Frontend:** Next.js 15 (App Router, RSC + `HttpOnly` cookie BFF), React 19, TypeScript 5 (`strict: true`), Tailwind CSS 4 with semantic CSS design tokens (light/dark themes, WCAG AA), Zod validation.
* **Testing & Quality:** JUnit Jupiter 6, Mockito, Spring MockMvc, **Testcontainers 2** (real PostgreSQL 16 container for multi-threaded concurrency, outbox worker, and SQL constraint verification), Vitest, React Testing Library.
* **Containers & CI:** Hardened multi-stage Dockerfiles (non-root `UID 10001`, pinned tags, `HEALTHCHECK`), Docker Compose with optional `--profile full` database container, GitHub Actions.

---

## 7. Quick Start

```bash
cp .env.example .env

# Option A — Clean machine without PostgreSQL (starts PostgreSQL 16 + Backend + Frontend):
DB_HOST=postgres docker compose --profile full up --build -d

# Option B — Machine with an existing local PostgreSQL instance (skips creating a duplicate DB container):
docker compose up --build -d backend frontend
```

Once `docker compose ps` reports all three containers `healthy`:

* **Web Application (Public Quote Wizard & Advisor Desk):** `http://localhost:3000`
* **REST API Base URL:** `http://localhost:8080/api/v1`
* **Interactive OpenAPI / Swagger UI:** `http://localhost:8080/swagger-ui.html`
* **Actuator Health Probe:** `http://localhost:8080/actuator/health`

### Seeded Local Demo Accounts (`V2` Migration)

| Role | Email | Local Password | Primary Market | Scope |
| :--- | :--- | :--- | :---: | :--- |
| `ADVISOR` | `advisor.cotonou@health-brokerage.local` | `DemoAdvisor2026!` | `BJ` (`XOF`) | Claim `NEW` leads and manage assigned portfolio |
| `ADVISOR` | `advisor.abidjan@health-brokerage.local` | `DemoAdvisor2026!` | `CI` (`XOF`) | Second advisor account to reproduce `409 Conflict` races |
| `SUPERVISOR` | `supervisor@health-brokerage.local` | `DemoSupervisor2026!` | `BJ` (`XOF`) | Multi-market supervision, SLA monitoring, and overrides |

---

## 8. Automated Verification & Concurrency Tests

```bash
# Run unit tests and real PostgreSQL 16 integration tests (Testcontainers)
cd backend && ./mvnw verify

# Run strict TypeScript type-checking and frontend component tests
cd frontend && npx tsc --noEmit && npm test
```

Key production invariants proven by automated tests:

1. **Multi-threaded assignment race (`CountDownLatch`)** — Concurrent `POST /api/v1/leads/{id}/assign` calls with `version = 0` against PostgreSQL 16 yield `1 x 200 OK` and `1 x 409 Conflict`.
2. **Atomic idempotency & outbox durability** — `POST /api/v1/leads` writes `leads`, `lead_events`, `idempotency_records`, and `outbox_messages` atomically; duplicate retries replay `201` without queueing a second WhatsApp notification.
3. **Skip-locked outbox worker & dead-letter transition** — Concurrent outbox pollers never double-send the same message (`FOR UPDATE SKIP LOCKED`), and persistent gateway failures transition cleanly to `FAILED` after max retries.
4. **African currency & E.164 SQL invariants** — PostgreSQL rejects fractional `XOF`/`XAF` amounts, non-E.164 phone numbers, invalid state-assignment combinations, and duplicate active tariff plans.
5. **Per-resource ABAC isolation (Anti-IDOR)** — Cross-advisor `PATCH /api/v1/leads/{id}/status` calls fail with `403 Forbidden`.

---

## 9. Repository Layout

```text
leads-api/
├── README.md                          # Architecture overview and quick-start guide
├── .env.example                       # Environment variable template (no secrets)
├── docker-compose.yml                 # Local PostgreSQL 16 + Backend + Frontend stack
├── .github/workflows/ci.yml           # CI pipeline (Maven Verify + Testcontainers + Vitest + Build)
├── docs/                              # Modular engineering documentation (12 files)
│   ├── README.md
│   ├── 01-system-design/
│   ├── 02-database-design/
│   ├── 03-api-design/
│   └── 04-frontend-and-ops/
├── backend/                           # Java 21 / Spring Boot 4.0.6 REST API
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/djam/leadsapi/
│       ├── main/resources/db/migration/
│       └── test/java/com/djam/leadsapi/
└── frontend/                          # Next.js 15 / React 19 / TypeScript strict UI
    ├── Dockerfile
    ├── package.json
    └── src/
```

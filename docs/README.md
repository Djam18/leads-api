# Engineering Documentation Index

This directory contains the product, system design, database, API, and operational specifications for `leads-api`, a **multi-tenant pan-African health-insurance quote and lead-distribution SaaS platform** (`XOF`, `XAF`, `GHS`). Every document is scoped to a single concern so it can be read in two to three minutes.

---

## Directory Map

| Section | Document | Core Topics Covered |
| :--- | :--- | :--- |
| **00 — Product & Flows** | [`01-multi-tenant-product-vision.md`](./00-product-and-flows/01-multi-tenant-product-vision.md) | B2B2C multi-tenant SaaS model, tenant isolation rules, personas, Jobs-to-be-Done, KPIs |
| **00 — Product & Flows** | [`02-user-stories-catalog.md`](./00-product-and-flows/02-user-stories-catalog.md) | Complete catalog of **22 User Stories** across Onboarding, Public Funnel, Auth, Advisor Floor & Supervisor Admin |
| **00 — Product & Flows** | [`03-application-user-flows.md`](./00-product-and-flows/03-application-user-flows.md) | End-to-end Mermaid User Flow diagrams (Public Funnel, Tracking, Auth/Refresh, SSE Desk, Admin Governance) |
| **00 — Stack & Versions** | [`00-tech-stack-and-versions.md`](./00-tech-stack-and-versions.md) | Pinned LTS versions (`Java 21`, `Spring Boot 4.0.6`, `PostgreSQL 16.6`, `Next.js 15`), `./mvnw` & BOM rules |
| **01 — System Design** | [`01-context-and-requirements.md`](./01-system-design/01-context-and-requirements.md) | African brokerage workflows, E.164/WhatsApp channels, speed-to-lead KPI, SLOs |
| **01 — System Design** | [`02-capacity-and-architecture.md`](./01-system-design/02-capacity-and-architecture.md) | 10:1 read/write math, storage sizing, per-tenant tariff cache, modular monolith, CAP (**CP**) |
| **01 — System Design** | [`03-concurrency-idempotency-resilience.md`](./01-system-design/03-concurrency-idempotency-resilience.md) | `@Version` races, `Idempotency-Key`, Transactional Outbox (`FOR UPDATE SKIP LOCKED`), rate limiting |
| **01 — System Design** | [`04-adr-decisions.md`](./01-system-design/04-adr-decisions.md) | `ADR-001` to `ADR-006` (Monolith, `@Version`, Keyset, Tariffs, Outbox, Shared-Schema Multi-Tenancy) |
| **02 — Database Design** | [`01-schema-and-integrity.md`](./02-database-design/01-schema-and-integrity.md) | 9-table multi-tenant ERD (`tenants`, `refresh_tokens`, composite `tenant_id` FKs, `XOF`/`XAF` checks) |
| **02 — Database Design** | [`02-indexing-queries-and-flyway.md`](./02-database-design/02-indexing-queries-and-flyway.md) | Tenant-prefixed composite and partial B-Tree indexes, `SKIP LOCKED` query plan, Flyway rules |
| **03 — API Design** | [`01-rest-contract-and-errors.md`](./03-api-design/01-rest-contract-and-errors.md) | 21 `/api/v1` REST + SSE operations, `ETag` (`304`) vs `no-store`, cursor tokens, RFC 7807 catalog |
| **03 — API Design** | [`02-security-jwt-abac-and-privacy.md`](./03-api-design/02-security-jwt-abac-and-privacy.md) | Multi-tenant JWT (`tid`), refresh token rotation, 3-layer Tenant/RBAC/ABAC defense, PII masking |
| **03 — API Design** | [`openapi.yaml`](./03-api-design/openapi.yaml) | Formal OpenAPI 3.1 contract driving Swagger UI and typed frontend clients |
| **04 — Frontend & Ops** | [`01-frontend-architecture-and-ux.md`](./04-frontend-and-ops/01-frontend-architecture-and-ux.md) | Next.js 15 App Router, `HttpOnly` cookie BFF, `/t/[slug]` funnel, SSE desk & `409` recovery |
| **04 — Frontend & Ops** | [`02-docker-ci-and-observability.md`](./04-frontend-and-ops/02-docker-ci-and-observability.md) | Multi-stage non-root containers, optional `--profile full` DB, Actuator probes & CI pipeline |

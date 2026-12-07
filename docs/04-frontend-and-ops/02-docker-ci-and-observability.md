# 02 — Hardened Containers, Outbox Observability & CI Pipeline

[<- Frontend Architecture & UX](./01-frontend-architecture-and-ux.md) | [Index](../README.md)

---

## 1. Container Security & Runtime Architecture

Every service in `docker-compose.yml` follows strict container-hardening practices:

* **Multi-Stage Builds:** Build toolchains (`maven:3.9.9-eclipse-temurin-21` and `node:22.12.0-alpine` builder) are stripped from final runtime images (`eclipse-temurin:21.0.5_11-jre-alpine` and Next.js `standalone` runtime).
* **Pinned Image Tags & Non-Root Execution:** `latest` tags are banned (`postgres:16.6-alpine`); backend and frontend containers run under an unprivileged user (`UID 10001`).
* **Secrets Hygiene:** No secrets or JWT keys are stored in images or Git. Configuration enters exclusively via environment variables templated in `.env.example`.

```mermaid
flowchart LR
    PG["postgres:16.6-alpine\n(HEALTHCHECK: pg_isready)"]
    API["backend: Spring Boot 3.4\n(HEALTHCHECK: /actuator/health)"]
    WEB["frontend: Next.js 15 standalone\n(HEALTHCHECK: HTTP 200 /)"]

    PG -->|"service_healthy -> Flyway V1/V2"| API -->|"service_healthy"| WEB
```

---

## 2. Observability, Outbox Lag & PII-Safe Logging

* **Readiness & Health Probes:** Spring Boot Actuator exposes `/actuator/health` verifying PostgreSQL pool health, plus custom health/metric indicators reporting `outbox.pending.count` and `outbox.failed.count` so dead-lettered WhatsApp/SMS notifications never go unnoticed.
* **Correlated Structured Logs:** `CorrelationIdFilter` binds `X-Correlation-Id` to SLF4J `MDC` on every HTTP request and carries correlation metadata into `outbox_messages` logs. Logs record latency, status codes, `leadId`, `countryCode`, and `advisorId` while redacting E.164 phone numbers (`+229******1890`) and omitting names, emails, and tokens.
* **Bounded Resource Timeouts:** HikariCP pool acquisition (`3000 ms`) and outbound notification gateway HTTP timeouts (`3000 ms`) prevent slow external providers from exhausting server threads.

---

## 3. Continuous Integration Pipeline (`.github/workflows/ci.yml`)

Every push and pull request runs two parallel jobs with minimal `permissions: contents: read`:

1. **`backend-verify` (JDK 21 + Testcontainers PostgreSQL 16):**
   * Runs `mvn -B verify`.
   * Verifies pure `BigDecimal` pricing across zero-decimal (`XOF`, `XAF`) and two-decimal (`GHS`) markets.
   * Launches an ephemeral `postgres:16.6-alpine` container via **Testcontainers** to validate Flyway `V1`/`V2`, SQL `CHECK` & `RESTRICT` constraints, `EXPLAIN` index usage, multi-threaded `CountDownLatch` `@Version` assignment races, and `FOR UPDATE SKIP LOCKED` outbox worker retries/dead-lettering.
2. **`frontend-verify` (Node.js 22):**
   * Runs `npm ci`, `npx tsc --noEmit`, `npm test` (Vitest suites for currency/E.164 helpers, `Idempotency-Key` retry preservation, and `409 Conflict` recovery), and `npm run build`.

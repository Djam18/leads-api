# 01 — Multi-Tenant REST & SSE Contract, Caching & RFC 7807 Errors

[<- Indexing, Queries & Flyway](../02-database-design/02-indexing-queries-and-flyway.md) | [Index](../README.md) | Next: [Security, JWT & ABAC ->](./02-security-jwt-abac-and-privacy.md)

---

## 1. Multi-Tenant Endpoint Catalog (`/api/v1` — 21 Operations)

### A. Tenant Onboarding & Public Prospect Funnel

| Method & Path | Auth | Purpose & Key Headers |
| :--- | :--- | :--- |
| `POST /api/v1/tenants/register` | Public | Onboard a new brokerage tenant, clone default tariffs, create first `SUPERVISOR`, and issue tokens |
| `GET /api/v1/public/tenants/{slug}/markets` | Public | Tenant branding + active markets/tiers (`ETag` / `304 Not Modified`) |
| `POST /api/v1/public/tenants/{slug}/quotes/simulate` | Public | Deterministic `BigDecimal` quote using the tenant's active tariff card |
| `POST /api/v1/public/tenants/{slug}/leads` | Public | Mandatory `Idempotency-Key`; creates lead + outbox confirmation and returns `trackingToken` |
| `GET /api/v1/public/leads/track/{trackingToken}` | Public | Privacy-safe status tracking for the prospect (zero PII exposed) |

### B. Staff Authentication & Rotating Sessions

| Method & Path | Auth | Purpose |
| :--- | :--- | :--- |
| `POST /api/v1/auth/login` | Public | Issue short-lived JWT (`tid`, `sub`, `role`) + rotating `refreshToken` (`5 req/min/IP`) |
| `POST /api/v1/auth/refresh` | Public (Refresh Token) | Rotate single-use refresh token and issue fresh JWT + refresh pair |
| `POST /api/v1/auth/logout` | Public / Bearer | Revoke refresh token in PostgreSQL immediately |
| `GET /api/v1/auth/me` | Bearer JWT | Return current advisor profile and active brokerage tenant details |
| `PATCH /api/v1/auth/password` | Bearer JWT | Change password and revoke all existing refresh tokens for caller |

### C. Brokerage Floor Operations (Scoped to JWT `tid`)

| Method & Path | Auth | Purpose |
| :--- | :--- | :--- |
| `GET /api/v1/leads/stream` | Bearer JWT | Tenant-isolated **Server-Sent Events (`text/event-stream`)** live floor feed |
| `GET /api/v1/leads` | Bearer JWT | Keyset cursor pagination + filters (`countryCode`, `status`, `assignedToMe`, `callbacksDue`, `q` phone/name search) |
| `GET /api/v1/leads/summary` | Bearer JWT | Tenant KPIs (`unassignedNew`, `myActive`, `converted`, `dueCallbacks`, `avgSpeedToContact`, `outboxFailed`) |
| `GET /api/v1/leads/{id}` | Bearer JWT | Full lead detail, tariff snapshot, outbox status, and `lead_events` timeline |
| `POST /api/v1/leads/{id}/assign` | Bearer JWT | Claim `NEW` lead with `@Version` (`200 OK` vs `409 Conflict`) |
| `POST /api/v1/leads/{id}/notes` | Bearer JWT (Owner / `SUPERVISOR`) | Append call note and set/clear `nextCallbackAt` reminder |
| `PATCH /api/v1/leads/{id}/status` | Bearer JWT (Owner / `SUPERVISOR`) | Advance lifecycle status (`@Version` + Speed-to-Lead `firstContactedAt`) |
| `POST /api/v1/leads/{id}/reassign` | Bearer JWT (`SUPERVISOR`) | Transfer lead to another active advisor in the same tenant (`@Version`) |

### D. Supervisor Administration (`/api/v1/admin/**` — `SUPERVISOR` Only)

| Method & Path | Purpose |
| :--- | :--- |
| `GET / POST / PATCH /api/v1/admin/advisors` | List team with active workload, onboard advisors, or deactivate staff (auto-revoking sessions) |
| `GET / POST /api/v1/admin/tariffs` | List tariff history or publish `plan_version + 1` (archives previous version & evicts cache/`ETag`) |
| `GET /api/v1/admin/outbox` & `POST .../outbox/{id}/retry` | Inspect tenant outbox messages (`FAILED` dead-letters) and replay delivery in one click |
| `GET /api/v1/admin/leads/export.csv` | Stream UTF-8 CSV export of filtered tenant leads for insurer reconciliation |

---

## 2. RFC 7807 Error Envelope & HTTP Caching

* Every `4xx` / `5xx` returns `application/problem+json` (`type`, `title`, `status`, `detail`, `instance`, `correlationId`, and `errors[]` on `422`).
* Cross-tenant UUID lookups always return `404 Not Found` (`urn:problem-type:leads-api:resource-not-found`) so callers cannot probe foreign tenant IDs.
* `GET /api/v1/public/tenants/{slug}/markets` emits `ETag` + `Cache-Control: public, max-age=300, stale-while-revalidate=60`; all authenticated and PII endpoints emit `Cache-Control: no-store`.

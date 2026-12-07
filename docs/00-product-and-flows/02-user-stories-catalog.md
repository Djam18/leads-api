# 02 — Complete User Stories Catalog (End-to-End)

[<- Multi-Tenant Product Vision](./01-multi-tenant-product-vision.md) | [Index](../README.md) | Next: [Application User Flows ->](./03-application-user-flows.md)

---

## Module 1 — Self-Service Tenant Onboarding (B2B SaaS)

| ID | User Story | Key Acceptance Criteria | API Endpoint |
| :--- | :--- | :--- | :--- |
| **US-T1** | **Register Brokerage Workspace:** As a brokerage director, I want to register my agency (`name`, `slug`, `defaultCountryCode`, admin credentials) so my team gets an isolated workspace and public quote URL immediately. | Atomically creates `tenants` row, clones initial active `tariff_plans` for the tenant, creates first `SUPERVISOR`, and issues initial access + refresh tokens; duplicate `slug` or `email` returns `409 Conflict` RFC 7807. | `POST /api/v1/tenants/register` |
| **US-T2** | **Public Tenant Metadata:** As a visitor opening `/t/{tenantSlug}`, I want to see the brokerage's branding name, default market, and active tariff tiers. | Inactive or unknown `tenantSlug` returns `404`; active catalog returns `ETag` (`304 Not Modified` on revalidation) isolated per `tenantSlug`. | `GET /api/v1/public/tenants/{slug}/markets` |

---

## Module 2 — Public Prospect Funnel & Request Tracking (B2C)

| ID | User Story | Key Acceptance Criteria | API Endpoint |
| :--- | :--- | :--- | :--- |
| **US-P1** | **Multi-Market Currency Selection:** As a prospect, I want to select my country (`BJ`, `CI`, `SN`, `CM`, `GH`) so prices render in exact local currency (`XOF`/`XAF` integer vs `GHS` 2 decimals) and my dial prefix (`+229`, `+225`...) is pre-filled. | Zero decimal places rendered or persisted for `XOF` and `XAF`; two decimal places for `GHS`. | `GET /api/v1/public/tenants/{slug}/markets` |
| **US-P2** | **Anonymous Instant Quote Simulation:** As a prospect, I want to simulate monthly and annual premiums by birth year, dependents (`0..15`), and tier (`ESSENTIAL`, `BALANCED`, `COMPREHENSIVE`) without entering contact PII. | Uses the tenant's active `tariff_plans` from read-through cache; applies family discount at `>= 3` dependents; rejects underage `< 18` with `422`. | `POST /api/v1/public/tenants/{slug}/quotes/simulate` |
| **US-P3** | **Idempotent Callback Submission (`3G/4G` Safe):** As a prospect, I want to submit my name, E.164 phone number, and preferred channel (`WHATSAPP` or `PHONE_CALL`) without creating duplicates if my mobile connection drops and I tap Retry. | Requires `Idempotency-Key` (scoped per `(tenant_id, idempotency_key)`); replays `201` on identical retry; returns `422` on mutated payload; atomically queues `outbox_messages` confirmation and returns `trackingToken`. | `POST /api/v1/public/tenants/{slug}/leads` |
| **US-P4** | **Privacy-Safe Public Status Tracking:** As a prospect, I want to check whether my request has been assigned to an advisor using my `trackingToken`. | Returns agency name, `coverageTier`, `estimatedMonthlyPremium`, `currency`, `status`, advisor first name, and timestamps—**never** exposes phone, email, or internal advisor notes. | `GET /api/v1/public/leads/track/{trackingToken}` |

---

## Module 3 — Authentication, Rotating Sessions & Account Security

| ID | User Story | Key Acceptance Criteria | API Endpoint |
| :--- | :--- | :--- | :--- |
| **US-A1** | **Tenant-Bound Staff Login:** As an advisor or supervisor, I want to sign in with my email and password into my brokerage's isolated workspace. | Verifies `tenant.active && advisor.active` and BCrypt-12 hash; issues short-lived JWT (`tid`, `sub`, `role`) + opaque rotating `refreshToken`; rate-limited to `5/min/IP` (`429` + `Retry-After`). | `POST /api/v1/auth/login` |
| **US-A2** | **Silent Refresh Token Rotation:** As an active advisor, I want my session refreshed seamlessly without losing unsaved call notes. | Single-use refresh token rotation: marks old token consumed and issues a new pair; reuse of an already-rotated token revokes all tokens for that advisor (`401`). | `POST /api/v1/auth/refresh` |
| **US-A3** | **Current Session & Workspace Context:** As a logged-in user, I want the UI to display my name, role, primary market, and brokerage tenant name/slug. | Reads `AuthenticatedAdvisor` + tenant metadata with `Cache-Control: no-store`. | `GET /api/v1/auth/me` |
| **US-A4** | **Password Change with Session Revocation:** As a staff member, I want to change my password by confirming my current password. | Verifies current BCrypt password, updates hash, and revokes existing refresh tokens. | `PATCH /api/v1/auth/password` |
| **US-A5** | **Server-Revoked Logout:** As a staff member, I want logging out to immediately invalidate my refresh session on the server and clear `HttpOnly` cookies. | Marks refresh token `revoked_at = NOW()` in PostgreSQL and clears browser session cookies. | `POST /api/v1/auth/logout` |

---

## Module 4 — Sales Advisor Live Floor & Lead Lifecycle

| ID | User Story | Key Acceptance Criteria | API Endpoint |
| :--- | :--- | :--- | :--- |
| **US-C1** | **Real-Time Floor Stream (`SSE`):** As an advisor viewing the queue, I want new leads and colleague claims within my tenant to appear live without manual page reloads. | Authenticated `text/event-stream` isolated strictly by `tenantId` (`lead.created`, `lead.assigned`, `lead.updated` events). | `GET /api/v1/leads/stream` |
| **US-C2** | **Keyset Queue Filtering & Caller Search:** As an advisor, I want to filter my tenant's leads by `countryCode`, `status`, `assignedToMe`, or `dueCallbacksOnly`, search by phone/name (`?q=`), and paginate via composite cursor. | Zero cross-tenant rows ever returned; constant-time keyset cursor `(created_at, id)`; phone/name search scoped to `tenant_id`. | `GET /api/v1/leads` |
| **US-C3** | **Conflict-Free Claiming (`@Version`):** As an advisor, I want to claim a `NEW` lead in one click, and if a colleague claims it milliseconds earlier, get an inline notice and refreshed list. | JPA `@Version` check guarantees `1 x 200 OK` and `1 x 409 Conflict` under simultaneous clicks. | `POST /api/v1/leads/{id}/assign` |
| **US-C4** | **Call Notes & Scheduled Callbacks:** As the assigned advisor, I want to log call notes and set or clear a `nextCallbackAt` reminder timestamp. | Appends `NOTE_ADDED` event in `lead_events` and updates `next_callback_at`; non-assignees receive `403 Forbidden` (except `SUPERVISOR`). | `POST /api/v1/leads/{id}/notes` |
| **US-C5** | **Lifecycle Qualification & Speed-to-Lead:** As the assigned advisor, I want to transition my lead through `CONTACTED -> QUALIFIED -> CONVERTED | LOST`. | Stamps `first_contacted_at` automatically on first contact; enforces state machine and `@Version`; blocks colleague mutations (`403`) and cross-tenant IDs (`404`). | `PATCH /api/v1/leads/{id}/status` |
| **US-C6** | **Full Audit & Outbox Detail View:** As an advisor, I want to inspect a lead's quoted tariff snapshot, WhatsApp/SMS delivery status, and chronological audit trail. | Bundled response with zero `N+1` queries and zero cross-tenant access. | `GET /api/v1/leads/{id}` |

---

## Module 5 — Supervisor Governance, Tariffs, Outbox & Exports

| ID | User Story | Key Acceptance Criteria | API Endpoint |
| :--- | :--- | :--- | :--- |
| **US-S1** | **Tenant KPI & Speed-to-Lead Dashboard:** As a supervisor, I want live counts of unassigned leads, conversions, due callbacks, average Speed-to-Lead, and outbox health for my tenant. | Aggregated strictly within `tenant_id` (optionally filtered by `countryCode`). | `GET /api/v1/leads/summary` |
| **US-S2** | **Lead Reassignment Across Advisors:** As a supervisor, I want to transfer an assigned lead from an unavailable advisor to another active advisor in the same tenant. | Verifies target advisor belongs to the **same `tenant_id`** and is `active`; checks `@Version` and records `REASSIGNED` in `lead_events`. | `POST /api/v1/leads/{id}/reassign` |
| **US-S3** | **Advisor Team Management:** As a supervisor, I want to list my team, onboard new advisors, and deactivate departing staff with immediate session revocation. | `ADVISOR` callers receive `403`; deactivating an advisor (`active = false`) revokes all their active `refresh_tokens` in the same transaction. | `GET / POST / PATCH /api/v1/admin/advisors` |
| **US-S4** | **Versioned Tariff Publishing & Cache Eviction:** As a supervisor, I want to publish a new rate card for a `(countryCode, coverageTier)` without altering historical lead quotes. | Archives current active plan (`active = false`), inserts `plan_version + 1` (`active = true`), and evicts tenant tariff cache so `ETag` updates immediately. | `GET / POST /api/v1/admin/tariffs` |
| **US-S5** | **Outbox Dead-Letter Console & CSV Export:** As a supervisor, I want to inspect/retry `FAILED` WhatsApp/SMS notifications and export filtered tenant leads as CSV for insurer reconciliation. | Replay resets `status = PENDING, attempt_count = 0` within `tenant_id`; CSV export streams UTF-8 rows scoped strictly to `tenant_id`. | `GET /api/v1/admin/outbox`, `POST .../retry`, `GET /api/v1/admin/leads/export.csv` |

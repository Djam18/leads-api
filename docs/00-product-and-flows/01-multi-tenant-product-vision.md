# 01 — Multi-Tenant SaaS Product Vision & Personas

[Back to Documentation Index](../README.md) | Next: [User Stories Catalog ->](./02-user-stories-catalog.md)

---

## 1. Product Positioning (B2B2C Multi-Tenant Brokerage SaaS)

`leads-api` is a **multi-tenant pan-African health-insurance quote simulation and lead-distribution SaaS platform** (`XOF`, `XAF`, `GHS`). Independent insurance brokerages and agencies across West and Central Africa (`BJ` Benin, `CI` Cote d'Ivoire, `SN` Senegal, `CM` Cameroon, `GH` Ghana) onboard onto the platform, publish their own negotiated insurer tariff grids, expose a dedicated public quote portal (`/t/{tenantSlug}`), and coordinate their sales advisor floors in real time.

---

## 2. Multi-Tenancy Model & Isolation Guarantees

Every commercial entity belongs to an explicit **Tenant** (`tenants` table, identified by `tenant_id UUID` and URL-safe `slug` such as `sante-malin` or `teranga-courtage`):

| Scope | Tables / Resources | Isolation Rule |
| :--- | :--- | :--- |
| **Platform Global** | `markets` (`BJ`, `CI`, `SN`, `CM`, `GH`) | Shared ISO-3166 / ISO-4217 currency minor-unit rules (`0` decimals on `XOF`/`XAF`, `2` on `GHS`) and E.164 dial prefixes |
| **Tenant-Scoped** | `tariff_plans`, `advisors`, `refresh_tokens`, `leads`, `lead_events`, `outbox_messages`, `idempotency_records` | Mandatory `tenant_id` discriminator + **PostgreSQL composite foreign keys** (`(assigned_advisor_id, tenant_id)`, `(tariff_plan_id, tenant_id, ...)`) making cross-tenant references physically impossible |

### Two Strict Tenant Resolution Paths

1. **Public Prospect Funnel (`X-Tenant-Slug` / `/t/{tenantSlug}`):** Resolves an active tenant by `slug` solely for public market discovery, quote simulation, and idempotent lead submission into that brokerage's queue.
2. **Authenticated Staff API (`JWT` `tid` Claim Only):** For all `/api/v1/leads/**`, `/api/v1/admin/**`, and `/api/v1/auth/**` session routes, `tenantId` is extracted **exclusively from the signed JWT `tid` claim** (never from client headers or query params). Accessing a resource belonging to another tenant always returns `404 Not Found` (zero cross-tenant existence leakage).

---

## 3. Core Personas & Jobs-to-be-Done (JTBD)

| Persona | Context | Primary Job-to-be-Done |
| :--- | :--- | :--- |
| **1. Brokerage Director / Supervisor (`SUPERVISOR`)** | Runs a regional or multi-country insurance brokerage agency | *"When launching or scaling our digital health-insurance desk, I want to onboard my agency, manage advisor accounts, update tariff versions safely, reassign leads, and replay failed WhatsApp notifications without developer intervention."* |
| **2. Sales Advisor (`ADVISOR`)** | Works on the brokerage sales floor handling high-intent prospects | *"When new quote requests arrive live on the floor, I want to claim unassigned leads without colliding with colleagues, search repeat callers by phone, schedule callbacks, and advance leads to conversion."* |
| **3. Mobile Prospect (`Anonymous`)** | Parent, employee, or self-employed individual browsing on `3G/4G` | *"When comparing health coverage for my family, I want an instant price in my local currency without giving personal details upfront, a duplicate-proof WhatsApp callback request, and a private link to track my request."* |

---

## 4. Product Success Metrics

* **Speed-to-Lead (`first_contacted_at - created_at`):** Median time from public submission to first advisor contact `< 5 minutes`.
* **Concurrency & Idempotency Integrity:** `0` double advisor assignments (`@Version`) and `0` duplicate leads from `3G/4G` retries (`Idempotency-Key`).
* **Tenant Boundary Security:** `0` cross-tenant read/write leaks verified by automated multi-tenant isolation tests.
* **Notification Reliability:** `100%` of failed external WhatsApp/SMS deliveries captured in `FAILED` dead-letter status with one-click supervisor replay.

# 02 — Multi-Tenant JWT (`tid`), Refresh Rotation, ABAC & Privacy

[<- REST Contract & Errors](./01-rest-contract-and-errors.md) | [Index](../README.md) | Next: [Frontend Architecture & UX ->](../04-frontend-and-ops/01-frontend-architecture-and-ux.md)

---

## 1. Multi-Tenant Authentication & Refresh Token Rotation

* **Password Security:** **BCrypt** (cost factor `12`).
* **Short-Lived Access JWT (`HS256`):** Carries `sub` (`advisorId`), **`tid` (`tenantId`)**, `tSlug` (`tenantSlug`), `role` (`ADVISOR | SUPERVISOR`), `market`, `iat`, `exp` (`15–60 min`), and `jti`.
* **Single-Use Refresh Token Rotation (`refresh_tokens` table):**
  * Only the **SHA-256 hash** of the opaque refresh token is persisted in PostgreSQL (`token_hash`).
  * `POST /api/v1/auth/refresh` consumes the presented token (`revoked_at = NOW()`) and issues a new access + refresh pair.
  * Deactivating an advisor (`PATCH /api/v1/admin/advisors/{id}` with `active = false`) or changing a password (`PATCH /api/v1/auth/password`) revokes all active `refresh_tokens` for that advisor immediately.

---

## 2. Three-Layer Authorization Defense (Tenant -> Role -> Resource)

Every authenticated request must pass three consecutive checks:

1. **Layer 1 — Tenant Boundary (`tid` Isolation):** All SQL queries bind `WHERE tenant_id = :callerTenantId`. Foreign tenant resources return `404 Not Found` unconditionally.
2. **Layer 2 — Role Gate (RBAC):** `/api/v1/admin/**` and `POST /api/v1/leads/{id}/reassign` require `ROLE_SUPERVISOR` (`403 Forbidden` for `ADVISOR`).
3. **Layer 3 — Resource Ownership (ABAC / Anti-IDOR):** Within the same tenant, `PATCH /api/v1/leads/{id}/status` and `POST /api/v1/leads/{id}/notes` verify `lead.assignedAdvisorId == caller.id() || caller.role() == SUPERVISOR` (`403 Forbidden` otherwise).

---

## 3. Public Tracking & PII Protection

* **Zero PII on Public Tracking:** `GET /api/v1/public/leads/track/{trackingToken}` looks up by a random 128-bit URL-safe `tracking_token` (never by `leadId`) and omits `fullName`, `phoneE164`, `email`, and internal `notes`.
* **Redacted Logs:** Structured server logs record `correlationId`, `tenantId`, `leadId`, and masked E.164 recipients (`+229******1890`)—never raw phone numbers, names, emails, or tokens.

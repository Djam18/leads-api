---
title: Security model
version: 1.2
status: in review
date: 2026-12-13
author: Technical Architect
audience: Developers, Client
---

# Security model

**Why this document?** To state how authentication, authorisation, data
protection, and audit are enforced, before any code is written.

## Authentication

The authentication bullets describe the JWT prototype on `feature/connexion` and its account-management requirements. `develop` carries the design and backend baseline. The [authentication decision](06-authentication-decision.md) describes the server-side session target. Scope the migration and CSRF tests to the implementation lot.

- Passwords hashed with BCrypt (Spring Security default), cost 12.
  Argon2 is an acceptable alternative if performance allows (NFR-11).
- Account lock after 5 failed attempts for 15 min (US-01).
- Access JWT, 15 min expiry, HS256 signature with a rotating key.
- Refresh tokens rotate on use. The HttpOnly, Secure, SameSite=Strict cookie carries the token. PostgreSQL holds its digest and session. Eight hours of inactivity ends the session. Logout, deactivation and role change revoke the session server-side. Invalid, unknown, locked and disabled accounts share the same public authentication error.
- Password reset via email only, single-use token, 1h expiry.

## Authorisation

- The JWT identifies the active session. Protected requests verify revocation, user status and current role before applying ownership and permissions.
- Server-side checks on every endpoint per `04-access-matrix.md` (NFR-13).
- Method-level `@PreAuthorize` on service methods for cross-cutting rules
  (e.g. `@PreAuthorize("hasRole('SALES_MANAGER')")` on approval methods).
- No client-side-only checks.
- Ownership checks for `account_manager` on prospect, quote, follow-up —
  implemented as a `@PreAuthorize` guard that resolves the entity owner
  before allowing the call.

## Data protection

- HTTPS only, HSTS enabled (NFR-12).
- No sensitive data in logs (no passwords, no commission amounts in error traces).
  Spring's default stack traces are **never** returned to the client; a
  `@ControllerAdvice` maps exceptions to the catalog in `05-error-messages.md`.
- Secrets in environment variables, never in Git (NFR-16).
- Database backups encrypted at rest.

## Audit

- Every status change on `quote`, every login, every role change, every
  prospect deletion writes an `audit_log` row (BR-11, NFR-15).
- Write audited mutations and their events in the same PostgreSQL transaction. Restrict audit fields to the changes needed for accountability.
- The application role can append audit records. Retention operations use a separate controlled role and follow the approved retention policy.

## Compliance

See `08-securite-conformite/02-compliance-notes.md` for the legal analysis
(Benin, OP-01, OP-02). This document covers **technical** enforcement only.

## Incident response

See `08-securite-conformite/04-incident-response.md`.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Technical Architect | Created |
| 1.0 | 2026-12-15 | Technical Architect | Validated |
| 1.1 | 2026-12-15 | Technical Architect | Spring Security specifics added |
| 1.2 | 2026-12-13 | Project team | Align portfolio design and evidence |
---
title: API contract
version: 0.3
status: in review
date: 2026-12-15
author: Technical Architect
audience: Developers
---

# API contract

**Why this document?** To fix the request and response shapes before any code
is written for either side, so front and back can be developed in parallel.

The **machine-readable contract lives in `openapi.yaml`** at the root of this
folder. This file explains what is not obvious in the YAML.

## Conventions

- Base path: `/api/v1`
- Auth: `Authorization: Bearer <jwt>`
- Errors: `{ "code": "…", "message": "…", "details": {…} }`
- Pagination: `?page=1&per_page=50`, response has `items`, `total`, `page`, `per_page`
- Dates: ISO 8601. Amounts: integers in XOF (BR-08).
- All responses in French for user-facing messages (NFR-18)

## Implementation note

Spring Boot serves the committed contract at `/openapi.yaml`, and the project's
Swagger UI loads it. Only implemented endpoints appear in the YAML. Update the
YAML, request and response expectations, and relevant regression tests with
every API change. Increment the document version when the published contract
changes.

The first login slice publishes `POST /auth/login`, `POST /auth/refresh`,
`GET /auth/session` and `POST /auth/logout`. Login, refresh and logout require
`X-ACC-Client: 1` and use the same origin in the web application.

## Resource list (MVP)

| Resource | Endpoints |
|---|---|
| auth | `POST /auth/login`, `POST /auth/logout`, `POST /auth/refresh`, `GET /auth/session`. Invitations, resets and unlock actions are planned. |
| users | `GET/POST /users`, `GET/PATCH/DELETE /users/{id}` |
| prospects | `GET/POST /prospects`, `GET/PATCH/DELETE /prospects/{id}` |
| follow-ups | `GET/POST /prospects/{id}/follow-ups`, `PATCH /follow-ups/{id}` |
| quotes | `GET/POST /quotes`, `GET/PATCH /quotes/{id}`, `POST /quotes/{id}/submit`, `POST /quotes/{id}/approve`, `POST /quotes/{id}/reject`, `POST /quotes/{id}/send` |
| quote offers | `POST /quotes/{id}/offers`, `PATCH /offers/{id}`, `DELETE /offers/{id}` |
| pdf | Planned `POST /quotes/{id}/prepare` to freeze a final PDF, `GET /quotes/{id}/pdf` for its exact bytes and `POST /quotes/{id}/cancel-preparation` for an unshared artifact. `POST /quotes/{id}/send` records external dispatch against the active preparation ID. |
| dashboard | `GET /dashboard/volumes`, `GET /dashboard/conversion` |
| import | `POST /imports/prospects` |
| config | `GET/POST /insurers`, `GET/POST /commission-rates` |

## Target contracts before implementation

Authentication is expected to move to an opaque same-origin session cookie. The [migration decision](../03-architecture/06-authentication-decision.md) defines which Bearer and refresh operations are replaced. The OpenAPI published today still describes the JWT slice.

For user administration, define contracts for the searchable account list, invitation, role change, deactivation, unlock and password-reset request. Acceptance cases include a duplicate invitation, the last active admin, forbidden access and revocation after role change. The [W-02 wireframe](wireframes/W-02-utilisateurs.html) provides the UI reference.

- Quote edits and workflow commands carry the expected revision. Return HTTP 409 with a stable conflict code when the revision changed. The UI loads the current revision and preserves the user’s unsaved input for review.
- Confirming a dispatch twice for the same preparation returns the stored result. For replayable quote creation, the API binds the idempotency key to the actor, operation and request body. A key reused with a different body returns a conflict. Imports use the file digest and explicit normalisation mode as their replay key.
- Planned routes also cover prospect history, dated notes, reassignment, targeted data exports and the accepted or rejected response on a sent quote. Confirm the request and response schema with each implementation lot.
- PDFs, exports and protected data use `Cache-Control: no-store`. Error payloads reveal only information the caller may access.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Technical Architect | Created |
| 0.2 | 2026-12-15 | Technical Architect | Spring Boot / springdoc-openapi note added |
| 0.3 | 2026-12-13 | Developer | Published first login routes and versioned contract workflow |

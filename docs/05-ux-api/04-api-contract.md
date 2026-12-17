---
title: API contract
version: 0.5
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
- Auth: same-origin `acc_session` cookie and the `X-CSRF-TOKEN` header for writes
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

Fetch `GET /auth/csrf` before `POST /auth/login` or `POST /auth/logout`. A successful login opens a new session and returns the current account. Use `GET /auth/session` to restore the account after reloading the portal.

## Resource list (MVP)

| Resource | Endpoints |
|---|---|
| auth | `POST /auth/login`, `POST /auth/logout`, `GET /auth/csrf`, `GET /auth/session`. Account activation and password reset use `POST /auth/activate` and `POST /auth/reset-password`. |
| users | `GET/POST /users`, `PATCH /users/{id}`, `POST /users/{id}/{invite,disable,enable,unlock,reset-password}` |
| prospects | `GET/POST /prospects`, `GET/PATCH/DELETE /prospects/{id}`, `PATCH /prospects/{id}/assignment`, `GET /prospects/{id}/history`, `POST /prospects/{id}/notes`, `GET /prospects/{owners,assistants}` |
| prospect exports | `POST /prospects/exports`, `GET /prospects/exports/latest`, `GET /prospects/exports/{id}`, `GET /prospects/exports/{id}/file` |
| follow-ups | `GET/POST /prospects/{id}/follow-ups`, `PATCH /follow-ups/{id}` |
| quotes | `GET/POST /quotes`, `GET/PATCH /quotes/{id}`, `POST /quotes/{id}/submit`, `POST /quotes/{id}/approve`, `POST /quotes/{id}/reject`, `POST /quotes/{id}/send` |
| quote offers | `POST /quotes/{id}/offers`, `PATCH /offers/{id}`, `DELETE /offers/{id}` |
| pdf | Planned `POST /quotes/{id}/prepare` to freeze a final PDF, `GET /quotes/{id}/pdf` for its exact bytes and `POST /quotes/{id}/cancel-preparation` for an unshared artifact. `POST /quotes/{id}/send` records external dispatch against the active preparation ID. |
| dashboard | `GET /dashboard/volumes`, `GET /dashboard/conversion` |
| import | `POST /imports/prospects` |
| config | `GET/POST /insurers`, `GET/POST /commission-rates` |

## Prospect register

The list accepts `q`, `line`, `page` and `per_page` and returns `{items, total, page, perPage}` within the caller’s portfolio. Account managers see prospects they own. Assistants see prospects assigned to them. Administrators and sales managers have a cabinet-wide view and can reassign prospects. Administrators alone can archive records and download the global CSV.

Creation stores the status `new` and normalizes Beninese phone numbers to `+22901…`. The conflict code `PROSPECT_DUPLICATE` returns only the matches the caller may open. A conflict can return an empty match list. Resubmit with `duplicateReason` to record an explicit override in the audit trail. The last observed `version` is required for editing, reassignment and archiving. An obsolete version returns `PROSPECT_STALE` and HTTP 409.

Health prospects can carry beneficiary and dependant counts. For health prospects, adding a note requires confirmation that the text contains no medical data. Notes and prospect changes appear together in chronological history.

`POST /prospects/exports` returns 202 with a status URL in `Location`. PostgreSQL retains one current export per administrator. Repeated requests while it is queued or running return the same job. Its requester can download the finished CSV for up to one hour. Starting another export replaces the finished one.

## Target contracts before implementation

W-02 uses the session cookie and CSRF header. Only administrators may access `/users`. The list accepts `q`, `status`, `page` and `per_page` and returns `{items, total, page, perPage}`. Each account exposes its identity, role, status and latest email delivery state.

`POST /users` creates a pending account and queues its invitation in the same transaction. `PATCH /users/{id}` edits the name and role. The action endpoints return the updated account. A duplicate email, an invalid account state or a mutation removing the last active administrator returns 409.

The recipient submits `{token, password}` to the activation or reset route. An invitation lasts 48 hours and a reset lasts one hour. The token authorizes one use. Reissuing a link invalidates its predecessor. Invalid, expired, superseded and consumed links share the same response. The [W-02 wireframe](wireframes/W-02-utilisateurs.html) provides the UI reference.

- Quote edits and workflow commands carry the expected revision. Return HTTP 409 with a stable conflict code when the revision changed. The UI loads the current revision and preserves the user’s unsaved input for review.
- Confirming a dispatch twice for the same preparation returns the stored result. For replayable quote creation, the API binds the idempotency key to the actor, operation and request body. A key reused with a different body returns a conflict. Imports use the file digest and explicit normalisation mode as their replay key.
- Planned routes also cover targeted data exports and the accepted or rejected response on a sent quote. Confirm the request and response schema with each implementation lot.
- PDFs, exports and protected data use `Cache-Control: no-store`. Error payloads reveal only information the caller may access.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Technical Architect | Created |
| 0.2 | 2026-12-15 | Technical Architect | Spring Boot / springdoc-openapi note added |
| 0.3 | 2026-12-13 | Developer | Published first login routes and versioned contract workflow |
| 0.4 | 2026-12-14 | Developer | Published the prospect register and portfolio access rules |
| 0.5 | 2026-12-14 | Developer | Added status and download routes for queued CSV exports |

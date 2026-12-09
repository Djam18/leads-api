---
title: API contract
version: 0.2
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

The reference implementation uses **Spring Boot with springdoc-openapi**,
which generates the OpenAPI spec from controller annotations. This means
`openapi.yaml` can either be:

- **generated** by the running app at `/v3/api-docs` (fastest path), then
  committed to this folder, or
- **written first** (contract-first) and used to generate controller interfaces
  via `openapi-generator-maven-plugin`.

**Decision at Increment 1**: start with code-first + commit the generated
YAML. Revisit contract-first only if the frontend team is separate and needs
to move before the backend.

If the stack is reopened (OP-11), the OpenAPI contract remains the source of
truth — only the generator changes.

## Resource list (MVP)

| Resource | Endpoints |
|---|---|
| auth | `POST /auth/login`, `POST /auth/logout`, `POST /auth/refresh` |
| users | `GET/POST /users`, `GET/PATCH/DELETE /users/{id}` |
| prospects | `GET/POST /prospects`, `GET/PATCH/DELETE /prospects/{id}` |
| follow-ups | `GET/POST /prospects/{id}/follow-ups`, `PATCH /follow-ups/{id}` |
| quotes | `GET/POST /quotes`, `GET/PATCH /quotes/{id}`, `POST /quotes/{id}/submit`, `POST /quotes/{id}/approve`, `POST /quotes/{id}/reject`, `POST /quotes/{id}/send` |
| quote offers | `POST /quotes/{id}/offers`, `PATCH /offers/{id}`, `DELETE /offers/{id}` |
| pdf | `GET /quotes/{id}/pdf` |
| dashboard | `GET /dashboard/volumes`, `GET /dashboard/conversion` |
| import | `POST /imports/prospects` |
| config | `GET/POST /insurers`, `GET/POST /commission-rates` |

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Technical Architect | Created |
| 0.2 | 2026-12-15 | Technical Architect | Spring Boot / springdoc-openapi note added |
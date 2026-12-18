---
title: Architecture overview
version: 1.3
status: in review
date: 2026-12-17
author: Technical Architect
audience: Developers, Client
---

# Architecture overview

**Why this document?** One page that a non-developer can read and a developer
can validate.

## Current architecture

```mermaid
flowchart LR
    Browser[Browser] --> Front[Caddy and React]
    Front -->|Same-origin REST| API[Spring Boot]
    API --> DB[(PostgreSQL 17)]
    API --> SMTP[SMTP]
```

| Part | Responsibilities and observed dependencies |
|---|---|
| React | The router opens authentication, accounts, and prospects. The prospect record composes the follow-up and quote panels. The shared HTTP client handles REST requests and TanStack Query caches server data in the browser. |
| `auth` and `users` | `auth` handles sessions, request filtering, and authentication persistence. It uses `UserRole` from `users`, which owns administration, activation and reset links, and the mail queue. |
| `prospects` | The prospect register and follow-ups share the package. The register delegates persistence to `ProspectStore`. The CSV worker separates job tracking from file production. Business access checks use the session identity and role. |
| `quotes` | `QuoteDraftController` calls `QuoteDrafts`, which checks portfolio access and writes the draft through JDBC. Its queries also read the `prospects` table. The package currently groups the REST entry point, draft rules, and persistence. |
| PostgreSQL and background jobs | Flyway installs the schema. Scheduled jobs send account emails and produce CSV exports. The CSV worker claims jobs by polling and can resume a job after its lease expires. |

### Creating a draft

The browser calls `POST /api/v1/prospects/{id}/quotes`. Session and CSRF checks protect the request. The quote module checks access to the prospect, allocates the next number for the business year, and inserts the draft in one transaction. The initial validity is 30 days. A change to validity checks the expected revision. [Published contract](../05-ux-api/openapi.yaml)

## Modular target

Keep the Spring Boot monolith and PostgreSQL chosen in D-009. Organize business interfaces around accounts, prospects, follow-ups, and quotes. Each interface should concentrate its domain rules and expose the permissions, errors, and transaction effects callers need to know.

The quote and register modules have different internal needs. The register already separates application logic from persistence. In quotes, separate the workflow from JDBC access when offers, revisions, and approvals justify it. Revisit the cross-package read of `prospects` when wiring quote transitions into the pipeline.

The [target workflow](05-workflow-design.md) describes approval, the final PDF, and confirmation of delivery. The [topology](04-deployment-topology.md) defines network exposure and operational dependencies. The [modularization ADR](decisions/ADR-001-modularisation-progressive.md) records the proposal and its review triggers.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Technical Architect | Created |
| 1.0 | 2026-12-15 | Technical Architect | Validated |
| 1.1 | 2026-12-15 | Technical Architect | FastAPI replaced by Spring Boot; openness note added |
| 1.2 | 2026-12-13 | Project team | Align portfolio design and evidence |
| 1.3 | 2026-12-17 | Project team | Document current modules and modular target |

---

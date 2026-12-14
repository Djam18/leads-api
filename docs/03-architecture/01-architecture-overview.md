---
title: Architecture overview
version: 1.2
status: in review
date: 2026-12-13
author: Technical Architect
audience: Developers, Client
---

# Architecture overview

**Why this document?** One page that a non-developer can read and a developer
can validate.

## Diagram

```mermaid
flowchart LR
    Browser[Browser] -->|HTTPS| Front[Caddy and React]
    Front -->|Same origin REST| API[Spring Boot]
    API --> DB[(PostgreSQL 17 and final PDFs)]
    API --> Mail[SMTP]
    Scheduler[Account mail, CSV export and expiry jobs] --> API
```

## Layers

| Layer | Responsibility | Not responsible for |
|---|---|---|
| Front | UI, routing, client-side form validation | Any access control decision |
| API (Spring Boot) | Business rules (BR-xx), auth, persistence, PDF generation | UI logic |
| DB | Data integrity (constraints, FK) | Business rules that span tables |
| Scheduled jobs | Account mail delivery, prospect CSV generation and planned quote expiry | Interactive writes |

## Request flow example — create a quote

1. Browser posts `POST /api/v1/quotes` with prospect id and basic fields.
2. Spring Security validates the server-side session, verifies prospect ownership (BR-06).
3. Service layer generates quote number (`QTYYYY-NNNN`) inside a
   `@Transactional` block using the counter row for the local business year (BR-01).
4. Repository inserts the quote in `draft` with `validity_until = today + 30` (BR-05).
5. API returns the created quote.
6. An `AuditService` writes `quote.created` (BR-11).

## Non-goals

- No microservices. Single Spring Boot service.
- Account mail and prospect CSV jobs persist in PostgreSQL. The export worker claims one job per poll. A worker can reclaim an unfinished job after its lease expires. CSV generation reads contacts in batches and stores the result for one hour. Interactive requests enqueue work, check its status or return a finished file.
- No caching layer. PostgreSQL queries are fast enough for 15 users.

## Design decisions and boundaries

The Spring Boot monolith groups identity, prospect and follow-up, quoting, delivery, imports and reporting by domain. The [workflow design](05-workflow-design.md) defines the transaction boundaries. The [deployment topology](04-deployment-topology.md) defines exposure and dependencies.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Technical Architect | Created |
| 1.0 | 2026-12-15 | Technical Architect | Validated |
| 1.1 | 2026-12-15 | Technical Architect | FastAPI replaced by Spring Boot; openness note added |
| 1.2 | 2026-12-13 | Project team | Align portfolio design and evidence |

---

---
title: Architecture overview
version: 1.1
status: validated
date: 2026-12-15
author: Technical Architect
audience: Developers, Client
---

# Architecture overview

**Why this document?** One page that a non-developer can read and a developer
can validate.

## Diagram

```mermaid
flowchart LR
    Browser[Web browser<br/>Desktop + Mobile] -->|HTTPS| Front[Front app<br/>React + Vite]
    Front -->|JSON / REST| API[API<br/>Spring Boot]
    API --> DB[(PostgreSQL)]
    API --> FS[(File storage<br/>PDF, exports)]
    API --> Mail[Email service]
    Front -.->|static assets| CDN[Static hosting]
    Cron[Daily job<br/>expiry + overdue] --> API
```

## Layers

| Layer | Responsibility | Not responsible for |
|---|---|---|
| Front | UI, routing, client-side form validation | Any access control decision |
| API (Spring Boot) | Business rules (BR-xx), auth, persistence, PDF generation | UI logic |
| DB | Data integrity (constraints, FK) | Business rules that span tables |
| File storage | PDF and CSV files | Access policy (checked by API) |
| Scheduled job | Daily tasks (expiry, overdue, backup trigger) | Anything interactive |

## Request flow example — create a quote

1. Browser posts `POST /api/v1/quotes` with prospect id and basic fields.
2. Spring Security validates the JWT, verifies prospect ownership (BR-06).
3. Service layer generates quote number (`DEV-YYYY-NNNN`) inside a
   `@Transactional` block using a DB sequence (BR-01).
4. Repository inserts the quote in `draft` with `validity_until = today + 30` (BR-05).
5. API returns the created quote.
6. An `AuditService` writes `quote.created` (BR-11).

## Non-goals

- No microservices. Single Spring Boot service.
- No message queue. `@Scheduled` tasks suffice at this scale (NFR-04).
- No caching layer. PostgreSQL queries are fast enough for 15 users.

## Stack openness (see OP-11)

Spring Boot is the **current choice**, not a lock-in. The architecture treats
the backend as one replaceable service behind a REST contract. If OP-11
reopens the stack before Increment 1, only `02-technology-choices.md` and the
CI pipeline need to change, not the spec, the model, or the tests.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Technical Architect | Created |
| 1.0 | 2026-12-15 | Technical Architect | Validated |
| 1.1 | 2026-12-15 | Technical Architect | FastAPI replaced by Spring Boot; openness note added |

---

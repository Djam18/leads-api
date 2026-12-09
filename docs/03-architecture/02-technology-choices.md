---
title: Technology choices (ADRs)
version: 1.1
status: validated
date: 2026-12-15
author: Technical Architect
audience: Developers, Client
---

# Technology choices

**Why this document?** To answer "why this stack?" for any future reader,
without re-opening the debate every time.

The stack is **current choice, not permanent commitment**. Reopening is
tracked as `OP-11` (see `00-cadrage/07-open-points.md`). Any change before
Increment 1 only touches this file and the CI pipeline.

---

## ADR-A1 — Frontend: React + Vite + TypeScript

- **Status**: accepted
- **Context**: lightweight SPA, 5–8 screens, mobile-friendly, low maintenance.
- **Decision**: React 18, Vite, TypeScript, Tailwind for styling.
- **Alternatives considered**:
  - **Angular** — more aligned with Spring Boot enterprises, but heavier and steeper for a first-year teaching context.
  - **Vue** — smaller hiring pool in Cotonou.
  - **Svelte** — fewer profiles.
- **Consequences**: SPA, served as static files, easy to host cheaply.
- **Revisable**: yes, tracked as part of OP-11.

## ADR-A2 — Backend: Spring Boot (Java)

- **Status**: accepted (revisable — see OP-11)
- **Context**: CRUD + PDF generation for ~15 users; insurance-domain project
  where enterprise maturity matters for credibility; team should be able to
  hand over to a Beninese or West-African dev shop later.
- **Decision**:
  - Java 21 LTS
  - Spring Boot 3.x
  - Spring Web (REST), Spring Data JPA, Spring Security, Bean Validation
  - Flyway for database migrations
  - OpenPDF (or iText 7 Community) for PDF generation
  - Maven build
  - Test stack: JUnit 5, Mockito, Testcontainers, REST Assured
- **Alternatives considered**:
  - **FastAPI (Python)** — lighter, faster iteration, but smaller local
    enterprise ecosystem for a product meant to run for years.
  - **Node.js (Express or NestJS)** — large ecosystem, but weaker Java/enterprise
    integration when the client's future dev shop is Java-oriented.
  - **Django** — same concern as FastAPI.
  - **.NET** — strong choice technically, but fewer profiles in region.
- **Consequences**:
  - Heavier memory footprint (~512 MB to run comfortably; VPS must be sized accordingly).
  - Longer cold start than FastAPI.
  - Strong hiring pool, mature libraries, well-understood by enterprise auditors.
- **Revisable**: yes. If before Increment 1 the team profile is clearly Python-first,
  only this file and `04-setup-technique/ci-cd.md` need to change.

## ADR-A3 — Database: PostgreSQL

- **Status**: accepted
- **Context**: relational data, needs transactions (quote numbering),
  JSONB fields (coverages, audit).
- **Decision**: PostgreSQL 16.
- **Alternatives considered**: SQLite (concurrency issues at 15 users),
  MySQL (no clear advantage), MongoDB (relational model obvious here).
- **Consequences**: hosting option needed. Can be a Docker container on the
  same VPS (see ADR-A4).

## ADR-A4 — Hosting: single small VPS

- **Status**: accepted
- **Context**: budget 30,000 XOF / month (E2), 15 users, 99% availability during
  office hours (NFR-05).
- **Decision**: one VPS (2 vCPU / 4 GB RAM / 60 GB SSD) in a West African or
  European region, running Caddy + the services via Docker Compose.
- **Alternatives considered**: managed PaaS (over budget), serverless (cold-start
  + DB egress cost at our volume).
- **Consequences**: we handle OS patching ourselves (see
  `10-deploiement/02-runbook.md`), backups in `03-backup-restore.md`.
  **Note**: Spring Boot uses ~2x the RAM of FastAPI, so 4 GB (not 2 GB)
  is the floor for this VPS.

## ADR-A5 — Authentication: JWT + refresh tokens via Spring Security

- **Status**: accepted
- **Context**: stateless API, no multi-device session listing needed in MVP.
- **Decision**: short-lived access JWT (15 min, signed with HS256 or RS256)
  + refresh token stored in an HttpOnly cookie (8h, NFR-14). Spring Security
  filters enforce the role on every request.
- **Alternatives considered**: server-side sessions (needs a session store),
  OAuth providers (adds a dependency the client won't manage).
- **Consequences**: changing a role requires re-login. Role checks are
  performed **server-side only**.

## ADR-A6 — PDF generation: OpenPDF server-side

- **Status**: accepted
- **Context**: branded, structured document with tables; commission must never
  leak (BR-04).
- **Decision**: HTML template rendered to PDF using **OpenPDF** (or iText 7
  Community), server-side, in a dedicated Spring service.
- **Alternatives considered**:
  - Client-side jsPDF (hard to test BR-04 reliably).
  - LaTeX (overkill, dependency).
  - JasperReports (possible, heavier).
- **Consequences**: a dedicated JUnit test asserts the generated PDF
  byte stream does not contain any of the commission field names.

## ADR-A7 — Testing stack

- **Status**: accepted
- **Context**: NFR-24 (≥ 70% business logic coverage), NFR-25 (CI on every commit).
- **Decision**:
  - **Unit**: JUnit 5 + Mockito
  - **Integration**: Spring Boot Test + Testcontainers (PostgreSQL image)
  - **API**: REST Assured
  - **Coverage**: JaCoCo, threshold 70% on `service/` packages
  - **E2E**: Playwright on critical paths only (login, quote creation, PDF export)
- **Consequences**: three test layers, documented in `07-tests/01-test-strategy.md`.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Technical Architect | Created |
| 1.0 | 2026-12-15 | Technical Architect | Validated |
| 1.1 | 2026-12-15 | Technical Architect | FastAPI → Spring Boot; openness explicitly tracked |

---
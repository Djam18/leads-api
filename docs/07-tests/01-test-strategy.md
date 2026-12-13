---
title: Test strategy
version: 1.2
status: in review
date: 2026-12-13
author: Testeur
audience: Developers, Client
---

# Test strategy

**Why this document?** To state, before any test is written, which levels we
use, which tools, and what "good enough" means.

## Test levels

| Level | Scope | Tool | When it runs |
|---|---|---|---|
| Unit | One class or method | JUnit 5 + Mockito | On every push |
| Integration | Controller + Service + DB | Spring Boot Test + Testcontainers | On every push |
| API | Endpoint shape and status codes | REST Assured | On every push |
| End-to-end | Full user journey | Playwright | Nightly and before each demo |
| Manual acceptance | Client use cases | UAT plan (`09-recette/`) | End of each increment |

## Coverage targets

- Business logic (backend, `service/` packages): **≥ 70%** (NFR-24), enforced
  by JaCoCo in CI.
- Each API endpoint has at least one integration test.
- Frontend components: ≥ 50% (informative only).
- **BR-04**: at least one test per route that produces a PDF, checking extracted public content and absence of seeded commission values.

## Non-negotiable tests

The following checks must pass when the corresponding rule is delivered or changed:

| ID | Asserts | Source |
|---|---|---|
| TC-BR-01 | Quote number matches `^QT\d{4}-\d{4}$` and increments | BR-01 |
| TC-BR-02 | Only the 6 allowed quote statuses exist | BR-02 |
| TC-BR-03 | Quote > 1M XOF cannot be sent without sales_manager approval | BR-03 |
| **TC-BR-04** | **No commission field appears in the generated PDF** | **BR-04** |
| TC-BR-05 | Default quote validity is 30 days | BR-05 |
| TC-BR-06 | Account manager cannot access another AM's prospect | BR-06 |
| TC-BR-07 | Schema contains no column whose name contains `medical` | BR-07 |
| TC-BR-08 | Amounts stored/displayed as integers in XOF, French only | BR-08 |
| TC-BR-09 | Duplicate phone or email is detected and blocked | BR-09 |
| TC-BR-10 | Assistant cannot transition a quote to `sent` | BR-10 |
| TC-BR-11 | Status change writes an `audit_log` row | BR-11 |
| TC-BR-12 | Commission rate is read from `commission_rates`, not hard-coded | BR-12 |

## Test organisation

- Unit tests mirror the main source tree: `src/test/java/.../service/QuoteServiceTest.java`.
- Integration tests use Testcontainers to spin up a real PostgreSQL; no H2,
  no in-memory substitutes (they hide real DB behaviour).
- E2E tests live in a separate folder `e2e/` and are not part of the Maven build.

## What we do **not** test in the MVP

- Multi-tenancy (out of scope).
- Mobile native (out of scope).
- The baseline load test exercises 15 concurrent users (NFR-04).

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 1.0 | 2026-12-15 | Testeur | Created |
| 1.1 | 2026-12-15 | Testeur | JUnit 5 / Testcontainers / REST Assured |
| 1.2 | 2026-12-13 | Project team | Align portfolio design and evidence |
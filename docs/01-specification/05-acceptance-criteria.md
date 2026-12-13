---
title: Acceptance criteria traceability matrix
version: 1.1
status: in review
date: 2026-12-13
author: Business Analyst
audience: Project team, Testers, Client
---

# Acceptance criteria traceability matrix

**Why this document?** To prove that every business rule and every open point
from the scoping phase is covered by at least one user story, and later by
at least one test case.

## Business rules coverage

| BR | Rule (short) | Covered by | Test in Step 7 |
|---|---|---|---|
| BR-01 | Quote number `QTYYYY-NNNN` | US-13 | TC-BR-01 |
| BR-02 | 6-status lifecycle | US-19 | TC-BR-02 |
| BR-03 | Approval > 1M XOF | US-17, US-18 | TC-BR-03 |
| BR-04 | No commission in PDF | US-20, US-21 | TC-BR-04 |
| BR-05 | 30-day validity | US-13 | TC-BR-05 |
| BR-06 | Role-based access | US-01, US-04 | TC-BR-06 |
| BR-07 | No medical data | (data model) | TC-BR-07 |
| BR-08 | XOF integers, French | US-14, NFR-17, NFR-18 | TC-BR-08 |
| BR-09 | Duplicate detection | US-05, US-25 | TC-BR-09 |
| BR-10 | Assistant cannot send | US-17, NFR-13 | TC-BR-10 |
| BR-11 | Status changes logged | US-18, NFR-15 | TC-BR-11 |
| BR-12 | Commission rates configurable | US-20 | TC-BR-12 |

## Decision and acceptance examples

- OP-08 / D-005. A manager approves revision 4. A change to an offer creates revision 5 and invalidates approval. A stale preparation request returns a conflict. Preparation and external dispatch confirmation are separate operations.
- OP-09 / D-006. An active national number and its international form match the same prospect. An eight-digit number is converted only in the explicit legacy Benin import mode. An inaccessible match produces a generic warning.
- OP-10 / D-007. The rate effective on the local acceptance date applies to the accepted offer’s net premium. A later table change leaves the estimate attached to that acceptance intact.

The [open-points register](../00-cadrage/07-open-points.md) records the remaining evidence and production checks.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Business Analyst | Created |
| 1.0 | 2026-12-15 | Business Analyst + Client | Validated |
| 1.1 | 2026-12-13 | Project team | Align portfolio design and evidence |

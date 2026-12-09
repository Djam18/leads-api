---
title: Acceptance criteria traceability matrix
version: 1.0
status: validated
date: 2026-12-15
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
| BR-01 | Quote number `DEV-YYYY-NNNN` | US-13 | TC-BR-01 |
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

## Open points coverage

| OP | Topic | Resolved by |
|---|---|---|
| OP-01 | Regulatory framework (Benin) | Step 8 — `08-securite-conformite/02-compliance-notes.md` |
| OP-02 | Data protection declaration | Step 8 — same |
| OP-03 | Actual volumes | Closed 2026-12-15, source: interview minutes D3 |
| OP-04 | Excel file content | Step 7 — `07-tests/03-test-data.md` |
| OP-05 | Approval threshold | Resolved by BR-03 (1,000,000 XOF) |
| OP-06 | Logo and brand | Step 5 — `05-ux-api/03-style-guide.md` |
| OP-07 | Default quote validity | Resolved by BR-05 (30 days) |
| OP-08 | BR-03 edit-after-approval | To resolve Step 1 — see note below |
| OP-09 | BR-09 normalisation rules | To resolve Step 1 — see note below |
| OP-10 | BR-12 source of rates | To resolve Step 1 — see note below |

## Notes on remaining open points (OP-08, OP-09, OP-10)

**OP-08** — *Should editing an approved quote reset it to `draft` and require
re-approval?* Proposed resolution: yes, any modification of premium, offer,
or covered risks resets to `draft`. Rationale: an approved amount must remain
the one that was approved. Decision to be logged in `06-key-decisions.md` as D-005.

**OP-09** — *Phone normalisation for BR-09.* Proposed resolution: strip spaces,
dashes, and a leading `+229` or `00229`, keep 8 digits. Email: lowercase,
trim spaces. Both applied before comparison. Decision to be logged as D-006.

**OP-10** — *Where do commission rates come from?* Proposed resolution: rates are
configured by the administrator in a simple table (insurer × line × rate).
No historical versioning in MVP. Decision to be logged as D-007.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Business Analyst | Created |
| 1.0 | 2026-12-15 | Business Analyst + Client | Validated |

---
title: Business rules register
version: 0.1
status: in review
date: 2026-12-15
author: Business Analyst
audience: Whole project team, Client
---

# Business rules register

**Why this document?** To extract every business rule from the discovery
phase into one place, with an ID, so that Step 1 (user stories),
Step 2 (data model) and Step 7 (tests) can reference them without ambiguity.

A business rule is a constraint the business imposes on the system.
It is not a feature. It is not a UI decision. It is a rule the product
must enforce, whatever the interface.

---

## Register

| ID | Rule | Source | Enforced in | Priority |
|---|---|---|---|---|
| BR-01 | A quote number follows the format `QTYYYY-NNNN`, reset to `0001` on January 1st each year. | C4 | Quote creation | Must |
| BR-02 | A quote lifecycle has exactly 6 statuses: `draft`, `pending_approval`, `sent`, `accepted`, `rejected`, `expired`. No other status is allowed. | C5 | Quote workflow | Must |
| BR-03 | If any offer exceeds 1,000,000 XOF in gross annual premium, final PDF preparation and dispatch confirmation require approval of that revision by a sales manager distinct from the submitter. | A4 | Quote workflow | Must |
| BR-04 | The commission amount and rate are internal data. They must never appear in the client-facing PDF. | C7 | PDF export | Must |
| BR-05 | A quote is valid for 30 calendar days by default. The validity date is editable before preparation. A proposal cannot outlive the earliest included offer expiry. | C6 | Quote creation | Must |
| BR-06 | An `account_manager` can only view and edit prospects and quotes they own. A `sales_manager` and an `admin` can view all. | A2, F3 | Access control | Must |
| BR-07 | The system must not store any medical data, even for health insurance. Only the number of beneficiaries and dependants is stored. | F1 | Data model | Must |
| BR-08 | All amounts are stored and displayed in XOF, integers only (no decimals). The interface is French only. | E3 | Data model, UI | Must |
| BR-09 | A new prospect is flagged as a potential duplicate if their normalised phone OR normalised email matches an existing prospect. Manual creation or contact-detail changes require explicit, audited override; import rows with duplicates are reported. A matching record outside the caller’s scope stays confidential. | D2 (pain) | Prospect creation | Should |
| BR-10 | An `assistant` can create and view a quote but cannot change its status to `sent`. | A2 | Quote workflow | Must |
| BR-11 | Quote status changes are logged with user, timestamp and previous status. Audit log is not editable. | D2, F4 | Audit | Should |
| BR-12 | The commission rate depends on insurer and insurance line. The admin configures dated fictional demo rates. On acceptance, estimate the commission from the selected offer’s net premium and keep the applied basis, rate and amount (D-007). | C7 | Configuration | Should |

---

## Priority legend

- **Must**: required for MVP, tested automatically
- **Should**: required for MVP, manually verified
- **Could**: candidate for post-MVP (tracked separately)

---

## How this register is used downstream

| Step | Usage |
|---|---|
| Step 1 (specification) | Each user story cites the BRs it enforces as acceptance criteria. |
| Step 2 (data model) | BR-07, BR-08, BR-12 shape the schema. |
| Step 4 (architecture) | BR-06, BR-11 shape the authentication and audit layers. |
| Step 6 (development) | Each rule gets at least one unit test. |
| Step 7 (testing) | The test plan has one test case per BR marked **Must**. |
| Step 9 (acceptance) | The client signs off rule by rule. |

---

## Related decisions

See [D-005 to D-008](06-key-decisions.md) and the [workflow design](../03-architecture/05-workflow-design.md).

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Business Analyst | Created |

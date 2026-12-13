---
title: Project charter — ACC prospects & quotes platform
version: 1.1
status: in review
date: 2026-12-13
author: Project Manager
audience: Client, Project team
---

# Project charter

**Why this document?** To freeze in a single readable page the context,
scope, assumptions, risks and success criteria. This is **the**
reference document of the project.

## Portfolio context

ACC is a fictional brokerage. The recorded interviews, adoption targets and go-live dates model the work of a product team. The [evidence brief](11-product-evidence.md) connects the simulation to public product and Beninese references.

## 1. Context

ACC runs its sales activity with Excel files, WhatsApp and Word documents.
This causes duplicates, missed follow-ups, and no visibility over the portfolio.

## 2. Objectives

1. Centralize prospects in a single repository.
2. Track each prospect in a pipeline and plan follow-ups.
3. Produce professional comparison quotes in under 10 minutes.
4. Finally measure the conversion rate.

## 3. MVP scope (first version)

1. Authentication and 4 roles
2. Prospect profile (create, search, edit, history), with duplicate detection
3. Sales pipeline and follow-ups
4. Quotes: offer entry, comparison table, statuses, approval workflow, internal commission
5. Quote PDF export
6. Dashboard (volume, statuses, conversion rate)
7. Initial Excel prospect import

## 4. Out of scope (deliberately excluded)

- Automatic premium calculation
- Contract issuance, policy and claims management
- Life insurance
- Accounting and invoicing
- Native mobile app (the site will be responsive)
- Connections to insurer systems
- Electronic signature

## 5. Working assumptions

- Insurer offers are entered manually.
- A single firm uses the tool (no multi-tenancy).
- 9 to 15 users, low traffic.
- The client provides the Excel export, logo and legal notices before March 2027.

## 6. Risks

| Risk | Probability | Impact | Mitigation |
|---|---|---|---|
| Personal-data compliance not framed | High | High | Dedicated Step 8; verify the Beninese legal framework from an official source |
| Low adoption by account managers | Medium | High | Simple UI, demos at each increment, training |
| Poor quality of the Excel file to import | High | Medium | Control and cleanup before import, anomaly report |
| Scope creep | High | High | Signed out-of-scope list, every addition requires a written decision |
| Unstable connection | Medium | Medium | Lightweight app, clear error messages, autosave of drafts |
| Commission leaking into client PDF | Low | High | Dedicated automated test on the PDF |

## 7. Success criteria (measurable)

- 100% of the roughly 900 input rows accounted for as imported or rejected with a reason
- Creating a comparison quote + PDF export in under 10 minutes
- No commission data visible in the client document (tested)
- At least 7 out of 9 users active weekly, one month after launch
- Conversion rate measured month by month

## 8. Macro schedule

| Milestone | Target date |
|---|---|
| Kickoff | 2027-01-11 |
| Client acceptance | May 2027 |
| Go live | Early June 2027 |

## 9. Governance

- Weekly client touchpoint (30 min)
- End-of-increment demo every 2 to 3 weeks
- Any significant decision is logged in `06-key-decisions.md`
- Any open question is tracked in `07-open-points.md`

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-09 | Project Manager | Created |
| 1.0 | 2026-12-09 | Project Manager | Validated |
| 1.1 | 2026-12-13 | Project team | Align portfolio design and evidence |

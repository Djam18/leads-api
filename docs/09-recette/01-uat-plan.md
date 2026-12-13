---
title: UAT plan
version: 1.1
status: in review
date: 2026-12-13
author: Project Manager
audience: Client, Testers
---

# UAT plan

**Why this document?** To define, with the client, the exact scenarios that
prove the MVP meets its objectives — before the client sits down to test.

## Portfolio status

The sessions and participants below belong to the fictional scenario. Run the demo with synthetic records and record actual results separately from this script.

## Participants

| Role | Name |
|---|---|
| Product owner | Mrs. Estelle Agossou-Tokpanou |
| Sales manager tester | Mr. Fabrice Dossou |
| Account manager tester | (one AM, to designate) |
| Assistant tester | (one assistant, to designate) |
| Project side | Project Manager, Business Analyst |

## Scenarios

Each scenario is run by a client user, observed by the project side. Result
recorded per scenario in \`02-uat-report.md\`.

### UAT-01 — Sign in and roles
- **As**: admin
- **Steps**: create an account manager user; log in as that user; verify they cannot see other AMs' prospects.
- **Expected**: role enforced server-side.
- **Pass condition**: BR-06 verified.

### UAT-02 — Create a prospect with duplicate detection
- **As**: account manager
- **Steps**: create a prospect; create another with the same phone; confirm the duplicate prompt.
- **Expected**: prompt appears, override flag stored.
- **Pass condition**: BR-09 verified.

### UAT-03 — Create a comparison quote
- **As**: account manager
- **Steps**: create a quote; enter 3 insurer offers; mark one as recommended.
- **Expected**: quote number \`QTYYYY-NNNN\`, comparison table populated.
- **Pass condition**: BR-01, BR-05, US-14, US-15, US-16 verified.

### UAT-04 — Approval workflow
- **As**: account manager + sales manager
- **Steps**: submit a quote with premium 1,500,000 XOF; try to prepare the final PDF before approval. Approve as a distinct sales manager. Verify the assistant cannot prepare or confirm dispatch. Prepare as AM, simulate transmission and confirm dispatch.
- **Expected**: preparation blocked before approval. Approval and preparation do not count as dispatch. Confirmation is recorded once.
- **Pass condition**: BR-03, BR-10 verified.

### UAT-05 — Export PDF (BR-04 focus)
- **As**: account manager
- **Steps**: download a prepared PDF for a case with seeded internal commission data in the test fixture.
- **Expected**: PDF contains quote details; **no commission anywhere**.
- **Pass condition**: BR-04 verified by manual inspection **and** by CI test.

### UAT-06 — Conversion dashboard
- **As**: sales manager
- **Steps**: generate the monthly conversion view after 10 quotes have statuses.
- **Expected**: rate consistent with inputs.
- **Pass condition**: US-24 verified.

### UAT-07 — Excel import
- **As**: admin
- **Steps**: import the 900-row file provided by the client.
- **Expected**: all rows imported or reported with a reason; duplicates flagged.
- **Pass condition**: US-25, BR-09 verified.

## Exit criteria

The MVP is accepted when:

- all 7 scenarios pass, OR
- the failing scenarios are documented as "accepted with corrections" with a
  dated action plan signed by the product owner.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 1.0 | 2026-12-15 | Project Manager + Client | Validated |
| 1.1 | 2026-12-13 | Project team | Align portfolio design and evidence |

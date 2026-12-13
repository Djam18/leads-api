---
title: User stories
version: 1.1
status: in review
date: 2026-12-13
author: Business Analyst
audience: Whole project team, Client, Developers
---

# User stories

**Why this document?** To express every MVP feature from the user's point of
view, with acceptance criteria that make "done" unambiguous.

## Epic map

| Epic | Feature (charter §3) | Stories |
|---|---|---|
| E1 — Authentication | #1 | US-01 to US-04 |
| E2 — Prospect management | #2 | US-05 to US-09 |
| E3 — Sales pipeline | #3 | US-10 to US-12 |
| E4 — Quote workflow | #4 | US-13 to US-20 |
| E5 — PDF export | #5 | US-21 to US-22 |
| E6 — Dashboard | #6 | US-23 to US-24 |
| E7 — Initial import | #7 | US-25 |

---

## E1 — Authentication and roles

### US-01 — Sign in
**As an** ACC user, **I want** to sign in with my email and password,
**so that** I access only what my role allows.

- **Rules:** BR-06
- **Priority:** Must
- **Acceptance criteria:**
  - Given valid credentials, when I submit the form, then I land on my dashboard.
  - Given invalid credentials, when I submit, then I see a generic error (no hint whether the email exists).
  - Given 5 failed attempts, then the account is locked for 15 minutes.
  - Given I am locked out, an admin can unlock me.

### US-02 — Sign out
**As a** signed-in user, **I want** to sign out, **so that** my session ends on shared office machines.
- **Rules:** —
- **Priority:** Must
- **Acceptance criteria:** Given a session, when I click "Sign out", then the session is invalidated server-side and I return to the login screen.

### US-03 — Manage users
**As an** admin, **I want** to create, edit, deactivate and reset passwords of users,
**so that** access stays under control.
- **Rules:** BR-06
- **Priority:** Must
- **Acceptance criteria:**
  - Given a new user, when I create it with email, full name, and role, then the user receives an invitation email.
  - Given a deactivated user, when they try to log in, then access is denied.
  - Given the last admin, when I try to deactivate it, then the system blocks it.

### US-04 — Role-based access
**As an** admin, **I want** the four roles (admin, sales_manager, account_manager, assistant) enforced everywhere,
**so that** the confidentiality rules hold.
- **Rules:** BR-06, BR-10
- **Priority:** Must
- **Acceptance criteria:** Given an account manager, when they try to access a prospect owned by another account manager, then the system returns a 403.

---

## E2 — Prospect management

### US-05 — Create a prospect
**As an** account manager, **I want** to record a new prospect,
**so that** every lead is tracked in one place.
- **Rules:** BR-09
- **Priority:** Must
- **Acceptance criteria:**
  - Given the required fields (name, phone, line of interest), when I save, then the prospect exists with status `new`.
  - Given a duplicate phone or email, then the system shows the matching record only when I can already access it. Otherwise it shows a generic alert. I can cancel or confirm with an audited reason.
  - Given I override, then a flag `duplicate_override=true` is stored.

### US-06 — Edit a prospect
**As an** account manager, **I want** to update a prospect's details,
**so that** information stays accurate.
- **Priority:** Must
- **Acceptance criteria:** Every change is logged with user, timestamp, and old/new values.

### US-07 — Search prospects
**As an** account manager, **I want** to search by name, phone, email, or line of interest,
**so that** I find a record in seconds during a call.
- **Priority:** Must
- **Acceptance criteria:** Search returns results in under 500 ms for 1,000 prospects.

### US-08 — View prospect history
**As an** account manager, **I want** to see a timeline of exchanges (status changes, notes, quotes sent),
**so that** I pick up a conversation where it stopped.
- **Priority:** Must
- **Acceptance criteria:** The timeline shows at least status changes and follow-up notes, newest first.

### US-09 — Attach notes
**As an** account manager, **I want** to attach a dated note to a prospect,
**so that** important context is not lost.
- **Priority:** Should

---

## E3 — Sales pipeline and follow-ups

### US-10 — See pipeline
**As an** account manager, **I want** a Kanban-style view of my prospects grouped by status,
**so that** I see what needs action this week.
- **Priority:** Must

### US-11 — Plan a follow-up
**As an** account manager, **I want** to schedule a follow-up with date and reason,
**so that** nothing is forgotten.
- **Priority:** Must

### US-12 — Overdue follow-ups
**As a** sales manager, **I want** a weekly list of overdue follow-ups per account manager,
**so that** I can coach the team.
- **Priority:** Should

---

## E4 — Quote workflow

### US-13 — Create a quote
**As an** account manager, **I want** to create a quote for a prospect with one or more insurer offers,
**so that** I can compare and present them.
- **Rules:** BR-01, BR-05
- **Priority:** Must
- **Acceptance criteria:**
  - The quote number is generated as `QTYYYY-NNNN`, resetting on January 1st.
  - Validity defaults to 30 days and is editable per quote.
  - A quote is created in status `draft`.

### US-14 — Enter insurer offers
**As an** account manager, **I want** to enter one or more offers (insurer, coverages, deductible, premium net/taxes/gross),
**so that** the comparison reflects what insurers actually proposed.
- **Rules:** BR-08
- **Priority:** Must
- **Acceptance criteria:** Premiums are integers in XOF; decimals are rejected.

### US-15 — Compare offers
**As an** account manager, **I want** an automatic comparison table of offers,
**so that** I don't rebuild it manually.
- **Priority:** Must

### US-16 — Add a recommendation
**As an** account manager, **I want** to mark one offer as the firm's recommendation with a short justification,
**so that** the client sees a clear recommendation.
- **Priority:** Must

### US-17 — Submit for approval
**As an** account manager, **I want** to submit a quote above 1,000,000 XOF annual premium for sales_manager approval,
**so that** high-value commitments are controlled.
- **Rules:** BR-03, BR-10
- **Priority:** Must
- **Acceptance criteria:**
  - Quotes whose maximum gross annual offer premium is ≤ 1,000,000 XOF skip approval.
  - Above the threshold, a sales manager distinct from the submitter approves the current revision. Approval permits preparation. Dispatch is recorded separately after external transmission.
  - An assistant cannot move a quote to `sent`.

### US-18 — Approve or reject
**As a** sales manager, **I want** to approve or reject a pending quote with a comment,
**so that** the workflow is traceable.
- **Rules:** BR-03, BR-11
- **Priority:** Must

### US-19 — Track lifecycle
**As an** account manager, **I want** each quote to move through the six allowed statuses,
**so that** I know where each deal stands.
- **Rules:** BR-02
- **Priority:** Must
- **Acceptance criteria:** Statuses: `draft`, `pending_approval`, `sent`, `accepted`, `rejected`, `expired`. Any other transition is refused.

### US-20 — Record commission (internal)
**As a** sales manager, **I want** to view the estimated commission on the offer accepted by the prospect,
**so that** I can measure revenue.
- **Rules:** BR-04, BR-12
- **Priority:** Must
- **Acceptance criteria:** Commission fields are visible only to sales_manager and admin. They never appear in any PDF.

---

## E5 — PDF export

### US-21 — Export client PDF
**As an** account manager, **I want** to export a branded PDF of the quote,
**so that** I can send it to the client.
- **Rules:** BR-04
- **Priority:** Must
- **Acceptance criteria:**
  - Header contains fixture branding and a demo mark in portfolio mode. The final PDF is tied to a prepared revision, with client fields limited to the approved projection.
  - The comparison table lists all offers, with the recommendation highlighted.
  - **No commission field appears** (dedicated automated test).

### US-22 — Refuse export of incomplete quote
**As an** account manager, **I want** export blocked if required fields are missing,
**so that** no client receives an incomplete document.
- **Priority:** Must

---

## E6 — Dashboard

### US-23 — Volume dashboard
**As a** sales manager, **I want** monthly volumes of new prospects and quotes,
**so that** I track activity.
- **Priority:** Must

### US-24 — Conversion dashboard
**As a** sales manager, **I want** the conversion rate (accepted / sent) per month and per account manager,
**so that** I can track outcomes by first-dispatch month and by the case owner recorded at dispatch.
- **Priority:** Must

---

## E7 — Initial import

### US-25 — Import Excel prospects
**As an** admin, **I want** to import the ~900 existing prospects from an Excel file,
**so that** the team starts with a populated repository.
- **Rules:** BR-09
- **Priority:** Must
- **Acceptance criteria:**
  - Duplicates against existing records are reported, not silently merged.
  - Invalid rows are reported with row number and reason.
  - Import is idempotent for the same file.

---

## Summary

| Epic | Stories | Must | Should | Could |
|---|---|---|---|---|
| E1 Auth | 4 | 4 | 0 | 0 |
| E2 Prospects | 5 | 4 | 1 | 0 |
| E3 Pipeline | 3 | 2 | 1 | 0 |
| E4 Quotes | 8 | 8 | 0 | 0 |
| E5 PDF | 2 | 2 | 0 | 0 |
| E6 Dashboard | 2 | 2 | 0 | 0 |
| E7 Import | 1 | 1 | 0 | 0 |
| **Total** | **25** | **23** | **2** | **0** |

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Business Analyst | Draft |
| 1.0 | 2026-12-15 | Business Analyst + Client | Validated |
| 1.1 | 2026-12-13 | Project team | Align portfolio design and evidence |

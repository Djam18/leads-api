---
title: User personas
version: 1.0
status: validated
date: 2026-12-15
author: Business Analyst
audience: Project team, Client, Designers
---

# User personas

**Why this document?** To keep a concrete user in mind at every design decision,
and to avoid the "overengineered beast" the client explicitly rejected (A3).

---

## P1 — Charlène, 34, Account manager

- **Role in system:** `account_manager`
- **Tenure:** 6 years at ACC
- **Tech comfort:** Excel power user, WhatsApp, Gmail. No business software experience.
- **A typical day:** 4 to 6 client calls, 2 to 3 new quotes, weekly renewal review.
- **What she needs:** create a quote in under 10 minutes, find a prospect in seconds during a call, never re-type a field already known.
- **What she hates:** forms with more than 8 fields, screens with more than 3 clicks, error messages she cannot fix herself.
- **Success for her:** she stops rebuilding quotes in Word. She finishes her day 30 minutes earlier.

---

## P2 — Fabrice, 47, Sales director

- **Role in system:** `sales_manager`
- **Tenure:** 12 years, ACC since 2018
- **Tech comfort:** dashboard-friendly, uses Excel pivots, wants numbers.
- **A typical day:** coaching, approvals, weekly commercial review.
- **What he needs:** see portfolio-wide activity, approve quotes over 1M XOF in under a minute, spot overdue follow-ups, and finally measure conversion.
- **What he hates:** manual consolidation, unclear statuses, arguments about "who approved what".
- **Success for him:** he walks into Monday meeting with a dashboard instead of a phone call to each AM.

---

## P3 — Estelle, 52, Managing director

- **Role in system:** `administrator`
- **Tenure:** founded the firm in 2012
- **Tech comfort:** uses email and Excel daily, no deep tech.
- **What she needs:** trust the data, control user access, have her name on nothing embarrassing.
- **What she hates:** tools her team does not adopt, security incidents, legal exposure.
- **Success for her:** at least 7 of 9 users active weekly after one month, zero data-related incident, clear compliance posture.

---

## P4 — Rachid, 28, Assistant

- **Role in system:** `assistant`
- **Tenure:** 2 years
- **Tech comfort:** comfortable with any web app.
- **What he needs:** enter prospects and prepare quotes without being able to send them or see commissions.
- **What he hates:** hunting for a lost field, permissions that change silently.
- **Success for him:** he saves the AMs 5 minutes per quote by preparing clean drafts.

---

## Anti-persona — the claims officer

Deliberately not a user in the MVP (charter §4). Adding him would be scope creep;
he will be served by the post-MVP "claims" module.

## Design implications

| Decision | Driven by |
|---|---|
| Max 8 fields per form | P1 |
| 3-click access to a quote from a prospect | P1 |
| Portfolio-wide dashboard | P2 |
| Approve with one click and one comment | P2 |
| Role-based access enforced on the server, not only in the UI | P3 |
| Clear error messages in French | P1, P4 |
| Assistant cannot send a quote | P4, BR-10 |

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Business Analyst | Created |
| 1.0 | 2026-12-15 | Business Analyst + Client | Validated |

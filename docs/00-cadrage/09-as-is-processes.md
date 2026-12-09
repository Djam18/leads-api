---
title: As-Is processes — ACC
version: 0.1
status: in review
date: 2026-12-15
author: Business Analyst
audience: Whole project team, Client
---

# As-Is processes

**Why this document?** To describe how ACC works **today**, before the tool.
Without it, the To-Be cannot be justified, and the "before/after" story cannot
be shown to the client or to the students.

Each process uses the same template: trigger → steps → actors → tools →
pain points → frequency.

---

## Process 1 — Prospect intake and management

**Trigger.** A prospect makes contact (referral, phone, WhatsApp, walk-in,
or a port-activity contact).

| # | Step | Actor | Tool |
|---|---|---|---|
| 1 | Prospect contacts the firm | Prospect | Phone, WhatsApp, walk-in |
| 2 | Account manager takes notes | Account manager | Paper or phone notes |
| 3 | Data is entered into the AM's own Excel file | Account manager | Excel |
| 4 | Occasionally, data is duplicated in a shared sheet | Account manager | Excel |
| 5 | Follow-ups are set in the AM's calendar | Account manager | Phone, mental notes, post-its |
| 6 | Status is updated when the prospect responds | Account manager | Excel |

**Pain points.**
- No shared repository → duplicates between AMs
- Follow-ups missed (no central reminder)
- No portfolio-wide view for the sales director
- No historical trace of exchanges

**Frequency.** ~120 new prospects / month across the team.
**Owner.** Sales director.
**Target for the To-Be.** Centralised prospect repository with
duplicate detection, pipeline statuses, and follow-up reminders.

---

## Process 2 — Quote production

**Trigger.** A prospect needs an insurance quote (motor, health, etc.).

| # | Step | Actor | Tool |
|---|---|---|---|
| 1 | AM collects the required data for the line | Account manager | Phone, email, meeting |
| 2 | AM requests offers from 2 to 4 insurers | Account manager | Email, insurer portals |
| 3 | Insurers send offers back (PDF, email, sometimes phone) | Insurer | PDF, phone |
| 4 | AM reads each offer and extracts key figures manually | Account manager | Email, PDF |
| 5 | AM builds a comparison table | Account manager | Word |
| 6 | AM rebuilds the quote document with firm's branding | Account manager | Word |
| 7 | AM sends the quote by email | Account manager | Email |
| 8 | AM logs the quote (if at all) in Excel | Account manager | Excel |
| 9 | Status updates (sent, accepted, rejected) are tracked in AM's head | Account manager | — |

**Pain points.**
- No standard quote template → inconsistent output across AMs
- Manual data extraction from PDFs → errors and lost time
- Comparison table rebuilt every time → 20 to 45 minutes per quote
- Approval threshold (1M XOF) applied verbally, sometimes skipped
- Commission computed outside the system (separate spreadsheet)
- Conversion rate unmeasurable

**Frequency.** ~90 quotes / month.
**Owner.** Sales director.
**Target for the To-Be.** Structured offer entry, automatic comparison
table, controlled approval workflow, branded PDF export, internal-only
commission field, measurable conversion.

---

## Process 3 — Follow-up and renewal

**Trigger.** A quote is sent, or a contract approaches its renewal date.

| # | Step | Actor | Tool |
|---|---|---|---|
| 1 | AM reminds themselves to call the prospect back | Account manager | Mental, phone reminders, post-its |
| 2 | AM contacts the prospect | Account manager | Phone, WhatsApp |
| 3 | Outcome (accepted, rejected, pending) is noted informally | Account manager | Memory, Excel notes |
| 4 | For renewals, AM reviews their Excel list once a month | Account manager | Excel |
| 5 | Lost deals are not systematically logged | — | — |

**Pain points.**
- No planned follow-up → deals silently lost
- Renewal dates tracked per AM → inconsistencies
- No shared view of "what's hot this week"
- No win/loss reason captured → no learning loop

**Frequency.** Continuous, with a monthly renewal review.
**Owner.** Sales director.
**Target for the To-Be.** Automated follow-up reminders, renewal
dashboard, win/loss reasons captured, conversion rate tracked.

---

## Summary table

| Process | Frequency | Current avg. time | Pain count | MVP feature mapped |
|---|---|---|---|---|
| Prospect intake | ~120 / month | ~5 min per prospect | 4 | #2, #3 |
| Quote production | ~90 / month | 20–45 min per quote | 6 | #4, #5 |
| Follow-up / renewal | Continuous | N/A | 4 | #3, #6 |

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Business Analyst | Created from interview minutes |

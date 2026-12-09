---
title: State machines
version: 1.0
status: validated
date: 2026-12-15
author: Technical Architect
audience: Developers, Testers
---

# State machines

**Why this document?** To formalise the allowed transitions of the objects that
have a lifecycle. Prevents invalid transitions and gives the test plan its cases.

---

## Prospect lifecycle

```mermaid
stateDiagram-v2
    [*] --> new
    new --> contacted
    contacted --> qualified
    contacted --> lost
    qualified --> quoted
    quoted --> won
    quoted --> lost
    quoted --> contacted : needs more info
    won --> [*]
    lost --> [*]
```

| From | To | Trigger | Actor |
|---|---|---|---|
| new | contacted | first contact made | account_manager |
| contacted | qualified | need confirmed | account_manager |
| contacted | lost | no response / refusal | account_manager |
| qualified | quoted | at least one quote sent | account_manager |
| quoted | won | at least one quote accepted | account_manager |
| quoted | lost | all quotes rejected / expired | account_manager |
| quoted | contacted | needs more info | account_manager |

---

## Quote lifecycle (BR-02)

```mermaid
stateDiagram-v2
    [*] --> draft
    draft --> pending_approval : premium > 1M XOF
    draft --> sent : premium <= 1M XOF
    pending_approval --> draft : sales_manager rejects
    pending_approval --> sent : sales_manager approves
    draft --> sent : assistant (blocked)
    sent --> accepted
    sent --> rejected
    sent --> expired : validity_until passed
    accepted --> [*]
    rejected --> [*]
    expired --> [*]
```

| From | To | Condition | Actor |
|---|---|---|---|
| draft | pending_approval | premium > 1,000,000 XOF | account_manager |
| draft | sent | premium ≤ 1,000,000 XOF | account_manager |
| pending_approval | sent | approved | sales_manager |
| pending_approval | draft | rejected | sales_manager |
| draft | sent | — | assistant (blocked, BR-10) |
| sent | accepted | client accepts | account_manager |
| sent | rejected | client refuses | account_manager |
| sent | expired | validity_until < today | system (daily job) |

**Transition rules:**
- Any edit of an approved quote resets it to `draft` (OP-08, decision D-005).
- Expiry runs as a daily cron.
- Every transition writes an `audit_log` row (BR-11).

---

## Follow-up lifecycle

```mermaid
stateDiagram-v2
    [*] --> planned
    planned --> done
    planned --> overdue : due_at < today
    overdue --> done
    done --> [*]
```

| From | To | Condition |
|---|---|---|
| planned | done | AM marks it done |
| planned | overdue | daily job at 00:00 |
| overdue | done | AM marks it done |

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Technical Architect | Created |
| 1.0 | 2026-12-15 | Technical Architect | Validated |

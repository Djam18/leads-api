---
title: State machines
version: 1.1
status: in review
date: 2026-12-13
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
    draft --> pending_approval: submit revision above threshold
    pending_approval --> draft: return or revise
    pending_approval --> pending_approval: approve revision
    draft --> sent: confirm prepared dispatch at or below threshold
    pending_approval --> sent: confirm prepared approved dispatch
    sent --> accepted: record accepted offer
    sent --> rejected: record client refusal
    sent --> expired: local expiry elapsed
```

| Action | Conditions | Actor |
|---|---|---|
| Submit | Complete revision and maximum gross annual premium above 1,000,000 XOF | Scoped account manager or sales manager |
| Approve / return | Expected pending revision, documented decision | Sales manager distinct from submitter |
| Prepare final PDF | Complete and valid revision. Approval of the same revision above threshold | Scoped account manager or sales manager |
| Cancel preparation | No external sharing. Audit cancellation and release edit lock | Scoped account manager or sales manager |
| Confirm dispatch | Active prepared PDF, current approval where required, still valid at confirmation | Scoped account manager or sales manager |
| Accept or reject | Sent and valid. Acceptance identifies an offer on the sent revision | Scoped account manager or sales manager |
| Expire | Sent and effective validity date before local today | Daily job |

Preparation and approval are metadata on the revision. The UI shows the approval and preparation steps explicitly. A sent quote stays locked. The server checks expiry for all time-sensitive interactive actions and records transitions atomically with audit events.

## Follow-up lifecycle

| State | Rule |
|---|---|
| Planned | `done_at` is empty and `due_at` is today or later in Cotonou |
| Overdue | `done_at` is empty and `due_at` is before today |
| Done | `done_at` is set by a user entitled to handle the follow-up |

The API derives overdue during reads. Repeating completion returns the original completion date.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Technical Architect | Created |
| 1.0 | 2026-12-15 | Technical Architect | Validated |
| 1.1 | 2026-12-13 | Project team | Align portfolio design and evidence |

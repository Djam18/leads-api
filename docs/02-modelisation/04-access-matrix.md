---
title: Access matrix (role × action)
version: 1.1
status: in review
date: 2026-12-13
author: Technical Architect
audience: Developers, Testers
---

# Access matrix

**Why this document?** To state, one row per action, who is allowed. This is
BR-06 and BR-10 made concrete. Every "✗" is a test case.

Legend: ✓ allowed · ✗ forbidden · ⚿ allowed only on own records

| Action | admin | sales_manager | account_manager | assistant |
|---|---|---|---|---|
| View all prospects | ✓ | ✓ | ✗ | ✗ |
| View own prospects | ✓ | ✓ | ⚿ | ⚿ |
| Create prospect | ✓ | ✓ | ✓ | ✓ |
| Edit prospect | ✓ | ✓ | ⚿ | ⚿ |
| Archive prospect | ✓ | ✗ | ✗ | ✗ |
| View all quotes | ✓ | ✓ | ✗ | ✗ |
| View own quotes | ✓ | ✓ | ⚿ | ⚿ |
| Create quote | ✓ | ✓ | ✓ | ✓ |
| Edit quote (draft) | ✓ | ✓ | ⚿ | ⚿ |
| Submit for approval | ✓ | ✓ | ⚿ | ✗ |
| Approve / return revision | ✗ | ✓ if distinct from submitter | ✗ | ✗ |
| Prepare final PDF / confirm external dispatch | ✗ | ✓ | ⚿ after applicable approval | ✗ (BR-10) |
| Download already prepared client PDF | ✓ | ✓ | ⚿ | ✗ |
| View commission | ✓ | ✓ | ✗ (BR-04) | ✗ |
| Reassign prospect | ✓ | ✓ | ✗ | ✗ |
| Manage users | ✓ | ✗ | ✗ | ✗ |
| Manage commission rates | ✓ | ✗ | ✗ | ✗ |
| Manage insurers | ✓ | ✓ | ✗ | ✗ |
| View audit log | ✓ | ✓ | ✗ | ✗ |
| Export prospects CSV | ✓ | ✗ | ✗ | ✗ |

For assistants, the ownership mark means explicit assignment to a prospect or quote for preparation. Each new prospect or quote has an active account manager as its business owner. The assistant’s assignment must be checked server-side with the case identifier. A manager can work across the portfolio. Audit access, bulk export and quote approval are explicit capabilities.

## How this is enforced

- **Server-side** on every endpoint (NFR-13), not in the UI.
- The UI mirrors the matrix for UX, but is not trusted.
- Any deviation from this table is a bug, not a config option.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Technical Architect | Created |
| 1.0 | 2026-12-15 | Technical Architect | Validated |
| 1.1 | 2026-12-13 | Project team | Align portfolio design and evidence |

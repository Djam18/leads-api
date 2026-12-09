---
title: Access matrix (role × action)
version: 1.0
status: validated
date: 2026-12-15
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
| Delete prospect (soft) | ✓ | ✓ | ✗ | ✗ |
| View all quotes | ✓ | ✓ | ✗ | ✗ |
| View own quotes | ✓ | ✓ | ⚿ | ⚿ |
| Create quote | ✓ | ✓ | ✓ | ✓ |
| Edit quote (draft) | ✓ | ✓ | ⚿ | ⚿ |
| Submit for approval | ✓ | ✓ | ⚿ | ✗ |
| Approve / reject quote | ✓ | ✓ | ✗ | ✗ |
| Send quote (status → sent) | ✓ | ✓ | ⚿ if ≤ 1M | ✗ (BR-10) |
| Export client PDF | ✓ | ✓ | ⚿ | ✗ |
| View commission | ✓ | ✓ | ✗ (BR-04) | ✗ |
| Edit commission | ✓ | ✓ | ✗ | ✗ |
| Manage users | ✓ | ✗ | ✗ | ✗ |
| Manage commission rates | ✓ | ✗ | ✗ | ✗ |
| Manage insurers | ✓ | ✓ | ✗ | ✗ |
| View audit log | ✓ | ✓ | ✗ | ✗ |
| Export prospects CSV | ✓ | ✓ | ✗ | ✗ |

## How this is enforced

- **Server-side** on every endpoint (NFR-13), not in the UI.
- The UI mirrors the matrix for UX, but is not trusted.
- Any deviation from this table is a bug, not a config option.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Technical Architect | Created |
| 1.0 | 2026-12-15 | Technical Architect | Validated |

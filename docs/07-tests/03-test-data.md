---
title: Test data
version: 0.1
status: in review
date: 2026-12-15
author: Testeur
audience: Developers
---

# Test data

**Why this document?** So every developer runs the same fixtures, and so demo
data looks realistic without leaking real client data.

<!-- FILL AT STEP 6 -->

## Fixture files

| File | Purpose |
|---|---|
| \`fixtures/users.json\` | 1 admin, 1 sales manager, 2 account managers, 1 assistant |
| \`fixtures/insurers.json\` | 4 fictional insurers (names must be clearly fictional) |
| \`fixtures/prospects.json\` | 20 prospects across lines |
| \`fixtures/quotes.json\` | 10 quotes: 5 draft, 2 pending, 3 sent |
| \`fixtures/import-sample.xlsx\` | 20-row import file mirroring OP-04 |

## Rules

- **Never** use real client data in fixtures.
- Fixtures must cover every BR: at least one case per rule.
- Amounts in XOF, integers only (BR-08).
- Health fixtures include only \`number_of_beneficiaries\` and \`number_of_dependants\` (BR-07).

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Testeur | Created |

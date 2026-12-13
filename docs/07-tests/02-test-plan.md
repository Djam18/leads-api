---
title: Test plan
version: 0.2
status: in progress
date: 2026-12-15
author: Testeur
audience: Developers
---

# Test plan

**Why this document?** One row per test case, linking US, BR, and status. It is
filled increment by increment, as tests are written.

<!-- FILL INCREMENTALLY AT STEP 6 AND STEP 7 -->

## Format

| TC | Type | US | BR | Status |
|---|---|---|---|---|
| TC-US-01-login-ok | integration | US-01 | — | todo |
| TC-US-01-login-bad | integration | US-01 | — | todo |
| TC-BR-03-approval-required | integration | US-17 | BR-03 | todo |
| TC-BR-04-no-commission-in-pdf | integration | US-21 | BR-04 | todo |
| ... | | | | |

## Filled so far

| TC | Type | US | Coverage |
|---|---|---|---|
| TC-US-01-session | integration | US-01, US-02, US-04 | Valid credentials, normalized email, role, login audit, cookie rotation and server-side revocation. |
| TC-US-01-lock | integration | US-01 | Five failed attempts, generic denial including unknown accounts, recovery after the lock expires. |
| TC-US-02-cookie-actions | integration | US-02 | Browser action header required and OpenAPI contract served. |

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Testeur | Created |
| 0.2 | 2026-12-13 | Developer | Record the login and session regression tests |

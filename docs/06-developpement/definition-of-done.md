---
title: Definition of Done
version: 1.0
status: validated
date: 2026-12-15
author: Project Manager
audience: Project team, Client
---

# Definition of Done

**Why this document?** Without it, "done" means "it compiles on my machine".
The DoD makes "done" objective.

## An increment is Done when

1. Every user story in scope has been **demonstrated on staging** to the
   client (or their delegate) and **accepted** in writing.
2. Every user story has a test case in `07-tests/02-test-plan.md`. For each feature, automate its happy path, input limits, error paths and access rules. Cover migration, recovery and concurrency when the feature depends on them. Add a browser test for user-facing workflows and record any case that still requires manual verification.
3. All tests pass in CI on the increment's final commit.
4. Coverage on business logic ≥ 70% (NFR-24).
5. Every `BR-xx` touched by the increment has its dedicated test (BR-04 is
   a permanent one).
6. Documentation for the increment is updated:
   - `increment-XX-*.md` completed
   - any new `OP-xx` closed or opened
   - any new `D-xxx` decision logged in `06-key-decisions.md`
7. The `openapi.yaml` is updated if the API changed.
8. A tagged release exists (`v0.X.0`) with a one-line entry in `changelog.md`.

## An increment is **not** Done if

- any test is skipped "temporarily"
- the demo was done by the developer, not the product owner
- the client has not accepted (even informally is not enough)
- a `BR-xx` is enforced "in the UI only"

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 1.0 | 2026-12-15 | Project Manager | Created |

---
title: Git branching strategy
version: 1.1
status: in review
date: 2026-12-13
author: Technical Architect
audience: Developers
---

# Git branching strategy

## ACC Working Branches

- `develop` is the current integration branch for ACC. It contains the development foundation and design documentation. Advance this branch in reviewable, demonstrable increments.
- `feature/auth-connexion-session` contains the first sign-in prototype. Integrating it is a separate change after reviewing the authentication mechanism and tests.
- `origin/master` has a distinct backend history. The choice of a shared release branch is a project decision to be recorded before the two histories converge.
- For a new increment, start from the integration branch and keep the changes demonstrable and easy to review. Before editing files, confirm the active branch and locate local changes.

## Commit message format

Conventional Commits:

```
<type>(<scope>): <subject>

<body optional>
```

Types: `feat`, `fix`, `docs`, `test`, `refactor`, `chore`, `ci`.
Scope: `auth`, `prospect`, `quote`, `pdf`, `dashboard`, `import`.

Examples:
- `feat(quote): generate QTYYYY-NNNN number under lock`
- `fix(pdf): exclude commission fields (BR-04)`

## Pull request rules

- Title in the same format as commits.
- Description links the user story (`Closes US-13`).
- At least 1 reviewer.
- CI must be green.
- Merge into the designated integration branch after review and successful CI. Keep the PR title as the squash commit message if squash merging.

## Tags

- `v0.1.0` — Increment 1 complete
- `v0.2.0` — Increment 2 complete
- `v1.0.0` — Production go-live

Semantic versioning: `MAJOR.MINOR.PATCH`.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 1.0 | 2026-12-15 | Technical Architect | Created |
| 1.1 | 2026-12-13 | Project team | Document develop as the current ACC integration branch |

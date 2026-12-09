---
title: Git branching strategy
version: 1.0
status: validated
date: 2026-12-15
author: Technical Architect
audience: Developers
---

# Git branching strategy

**Why this document?** To avoid merge chaos and guarantee that `main` is always
deployable.

## Model: trunk-based with short-lived branches

- `main` — always green, always deployable.
- `feature/<short-description>` — one per user story, maximum 3 days.
- `fix/<short-description>` — bug fixes.
- `hotfix/<short-description>` — production incidents, merged directly to `main`.

No long-lived `develop` branch. No release branches (tags suffice).

## Commit message format

Conventional Commits:

```
<type>(<scope>): <subject>

<body optional>
```

Types: `feat`, `fix`, `docs`, `test`, `refactor`, `chore`, `ci`.
Scope: `auth`, `prospect`, `quote`, `pdf`, `dashboard`, `import`.

Examples:
- `feat(quote): generate DEV-YYYY-NNNN number under lock`
- `fix(pdf): exclude commission fields (BR-04)`

## Pull request rules

- Title in the same format as commits.
- Description links the user story (`Closes US-13`).
- At least 1 reviewer.
- CI must be green.
- Squash merge to `main`, keeping the PR title as commit message.

## Tags

- `v0.1.0` — Increment 1 complete
- `v0.2.0` — Increment 2 complete
- `v1.0.0` — Production go-live

Semantic versioning: `MAJOR.MINOR.PATCH`.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 1.0 | 2026-12-15 | Technical Architect | Created |

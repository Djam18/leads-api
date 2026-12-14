---
title: Git branching strategy
version: 1.1
status: in review
date: 2026-12-13
author: Technical Architect
audience: Developers
---

# Git branching strategy

## Branches de travail ACC

- `develop` est la branche d’intégration actuelle d’ACC. Elle contient le socle de développement et la documentation de conception. Faire évoluer cette branche par incréments revus et démontrables.
- `feature/auth-connexion-session` porte le prototype du premier parcours de connexion. Sa réintégration est un changement distinct après revue du mécanisme d’authentification et des tests.
- `origin/master` porte un historique backend distinct. Le choix d’une branche de publication commune est une décision de projet à consigner avant de faire converger les deux historiques.
- Pour un nouveau lot, partir de la branche d’intégration et garder les changements démontrables et faciles à revoir. Avant de modifier des fichiers, confirmer la branche active et repérer les changements locaux.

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

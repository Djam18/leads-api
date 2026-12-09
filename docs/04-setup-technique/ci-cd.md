---
title: CI/CD pipeline
version: 1.0
status: validated
date: 2026-12-15
author: Technical Architect
audience: Developers
---

# CI/CD pipeline

**Why this document?** To describe what happens automatically on every push,
so nobody has to remember it.

## On every push (CI)

1. Lint frontend and backend.
2. Type-check (TypeScript, mypy).
3. Run backend unit tests + coverage (must be ≥ 70% on `business/`, NFR-24).
4. Run frontend unit tests.
5. Build frontend (catches missing imports early).
6. Build API Docker image.
7. Run **BR-04 test** specifically: generate a PDF from a fixture quote and
   assert no `commission` string appears.

Failures block merging to `main`.

## On merge to `main` (CD)

1. Build versioned Docker image, tag with commit SHA.
2. Push to image registry.
3. Deploy to staging automatically.
4. Run smoke tests on staging (login, create prospect, create quote, PDF export).
5. **Manual gate** to deploy to production.
6. Production deploy: rolling restart, DB migration first (forward-only).
7. Post-deploy smoke test; if it fails, auto-rollback to previous image.

## Scheduling

- Nightly: full Playwright end-to-end suite against staging.
- Nightly: database backup to off-site storage.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 1.0 | 2026-12-15 | Technical Architect | Created |

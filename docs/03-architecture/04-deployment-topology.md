---
title: CI/CD pipeline
version: 1.1
status: validated
date: 2026-12-15
author: Technical Architect
audience: Developers
---

# CI/CD pipeline

**Why this document?** To describe what happens automatically on every push,
so nobody has to remember it.

## On every push (CI)

1. **Lint**
   - Frontend: ESLint + Prettier.
   - Backend: Checkstyle (Google style) + SpotBugs.
2. **Type/quality check**
   - Frontend: `tsc --noEmit`.
   - Backend: `mvn compile` with warnings-as-errors on selected categories.
3. **Unit tests + coverage**
   - Backend: `mvn test` (JUnit 5, Mockito).
   - Coverage: JaCoCo, must be ≥ 70% on `service/` packages (NFR-24).
4. **Integration tests**
   - `mvn verify` with Testcontainers (PostgreSQL image).
5. **Frontend unit tests**
   - `npm test` (Vitest).
6. **Build**
   - Backend: `mvn package` → fat JAR, then Docker image.
   - Frontend: `npm run build` → static assets.
7. **Dependency audit**
   - Backend: OWASP dependency-check Maven plugin.
   - Frontend: `npm audit --audit-level=high`.
8. **BR-04 dedicated test**
   - A JUnit integration test generates a PDF from a fixture quote and asserts
     no `commission` string appears in the byte stream.

Failures block merging to `main`.

## On merge to `main` (CD)

1. Build versioned Docker images (api, front), tag with commit SHA.
2. Push to registry.
3. Deploy to staging automatically.
4. Run smoke tests on staging:
   - login, create prospect, create quote, PDF export (BR-04 again).
5. **Manual gate** to deploy to production.
6. Production deploy:
   - Flyway migrations run first (`mvn flyway:migrate` or Spring Boot's
     startup migration — see `10-deploiement/01-deployment-procedure.md`).
   - Rolling restart of api container.
7. Post-deploy smoke test; if it fails, auto-rollback to previous image.

## Scheduling

- Nightly: full Playwright end-to-end suite against staging.
- Nightly: database backup to off-site storage.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 1.0 | 2026-12-15 | Technical Architect | Created |
| 1.1 | 2026-12-15 | Technical Architect | Maven, JaCoCo, OWASP, Spring Boot stack |
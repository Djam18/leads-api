# Resuming Work on ACC

ACC turns offers from several insurers into a brokerage proposal. The MVP covers accounts, prospects and follow-ups, quote comparison and approval, client PDFs, the dashboard, and Excel import. Policy issuance, claims, and payment collection are out of scope. The portal uses French, amounts are whole XOF, and business dates use `Africa/Porto-Novo`.

## Handoff · December 17, 2026

- **Accounts and prospects** · Server-side sessions with CSRF protection, account administration at `/admin/comptes`, the register at `/prospects`, and asynchronous CSV export.
- **Pipeline, follow-ups, and drafts** · The pipeline board and follow-up scheduling, completion, and tracking are available. From a prospect record, an account manager can create a numbered draft quote and change its validity date with a revision check. [Published contract](05-ux-api/openapi.yaml)
- **Next step** · Enter insurer offers in a draft (US-14), then implement comparison and recommendation. The quote increment also includes connecting pipeline transitions to quote events. [User stories](01-specification/01-user-stories.md) · [MVP plan](superpowers/plans/2026-12-13-implementation-mvp.md)
- **Latest application verification** · The API suite passed with Testcontainers (48 tests) and frontend static validation passed. Playwright passed 17 scenarios on the full run, with one account scenario recovering on retry and one timing out while waiting for an email. Both account scenarios passed on a fresh stack in isolation. [Validation commands](07-tests/05-validation-automation.md)
- **Architecture and data** · The router and providers are under `front/src/app/`. Draft quote errors expose stable codes, and pull requests check that existing Flyway migrations stay intact. [Module conventions](03-architecture/07-module-conventions.md) · [PostgreSQL query baseline](03-architecture/08-prospect-query-baseline.md)

- **Release readiness** · The local Compose/Caddy smoke and five browser checks passed. A disposable PostgreSQL 17 database restored the synthetic backup in 4–5 seconds. Hosted staging, the previous digest rollback, off-site recovery and alert delivery still need environment verification. [Staging procedure](10-deploiement/01-deployment-procedure.md) · [Restore exercise](10-deploiement/03-backup-restore.md)

Use the [documentation map](CONTEXT-MAP.md) to resume work and the [compliance notes](08-securite-conformite/02-compliance-notes.md) for conditions on using real data.

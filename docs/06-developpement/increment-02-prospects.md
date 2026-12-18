---
title: Increment 2 — Prospect management
version: 0.1
status: draft
date: 2026-12-15
author: Developer
audience: Project team, Client
---

# Increment 2 — Prospect management

**Why this document?** To log what was actually delivered, demoed, and accepted
for this increment, per the Definition of Done.

## Scope

- User stories: US-05 to US-09
- BR-09 covers duplicate detection and overrides. Portfolio access follows the [access matrix](../02-modelisation/04-access-matrix.md).

## Demo script (target: 5 to 10 minutes)

1. Sign in as a portfolio manager. Search by contact name, phone or line of interest, then reload the second page of the unfiltered register.
2. Create a prospect with an existing phone number. Review the warning, enter a reason and confirm the override.
3. Edit the prospect and add a dated note. Open the history and reload the record.
4. Sign in as an administrator. Reassign a record, download the active register as CSV and archive the record.

## Delivered

- The register, record view and forms are available at `/prospects`. The V4 migration and the demo dataset are documented in the [local setup guide](../04-setup-technique/local.md#seeding-the-prospect-register).
- The history shows prospect changes and notes. Pipeline transitions and follow-ups are scheduled for increment 3. Quote events are scheduled for increment 4.
- Local verification passed 41 API tests and 14 Chromium scenarios. JaCoCo measured 89.5% line coverage and 77.3% branch coverage for the prospects package.
- A local run of 300 searches over 1,000 prospects with 15 sessions measured p95 at 507 ms while Maven tests were still running and 314 ms after they finished. The reference workload with a concurrent import is scheduled for the import increment.
- The demo seed lives in `db/seed/prospects`. V5 adds a PostgreSQL queue for the CSV, and administrators can follow the request after reloading the register.

## Client feedback

- _(to fill after the demo)_

## Decisions and open points raised

- _(link to `06-key-decisions.md` or `07-open-points.md` if any)_

## DoD checklist

- [ ] All stories demonstrated on staging
- [ ] Client accepted in writing
- [x] Test cases added to `07-tests/02-test-plan.md`
- [ ] CI green on final commit
- [x] Coverage ≥ 70% on business logic
- [x] Documentation updated
- [x] `openapi.yaml` updated
- [ ] Tagged as `v0.2.0` and added to `changelog.md`

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Project Manager | Template created |

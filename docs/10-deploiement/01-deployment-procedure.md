---
title: Deployment procedure
version: 1.0
status: validated
date: 2026-12-15
author: Technical Architect
audience: Developers
---

# Deployment procedure

**Why this document?** So a deploy takes 10 minutes and never surprises anyone.

## Prerequisites

- CI green on the target commit
- Staging smoke tests green
- Manual approval from Project Manager
- Backup from the last 24h confirmed in object storage (NFR-07)

## Steps

1. **Tag** the release: \`git tag v0.X.0 && git push --tags\`.
2. **CI** builds the image and pushes with the tag.
3. **Staging** receives the image automatically; smoke tests run.
4. **Manual gate**: Project Manager approves promotion.
5. **Backup**: trigger an on-demand dump before migration.
   \`./scripts/backup.sh pre-deploy\`
6. **Migrate**: \`docker compose run --rm api alembic upgrade head\`.
   Migration is forward-only and tested on staging.
7. **Deploy**: \`docker compose pull && docker compose up -d --no-deps api front\`.
   Rolling restart, zero downtime.
8. **Smoke test**: \`./scripts/smoke.sh\`.
9. **Announce** in the project channel.

## Rollback

If smoke test fails:

1. \`docker compose up -d --no-deps api front@<previous-tag>\`
2. Restore DB from the pre-deploy backup **only if** the failed migration
   was not backward-compatible.
3. Open an incident (S2 minimum).

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 1.0 | 2026-12-15 | Technical Architect | Created |

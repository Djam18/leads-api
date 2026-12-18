---
title: Runbook — what to do when things break
version: 1.1
status: in review
date: 2026-12-13
author: Technical Architect
audience: Developers, On-call
---

# Runbook

**Why this document?** At 3 pm on a Saturday, nobody wants to invent a procedure.

## Symptom → Action table

| Symptom | First check | Action |
|---|---|---|
| Site unreachable | \`curl -I https://app.acc.example\` | If DNS ok, check Caddy: \`docker compose logs front\`. Restart: \`docker compose restart front\`. |
| API 500 on all endpoints | \`docker compose logs api\` | Check the PostgreSQL service, disk, connection pool and recent changes. Recover or restore using the documented procedure if the data service cannot resume. |
| API 500 on a single endpoint | \`docker compose logs api \\| grep <endpoint>\` | Likely a bug — deploy a hotfix. |
| DB disk full | \`df -h\` | Stop nonessential writes, identify the source of disk pressure and preserve the audit retention policy. |
| PDF export produces commission fields (BR-04) | Block public PDF delivery at Caddy and verify the route is inaccessible. | Open S2 incident. Fix before re-enabling. |
| Slow responses (>2s) | \`docker stats\` | If CPU saturated, upgrade VPS tier. If DB slow, check pg_stat_activity. |
| Login failures spike | \`grep AUTH_ /var/log/api.log\` | Could be brute force; check source IPs; tighten rate limit. |
| Backup missing | Check object storage | Create and verify a manual dump using the [backup procedure](03-backup-restore.md). |

## Emergency contacts

_To be filled before go-live._

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 1.0 | 2026-12-15 | Technical Architect | Created |
| 1.1 | 2026-12-13 | Project team | Align portfolio design and evidence |

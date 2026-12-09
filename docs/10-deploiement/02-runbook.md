---
title: Runbook — what to do when things break
version: 1.0
status: validated
date: 2026-12-15
author: Technical Architect
audience: Developers, On-call
---

# Runbook

**Why this document?** At 3 pm on a Saturday, nobody wants to invent a procedure.

## Symptom → Action table

| Symptom | First check | Action |
|---|---|---|
| Site unreachable | \`curl -I https://app.acc.example\` | If DNS ok, check Caddy: \`docker compose logs caddy\`. Restart: \`docker compose restart caddy\`. |
| API 500 on all endpoints | \`docker compose logs api\` | Check DB connection. If DB unreachable, \`docker compose restart db\`. |
| API 500 on a single endpoint | \`docker compose logs api \\| grep <endpoint>\` | Likely a bug — deploy a hotfix. |
| DB disk full | \`df -h\` | Archive old audit logs to cold storage, then clean. |
| PDF export produces commission fields (BR-04) | **Immediately** disable the route: \`feature_flag.pdf_export=false\`. | Open S2 incident. Fix before re-enabling. |
| Slow responses (>2s) | \`docker stats\` | If CPU saturated, upgrade VPS tier. If DB slow, check pg_stat_activity. |
| Login failures spike | \`grep AUTH_ /var/log/api.log\` | Could be brute force; check source IPs; tighten rate limit. |
| Backup missing | Check object storage | Manual backup: \`./scripts/backup.sh manual\`. |

## Emergency contacts

_To be filled before go-live._

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 1.0 | 2026-12-15 | Technical Architect | Created |

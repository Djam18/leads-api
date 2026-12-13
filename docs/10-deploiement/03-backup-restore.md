---
title: Backup and restore
version: 1.1
status: in review
date: 2026-12-13
author: Technical Architect
audience: Developers, On-call
---

# Backup and restore

**Why this document?** Backups are worthless until you've restored one.

## Policy

| Item | Value | Source |
|---|---|---|
| Frequency | Daily (02:00 local time) | E5, NFR-07 |
| Retention | 30 days | NFR-07 |
| Location | Off-site object storage | ADR-A4 |
| Encryption | At rest, provider-managed + our KMS key | NFR-16 |
| RPO | 24 h | NFR-08 |
| RTO | 4 h | NFR-09 |

## Backup script

\`./scripts/backup.sh\` produces a compressed \`pg_dump\`, uploads it, and records
its checksum in \`audit_log\`. It runs both from cron and manually.

## Restore on a replacement host

Provision a clean host with the pinned PostgreSQL major version and application release. Recover backup credentials, configuration and encryption keys through the operator’s recovery channel. Verify the manifest and checksum, and test without routing public traffic. PostgreSQL stores final PDFs with the business records. Include a PDF byte-check and one privileged and one scoped access check in the restore exercise. Record elapsed time and the latest restored business timestamp.

## Restore procedure

1. Download the target dump from object storage.
2. Stop the API: \`docker compose stop api cron\`.
3. Restore into a fresh DB:
   \`createdb acc_restore && pg_restore -d acc_restore dump.pgc\`
4. Point the API to the restored DB via env var.
5. Start API, run smoke tests.
6. If ok, swap DB names, restart.
7. Record the restore test in \`04-test-report.md\`.

## Restore test

**Mandatory**: restore once per month to staging. Untested backups don't count.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 1.0 | 2026-12-15 | Technical Architect | Created |
| 1.1 | 2026-12-13 | Project team | Align portfolio design and evidence |

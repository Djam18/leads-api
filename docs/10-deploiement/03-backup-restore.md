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

## Create and verify a backup

Create a PostgreSQL custom-format dump with `pg_dump -Fc` using the configured backup role. Record its SHA-256 checksum, UTC capture time, database major version, application digest pair and Flyway version in the release record. Upload the dump and manifest via the approved encrypted off-host storage path. Verify the uploaded copy and its retention. Check that recovery credentials and decryption keys can be obtained independently of the lost host.

The local drill script exercises database backup and restore only. Scheduled off-host transfer and retention must be verified in the environment where they are configured.

## Restore to a replacement database

1. Prepare an isolated database with the supported PostgreSQL major version and the roles required by the dump. Keep public traffic routed away from the restore.
2. Download the dump and manifest. Verify the checksum from the backup directory with `sha256sum -c manifest.sha256`.
3. Restore into an empty database using `pg_restore --exit-on-error --single-transaction --dbname=acc_restore dump.pgc`. Verify the stored Flyway history and the latest restored business timestamp.
4. Point the selected application image pair at the restored database and restrict traffic to the operators. Verify health, sign-in, one privileged read and both an allowed and denied portfolio read. When the PDF increment exists, compare downloaded final PDF bytes with the expected checksum.
5. Record backup age, elapsed time to a usable application, digests, data verification and writes lost since the recovery point. Return traffic only after staging verification and the recovery approval for the target environment.

## Local restore drill

Run [`scripts/restore-drill.sh`](../../scripts/restore-drill.sh) with Docker and PostgreSQL 17. It creates two disposable databases, applies the local SQL migrations to the source, seeds synthetic records, captures a custom-format dump and checksum, changes the source, and restores the dump into the empty second database. It checks that the restored quote still matches the backed-up owner, prospect and revision, while the later write exists only on the source.

On December 17, 2026, the local drill verified the checksum and restored the linked synthetic record in **4–5 seconds across two runs**, measured from starting the replacement database through verifying the row. This timing covers a small local database. Measure the staging drill from incident start through recovery of service and record the age of the most recent restored write to assess the 4 h RTO and 24 h RPO. Repeat the staging drill monthly.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 1.0 | 2026-12-15 | Technical Architect | Created |
| 1.1 | 2026-12-13 | Project team | Align portfolio design and evidence |

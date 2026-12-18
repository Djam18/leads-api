# Monitoring

Measure 99% availability over the calendar month during service hours in Cotonou. The portfolio scenario uses Monday–Friday 07:30–18:30 and Saturday 07:30–12:30. Run a one-minute external HTTPS probe that performs a protected read on a synthetic record. Count an expected probe as successful if the read finishes within two seconds. Missing probes and maintenance during service hours consume the budget. Keep the raw monthly observations.

| Signal | Initial alert or observation | First action |
|---|---|---|
| Protected read unavailable | Two consecutive failed probes | Verify from another point and follow the [runbook](02-runbook.md). |
| API errors and latency | Track error counts and p95 by route and verify the sample size | Correlate with release, request ID and database pool activity. |
| Disk, connection pool and worker queues | Disk above 80%, sustained pool saturation or terminal mail failures | Identify the bottleneck and check oldest queued job age and concurrent jobs. |
| Backups | Most recent verified copy is at least 24 hours old | Create a backup, verify off-host presence and update the incident record. |

The application exposes health through `/actuator/health`. With request tracing enabled, use request ID, route template, status and duration. Avoid logging bodies, credentials, tokens and prospect details. Use worker state and job identifiers when investigating background jobs. [System signals](../03-architecture/09-system-readiness.md)

Before promotion, exercise a failed probe against a staging target, confirm delivery and recovery notifications, and record the alert recipient and evidence. The local smoke test exercises the health and protected API routes. Alert delivery and the monthly availability SLI need a configured staging or hosted environment.

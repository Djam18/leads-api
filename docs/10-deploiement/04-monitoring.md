---
title: Monitoring
version: 0.1
status: draft
date: 2026-12-15
author: Technical Architect
audience: On-call
---

# Monitoring

**Why this document?** To state what we watch and when we page someone.

<!-- FILL BEFORE GO-LIVE -->

## What we watch

| Metric | Threshold | Alert |
|---|---|---|
| HTTPS reachable | — | Page on-call |
| API 5xx rate | > 1% over 5 min | Page |
| API p95 latency | > 2 s over 5 min | Notify |
| DB disk | > 80% | Notify |
| Backup succeeded | — | Notify |
| Failed login rate | > 20 / min | Notify |

## Tools

_To be chosen (UptimeRobot, Betterstack, or self-hosted)._

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Technical Architect | Skeleton created |

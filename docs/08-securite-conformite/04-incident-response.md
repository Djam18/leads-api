---
title: Incident response
version: 0.1
status: draft
date: 2026-12-15
author: Project Manager
audience: Project team, Client
---

# Incident response

**Why this document?** Because when something goes wrong, nobody has time to
invent a process.

<!-- FILL BEFORE GO-LIVE -->

## Severity levels

| Level | Example | Target response |
|---|---|---|
| S1 — Critical | Data leak, service down | Immediate |
| S2 — High | Commission appears in a client PDF (BR-04) | Same business day |
| S3 — Medium | One feature broken | Next business day |
| S4 — Low | Cosmetic bug | Next release |

## Playbook (skeleton)

1. Detect (alert, user report).
2. Triage (severity).
3. Contain (e.g. disable PDF export if BR-04 leaks).
4. Fix.
5. Post-mortem within 5 working days.
6. Update this file if the process failed.

## Contact list

_To be filled before go-live._

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Project Manager | Skeleton created |

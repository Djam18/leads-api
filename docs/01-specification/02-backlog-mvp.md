---
title: MVP backlog and prioritisation
version: 1.0
status: validated
date: 2026-12-15
author: Business Analyst
audience: Project team, Client
---

# MVP backlog and prioritisation

**Why this document?** To prioritise user stories with MoSCoW and split
them into increments that can be delivered and demonstrated one by one.

## MoSCoW

| Priority | Meaning | Story count |
|---|---|---|
| **Must** | Required for MVP, blocking | 23 |
| **Should** | Required for MVP, non-blocking | 2 |
| **Could** | Candidate for post-MVP | 0 |
| **Won't** | Explicitly out of scope | see charter §4 |

## Increments

Each increment is a complete functional slice, demoable to the client,
and contains its own tests and documentation.

| # | Increment | Stories | Demo target | Changelog |
|---|---|---|---|---|
| 1 | Authentication and roles | US-01 to US-04 | Sign-in, role enforcement demo | `06-developpement/increment-01-auth.md` |
| 2 | Prospect management | US-05 to US-09 | Create, search, view history | `increment-02-prospects.md` |
| 3 | Sales pipeline | US-10 to US-12 | Kanban + weekly overdue list | `increment-03-pipeline.md` |
| 4 | Quote workflow | US-13 to US-20 | Create, compare, approve a quote | `increment-04-quotes.md` |
| 5 | PDF export | US-21 to US-22 | Branded PDF, commission hidden | `increment-05-pdf-export.md` |
| 6 | Dashboard | US-23 to US-24 | Volumes and conversion | `increment-06-dashboard.md` |
| 7 | Import | US-25 | Import 900 prospects with report | `increment-07-import.md` |

## Dependencies

- Increment 2 depends on Increment 1 (auth).
- Increment 4 depends on Increment 2 (prospect must exist to quote).
- Increment 5 depends on Increment 4 (needs a quote).
- Increment 6 depends on Increments 2 and 4 (needs data).
- Increment 7 depends on Increment 2 (needs prospect model stable).

## Increment goals and demo scripts

Each increment file (`06-developpement/increment-XX-*.md`) will contain:
- the stories delivered
- the demo script (5 to 10 minutes, showing value to the client)
- the acceptance verdict (accepted / changes requested)
- the decisions raised

## Won't (tracked for later)

- Mobile native app
- Auto premium calculation
- Life insurance
- Claims management
- Electronic signature
- Insurer portal integrations

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Business Analyst | Created |
| 1.0 | 2026-12-15 | Business Analyst + Client | Validated |

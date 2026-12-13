---
title: Non-functional requirements
version: 1.1
status: in review
date: 2026-12-13
author: Business Analyst + Technical Architect
audience: Project team, Client
---

# Non-functional requirements

**Why this document?** To state in one place the quality attributes the system
must meet, with measurable targets. These become acceptance criteria in Step 7.

Each requirement has an ID (`NFR-xx`) and will be cited in the test plan.

## Performance

| ID | Requirement | Target | Source |
|---|---|---|---|
| NFR-01 | Page load time on a 3G connection in Cotonou | < 2 s for 90th percentile | E4 |
| NFR-02 | Search across 1,000 prospects | p95 < 500 ms for the search API with 1,000 synthetic prospects under the reference workload | US-07 |
| NFR-03 | Create a comparison quote and export PDF | < 10 min including data entry | Charter §7 |
| NFR-04 | Concurrent users supported | 15 without degradation | A1, charter §5 |

## Availability

| ID | Requirement | Target | Source |
|---|---|---|---|
| NFR-05 | Service availability during office hours | 99% over the calendar month during Cotonou business hours (Mon–Fri 07:30–18:30 and Sat 07:30–12:30 in the portfolio scenario) | E5 |
| NFR-06 | Planned maintenance window | Outside office hours, notified 48h ahead | E5 |

## Reliability

| ID | Requirement | Target | Source |
|---|---|---|---|
| NFR-07 | Daily backup | Automatic, retained 30 days | E5 |
| NFR-08 | Recovery point objective (RPO) | 24 hours | E5 |
| NFR-09 | Recovery time objective (RTO) | 4 hours | E5 |
| NFR-10 | Draft autosave | Every 60 seconds on quote form | Risk register |

## Security

| ID | Requirement | Target | Source |
|---|---|---|---|
| NFR-11 | Password storage | Hashed with a modern algorithm (Argon2id or bcrypt) | Standard practice |
| NFR-12 | Transport | HTTPS only, no plain HTTP | Standard practice |
| NFR-13 | Role enforcement | Checked server-side on every request | BR-06 |
| NFR-14 | Session expiry | 8 hours idle | E5 |
| NFR-15 | Audit log | Every status change, login, role change, kept 12 months | BR-11 |
| NFR-16 | Secrets | Not committed to Git, managed via environment variables | Standard practice |

## Data

| ID | Requirement | Target | Source |
|---|---|---|---|
| NFR-17 | Currency | XOF, integers only | BR-08 |
| NFR-18 | Language | French only | E3 |
| NFR-19 | No medical data | Schema check: no column stores medical info | BR-07 |
| NFR-20 | Data export | admin can export all prospects to CSV | Client request |

## Accessibility and browsers

| ID | Requirement | Target | Source |
|---|---|---|---|
| NFR-21 | WCAG level | 2.1 level A minimum | Good practice |
| NFR-22 | Keyboard navigation | All forms navigable without mouse | NFR-21 |
| NFR-23 | Browser support | Latest Chrome, Firefox, Safari, plus Chrome Android | A5 |

## Maintainability

| ID | Requirement | Target |
|---|---|---|
| NFR-24 | Automated test coverage | ≥ 70% of business logic |
| NFR-25 | Continuous integration | Every commit builds and passes tests |
| NFR-26 | Documentation | Every folder has a README |

## Reference workload

At the fictional rate of 120 new prospects and 90 quotes per month, two years add approximately 2,880 prospects and 2,160 quotes, before archival. The initial import adds about 900 leads. An illustrative average of 200 KiB per final PDF gives about 422 MiB for 2,160 PDFs. Measure actual size on the demo fixtures before sizing storage and backups.

Use 15 interactive users for the operational baseline and measure a 900-row import alongside normal searches. Track client and server latency separately. See the [test plan](../07-tests/02-test-plan.md) and the [monitoring definition](../10-deploiement/04-monitoring.md).

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Business Analyst + Architect | Created |
| 1.0 | 2026-12-15 | Business Analyst + Architect | Validated |
| 1.1 | 2026-12-13 | Project team | Align portfolio design and evidence |

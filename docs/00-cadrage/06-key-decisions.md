---
title: Key decisions (lightweight ADR)
version: 1.1
status: in review
date: 2026-12-13
author: Project Manager
audience: Whole project team, Client
---

# Key decisions

**Why this document?** To log important decisions, their context
and their consequences, so they are not reopened three months later.
Format inspired by *Architecture Decision Records*.

## D-001 — Incremental approach rather than waterfall

- **Date**: 2026-12-09
- **Status**: accepted
- **Context**: the business is being discovered as the project progresses. A waterfall approach (document everything → code everything → test everything → deploy) risks delivering an unsuitable tool.
- **Decision**: deliver complete functional slices (mockup → code → tests → client demo) validated one by one.
- **Alternatives rejected**: waterfall, throwaway prototype.
- **Consequences**: documentation produced incrementally; progressive acceptance; client involvement required at every slice.

## D-002 — Quote = manual entry and comparison (Case B)

- **Date**: 2026-12-09
- **Status**: accepted
- **Context**: "quote" can mean premium calculation (Case A) or formatting received offers (Case B).
- **Decision**: the tool **enters and formats** offers obtained from insurers. It does **not calculate** the premium.
- **Alternatives rejected**: tariff calculation engine (complex, regulated, out of MVP scope).
- **Consequences**: no calculation business rules; dependence on manual entry; possible validation with agents from the first demo.

## D-003 — Frozen fictional client ACC

- **Date**: 2026-12-09
- **Status**: accepted
- **Context**: credible but fictional teaching scenario.
- **Decision**: the ACC profile described in `01-client-profile.md` is **frozen** and reused in every document up to go-live.
- **Consequences**: consistency across documents; any change requires a new version of `01-client-profile.md`.

## D-004 — MVP scope limited to 7 features

- **Date**: 2026-12-09
- **Status**: accepted
- **Context**: the client listed many needs beyond the MVP.
- **Decision**: the MVP covers the 7 features listed in §3 of the project charter. Everything else is **out of scope**.
- **Consequences**: additions require a written decision from the client.

## Portfolio scenario decisions

| ID | Decision | Rationale |
|---|---|---|
| D-005 | Apply the threshold to the maximum annual gross premium. Require approval by a sales manager other than the submitter and tie it to the revision. Prepare the PDF and then confirm external delivery. | Prevent an expensive offer from being shared without approval and distinguish approval from actual delivery. |
| D-006 | Use canonical Beninese phone numbers in the form `+22901XXXXXXXX`. Convert eight-digit to ten-digit numbers only for explicitly Beninese legacy imports. Compare email addresses after trimming surrounding whitespace and lowercasing. | Follow the ARCEP numbering plan for duplicate detection and avoid converting ambiguous numbers. |
| D-007 | Administrators enter effective-dated rates by insurer and insurance line. On acceptance, use the net premium and the rate in effect on the local acceptance date. Round once to the nearest franc, with halves rounded up. Freeze the basis, rate, and amount. If the rate is missing, show “to be supplied” and let acceptance proceed. | Explain historical estimates after rate changes. Demo rates are fictional. |
| D-008 | Preserve the BR-01 format `QTYYYY-NNNN`. Only administrators can export the full CSV and archive prospects. Assistants can prepare an explicitly assigned case and have no access to commissions. | Stabilize the business reference and limit data disclosure. |
| D-009 | Keep the Spring Boot monolith, React, PostgreSQL 17, and single-host deployment. Store the final PDF and delivery data together in PostgreSQL. | Critical operations commit in one transaction and share the same recovery mechanism. |
| D-010 | Use a server-side session with an opaque cookie for the same-origin portal. | Allow immediate revocation using one browser-side session identifier. [Decision and transition](../03-architecture/06-authentication-decision.md) |

See the [evidence file](11-product-evidence.md) for sources and their scope. These decisions apply to the fictional scenario.

## Related technical decisions

[ADR-001 · Proposed incremental modularization](../03-architecture/decisions/ADR-001-modularisation-progressive.md) describes an internal evolution within D-009. Use the [ADR template](../03-architecture/decisions/ADR-TEMPLATE.md) to document architecture decisions and their verification.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-09 | Project Manager | Created |
| 1.0 | 2026-12-09 | Project Manager | Validated |
| 1.1 | 2026-12-13 | Project team | Align portfolio design and evidence |

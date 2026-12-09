---
title: Key decisions (lightweight ADR)
version: 1.0
status: validated
date: 2026-12-09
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

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-09 | Project Manager | Created |
| 1.0 | 2026-12-09 | Project Manager | Validated |

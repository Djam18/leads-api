---
title: Folder 03 — Architecture
version: 1.1
status: in review
date: 2026-12-13
author: Technical Architect
audience: Developers, Client
---

# Folder 03 — Architecture

**Why this folder?** To record the technical architecture and its justifications
(ADRs). Anyone reading this in six months should understand **why** each choice
was made.

## Contents

| # | File | Purpose | Status |
|---|---|---|---|
| 01 | `01-architecture-overview.md` | Global view (front, back, DB, hosting) | Validated |
| 02 | `02-technology-choices.md` | ADRs for each major choice | Validated |
| 03 | `03-security-model.md` | Authentication, authorisation, secrets | Validated |
| 04 | `04-deployment-topology.md` | Target hosting, network and dependencies | In review |
| 05 | `05-workflow-design.md` | Product flows, transactional guarantees and failure handling | In review |
| 06 | `06-authentication-decision.md` | Server-side session and migration | Implemented |
| 07 | [Module and interface conventions](07-module-conventions.md) | Backend and frontend ownership and dependencies | Current guidance |
| 08 | [Prospect query baseline](08-prospect-query-baseline.md) | Measured plans and performance limits | Measured locally |
| 09 | [System readiness](09-system-readiness.md) | Targets, transactions, retry behavior and signals | Release guidance |

## Design and decisions

- [Design drivers](design-drivers.md) and [verifiable quality attributes](../01-specification/04-non-functional-requirements.md)
- [Design policy](design-policy.md), selection tree, and decision matrix
- [Observed patterns](pattern-inventory.md) and [reference catalog](patterns/README.md)
- [ADR template](decisions/ADR-TEMPLATE.md) and [proposed ADR-001](decisions/ADR-001-modularisation-progressive.md)

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 1.0 | 2026-12-15 | Technical Architect | Created |
| 1.1 | 2026-12-13 | Project team | Align portfolio design and evidence |

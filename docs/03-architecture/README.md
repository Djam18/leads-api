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

| 06 | `06-authentication-decision.md` | Server-side session and migration | Implemented on feature/auth-connexion-session |

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 1.0 | 2026-12-15 | Technical Architect | Created |
| 1.1 | 2026-12-13 | Project team | Align portfolio design and evidence |

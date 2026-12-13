---
title: Folder 01 — Functional specification
version: 1.0
status: validated
date: 2026-12-15
author: Business Analyst
audience: Whole project team, Client
---

# Folder 01 — Functional specification

**Why this folder?** To turn the scoping deliverables (folder 00) into a
testable, prioritised list of what the product must do. Every feature listed
here is traced back to a business rule (`BR-xx`) or an open point (`OP-xx`).

## Contents

| # | File | Purpose | Status |
|---|---|---|---|
| 01 | `01-user-stories.md` | All user stories with acceptance criteria | Validated |
| 02 | `02-backlog-mvp.md` | MoSCoW prioritisation and increments | Validated |
| 03 | `03-personas.md` | Four user personas | Validated |
| 04 | `04-non-functional-requirements.md` | Performance, availability, security, i18n | Validated |
| 05 | `05-acceptance-criteria.md` | US ↔ acceptance criteria ↔ BR traceability matrix | Validated |

## Conventions

User story format: **As a** [role], **I want** [action], **so that** [benefit].

Each story has:
- an ID (`US-xx`)
- the business rules it enforces (`BR-xx`)
- acceptance criteria in Given/When/Then form
- a MoSCoW priority
- the increment it belongs to

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 1.0 | 2026-12-15 | Business Analyst | Created |

## Démarrer le premier parcours

Le [guide de développement local](docs/04-setup-technique/local.md) couvre le raccordement à un PostgreSQL et à Mailpit existants ainsi que le démarrage séparé de Spring Boot et Vite. Le même guide décrit la pile Docker Compose facultative pour les clones.

Le [contrat OpenAPI](docs/05-ux-api/openapi.yaml) décrit les opérations livrées et évolue avec chaque lot.

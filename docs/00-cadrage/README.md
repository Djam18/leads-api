# Folder 00 — Discovery and Scoping

This folder holds every deliverable produced **before** the first line of code.

## Purpose

Understand the client's business, set the project boundaries, and produce
a documentation base reused throughout the whole project
(specifications, data modelling, tests, acceptance).

## Contents

| # | File | Purpose | Status |
|---|---|---|---|
| 01 | `01-client-profile.md` | Client identity and organization | Validated |
| 02 | `02-discovery-questionnaire.md` | Discovery interview grid | Validated |
| 03 | `03-interview-minutes.md` | Client answers | Validated |
| 04 | `04-business-glossary.md` | Insurance vocabulary used everywhere | Validated |
| 05 | `05-project-charter.md` | Scope, assumptions, risks, success criteria | Validated |
| 06 | `06-key-decisions.md` | Committed decisions and their rationale | Validated |
| 07 | `07-open-points.md` | Register of uncertain items | In progress |
| 08 | `08-project-management-glossary.md` | Project management terms | Validated |
| 09 | `09-as-is-processes.md` | Current-state processes (before) | In review |
| 10 | `10-business-rules.md` | Business rules referenced everywhere downstream | In review |
| 11 | `11-product-evidence.md` | Public evidence for product choices and Benin context | In review |
## Conventions

**Front-matter metadata in every document**:

    ---
    title: ...
    version: 0.1
    status: draft | in review | validated | obsolete
    date: YYYY-MM-DD
    author: <role>
    audience: <roles>
    ---

**Statuses**:
- `draft`: being written, not reviewed yet
- `in review`: reviewed, waiting for validation
- `validated`: approved, changes require a new version
- `obsolete`: replaced by a newer version

**Versions**:
- `0.x`: scoping phase
- `1.x`: delivered version

Any change to a validated document bumps the version
and adds a line at the bottom of the file's changelog.

## Author (roles)

Documents are signed by a **project role**, not a person:

- `Project Manager`
- `Business Analyst`
- `Technical Architect`
- `Developer`
- `Tester`
- `Client`

## Teaching reminder

Every document starts with "**Why this document?**":
one sentence explaining what it is for and who reads it.
If you cannot answer that question, the document is useless.

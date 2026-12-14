---
title: Data dictionary
version: 1.1
status: in review
date: 2026-12-13
author: Technical Architect
audience: Developers
---

# Data dictionary

**Why this document?** To remove ambiguity from the database schema before
any migration is written. Every column has a name, type, constraint, and
the rule it enforces.

Conventions:
- table names: `snake_case`, plural
- column names: `snake_case`
- every table has `id`, `created_at`, `updated_at`
- soft delete via `deleted_at` (nullable) on user-facing tables

---

## `users`

| Column | Type | Constraints | Notes |
|---|---|---|---|
| id | uuid | PK | |
| email | text | unique, not null, lowercase | OP-09 |
| full_name | text | not null | |
| password_hash | text | not null | NFR-11 |
| role | enum | `admin`, `sales_manager`, `account_manager`, `assistant` | BR-06 |
| is_active | bool | default true | US-03 |
| failed_attempts | int | default 0 | US-01 |
| locked_until | timestamptz | nullable | US-01 |
| created_at | timestamptz | not null | |
| updated_at | timestamptz | not null | |
| deleted_at | timestamptz | nullable | soft delete |

## `insurers`

| Column | Type | Constraints | Notes |
|---|---|---|---|
| id | uuid | PK | |
| name | text | unique, not null | |
| is_active | bool | default true | |
| created_at | timestamptz | not null | |

## `prospects`

| Column | Type | Constraints | Notes |
|---|---|---|---|
| id | uuid | PK | |
| owner_id | uuid | FK users.id, not null | BR-06 |
| full_name | text | not null | |
| phone | text | not null, normalised | OP-09 |
| email | text | nullable, normalised | OP-09 |
| company | text | nullable | |
| line_of_interest | enum | motor, health_individual, health_group, home, business, transit, liability | B1 |
| status | enum | see `03-state-machines.md` | |
| source | text | nullable | |
| notes | text | nullable | |
| duplicate_override | bool | default false | US-05 |
| created_at | timestamptz | not null | |
| updated_at | timestamptz | not null | |
| deleted_at | timestamptz | nullable | |

**Constraints for BR-07:** no column stores medical data. Health-specific
fields are limited to `number_of_beneficiaries` (see `health_details`).

## `health_details`

| Column | Type | Constraints | Notes |
|---|---|---|---|
| prospect_id | uuid | PK, FK prospects.id | one-to-one |
| number_of_beneficiaries | int | not null, ≥ 1 | BR-07 |
| number_of_dependants | int | not null, ≥ 0 | BR-07 |

**Explicitly absent:** diagnoses, treatments, medical history. Adding any
of these requires a new ADR.

## `follow_ups`

| Column | Type | Constraints | Notes |
|---|---|---|---|
| id | uuid | PK | |
| prospect_id | uuid | FK prospects.id, not null | |
| owner_id | uuid | FK users.id, not null | |
| due_at | date | not null | |
| reason | text | not null | |
| done_at | timestamptz | nullable | |
| created_at | timestamptz | not null | |

## `quotes`

| Column | Type | Constraints | Notes |
|---|---|---|---|
| id | uuid | PK | |
| number | text | unique, not null, matches `^QT\d{4}-\d{4}$` | BR-01 |
| prospect_id | uuid | FK prospects.id, not null | |
| owner_id | uuid | FK users.id, not null | |
| status | enum | see `03-state-machines.md` | BR-02 |
| revision | int | ≥ 1 | Content revision |
| line | enum | same values as prospect line_of_interest | Single branch per quote |
| validity_until | date | not null, default +30 days | BR-05 |
| recommendation_offer_id | uuid | FK quote_offers.id, nullable | US-16 |
| recommendation_reason | text | nullable | US-16 |
| approved_by | uuid | FK users.id, nullable | BR-03 |
| approved_at | timestamptz | nullable | BR-03 |
| approval_comment | text | nullable | US-18, reason on decision |
| approved_revision | int | nullable | Approval applies to this content version |
| commission_amount | bigint | nullable, XOF integer | BR-04, BR-12 |
| commission_rate | numeric(5,2) | nullable | BR-12 |
| created_at | timestamptz | not null | |
| updated_at | timestamptz | not null | |

**Access constraint:** `commission_amount` and `commission_rate` are visible
only to `admin` and `sales_manager` roles (BR-04).

## `quote_offers`

| Column | Type | Constraints | Notes |
|---|---|---|---|
| id | uuid | PK | |
| quote_id | uuid | FK quotes.id, not null | |
| insurer_id | uuid | FK insurers.id, not null | |
| coverages | jsonb | not null | list of coverage codes |
| deductible | bigint | not null, XOF integer | BR-08 |
| premium_net | bigint | not null, XOF integer | BR-08 |
| premium_taxes | bigint | not null, XOF integer | BR-08 |
| premium_gross | bigint | not null, XOF integer | Annual gross premium, BR-03 and BR-08 |
| insurer_reference | text | not null | Source offer reference |
| valid_until | date | not null | Bounds effective quote validity |
| special_conditions | text | nullable | C2 |
| created_at | timestamptz | not null | |

## `audit_log`

| Column | Type | Constraints | Notes |
|---|---|---|---|
| id | bigserial | PK | |
| actor_id | uuid | FK users.id | |
| action | text | not null | e.g. `quote.status_changed` |
| target_type | text | not null | `prospect`, `quote`, `user` |
| target_id | uuid | not null | |
| old_value | jsonb | nullable | |
| new_value | jsonb | nullable | |
| created_at | timestamptz | not null | |

**Immutability:** no update or delete allowed on `audit_log` (BR-11).

## `commission_rates`

| Column | Type | Constraints | Notes |
|---|---|---|---|
| id | uuid | PK | |
| insurer_id | uuid | FK insurers.id, not null | |
| line | enum | same as prospect line_of_interest | |
| rate | numeric(5,2) | not null | BR-12 |
| created_at | timestamptz | not null | |
| updated_at | timestamptz | not null | |

## Additional target records and constraints

| Record | Purpose and integrity |
|---|---|
| Session and account action token | Spring Session JDBC persists the portal session. Check its issue time, idle expiry and the account authentication version. Invitation and reset digests are unique, expiring and consumed atomically. Keep only minimal protected delivery material while an SMTP task is pending. |
| Prospect note and assignment | Dated notes record author and prospect. Assistant assignments are explicit and scoped. Keep ownership history through audit. Index active prospect contact keys for shared duplicate checks. |
| Quote sequence and revision | A counter row is unique per local year. Track quote revision, business owner, branch, expected expiry and optional predecessor. Every offer belongs to one quote. Scope the recommendation and accepted offer to the same quote, and freeze the sent offers. |
| Approval and dispatch | Keep submitter, approver, decision, comment, revision and timestamp. Store one active preparation with public snapshot, PDF bytes and checksum. Store one confirmed dispatch per quote with preparation ID, channel, timestamp and owner at dispatch. Acceptance stores the chosen offer and time. |
| Commission | Version the configured rate by effective period for each insurer and line. Forbid overlapping periods. Keep applied net premium, rate and amount alongside acceptance. |
| Imports | Unique key on file fingerprint plus normalisation mode. Maintain counts, row number and reason for rejected rows. The import transaction writes accepted prospects and report together. |

Persist UTC timestamps and derive the business date in `Africa/Porto-Novo`. Use integers for XOF amounts, dates for validity and deadlines, and a decimal percentage for rates.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Technical Architect | Created |
| 1.0 | 2026-12-15 | Technical Architect | Validated |
| 1.1 | 2026-12-13 | Project team | Align portfolio design and evidence |

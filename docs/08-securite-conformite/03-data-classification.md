---
title: Data classification
version: 1.1
status: in review
date: 2026-12-13
author: Technical Architect
audience: Developers
---

# Data classification

**Why this document?** Every field in the data dictionary must be classifiable
as public, internal, or sensitive. This drives who can see it and whether it
can appear in logs, exports, or PDFs.

| Class | Examples | Rules |
|---|---|---|
| **Public** | Insurer names, insurance line labels | Free to display |
| **Internal** | Quote numbers, prospect status, owner | Visible to authenticated users |
| **Sensitive** | Prospect PII (name, phone, email, address), commission, audit log | Role-restricted and excluded from operational logs. A client PDF can include only the minimum identity fields explicitly listed in its public projection. |

## Field-level classification (extract)

| Field | Class | Rule |
|---|---|---|
| \`prospects.full_name\` | Sensitive | Role-restricted, audit on change |
| \`prospects.phone\` | Sensitive | Role-restricted |
| \`prospects.email\` | Sensitive | Role-restricted |
| \`prospects.company\` | Internal | Role-restricted |
| \`prospects.line_of_interest\` | Internal | Free to display |
| \`health_details.number_of_beneficiaries\` | Sensitive | Role-restricted, never in external documents |
| \`commission_amount\` | Sensitive | \`admin\` and \`sales_manager\` only (BR-04) |
| \`commission_rate\` | Sensitive | Same as above |
| \`audit_log.*\` | Sensitive | \`admin\` and \`sales_manager\` only (NFR-15) |
| \`insurers.name\` | Public | Free to display |

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 1.0 | 2026-12-15 | Technical Architect | Created |
| 1.1 | 2026-12-13 | Project team | Align portfolio design and evidence |

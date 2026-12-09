---
title: Discovery interview minutes — ACC
version: 1.0
status: validated
date: 2026-12-14
author: Business Analyst
audience: Project Manager, Client, Whole project team
---

# Interview minutes

**Why this document?** To freeze the client's answers and act as the
single source of truth if a business rule is disputed later.

## Session metadata

| Item | Value |
|---|---|
| Date | 2026-12-14 |
| Duration | 2 h |
| Location | ACC headquarters, Cotonou |
| Client attendees | Mrs. Agossou-Tokpanou (MD), Mr. Dossou (Sales Director) |
| Project attendees | Project Manager, Business Analyst |
| Distribution | Minutes sent to client on 2026-12-15 |

## Answers by theme

### A. Users

| Ref. | Answer |
|---|---|
| A1 | 9 users: MD, Sales Director, 5 account managers, production officer, executive assistant. Target: 15 within two years. |
| A2 | **Administrator** (MD): everything. **Sales manager**: sees the whole portfolio, approves significant quotes, accesses dashboards. **Account manager**: only sees own prospects and quotes. **Assistant**: can enter and view, cannot send a quote. |
| A3 | Comfortable with Excel, WhatsApp, email. No experience with business software. Request: "something simple, not an overengineered beast". |
| A4 | Yes, for any quote whose annual premium exceeds 1,000,000 XOF: Sales Manager approval. Below that, the account manager sends directly. |
| A5 | Mostly desktop in the office. On mobile: read a profile or a quote during a meeting, no heavy entry. |

### B. Insurance lines

| Ref. | Answer |
|---|---|
| B1 | Motor, health (individual and group), multi-risk home, multi-risk business and fire, goods in transit, liability. **Life insurance excluded** for now. |
| B2 | Motor: ~55%. Group health: ~20%. Home and business: ~15%. Transit: ~10%. |
| B3 | Motor: registration, make, model, fiscal power, usage, value, first-registration date. Health: number of beneficiaries and dependents. Home/business: address, nature and value of assets. Transit: nature of goods, route, value. |
| B4 | Individuals, SMEs, associations, NGOs. |

### C. Quotes

| Ref. | Answer |
|---|---|
| C1 | Offers received by email (PDF) or via insurer portals, sometimes by phone. **Manual entry into the tool**, no calculation. |
| C2 | Insurer, selected coverages, deductible, annual premium (net, taxes, gross), validity period, special conditions. |
| C3 | Yes, 2 to 4 insurers per need, shown in a comparison table with the firm's recommendation. |
| C4 | Desired format: `QT-2027-0001`, reset every year. |
| C5 | Draft → Pending approval → Sent → Accepted → Rejected → Expired. |
| C6 | 30 days by default, editable per quote. |
| C7 | Commission paid by the insurer, rate varies by insurer and line. **Internal record only**, never on the client document. |
| C8 | Header with logo and firm contact details, prospect information, comparison table, legal notices, account manager's name. **PDF format**. |

### D. Current setup

| Ref. | Answer |
|---|---|
| D1 | One Excel file per account manager, WhatsApp, emails, paper files. Quotes rebuilt in Word. |
| D2 | Duplicate contacts, forgotten follow-ups, no portfolio overview, time wasted rebuilding quotes, conversion rate unknown. |
| D3 | ~120 new prospects / month, ~90 quotes / month. Conversion rate estimated at 25%, never measured. |
| D4 | Yes: an Excel file of ~900 prospects to import at launch. |
| D5 | No integrations at launch. Accounting kept separately. |

### E. Constraints

| Ref. | Answer |
|---|---|
| E1 | First usable version by early June 2027. |
| E2 | Hosting: 30,000 XOF / month maximum. |
| E3 | French only. Amounts in XOF, no decimals. |
| E4 | Correct connection at the office, frequent outages. Lightweight tool required. |
| E5 | Availability during office hours (7:30 am–6:30 pm, Mon–Sat morning). Daily backup. |

### F. Legal and compliance

| Ref. | Answer |
|---|---|
| F1 | Identity, phone, email, address, occupation, information on the insured assets. Health: number of beneficiaries only, **no medical data**. |
| F2 | No formal declaration to a data protection authority so far. Expecting to be guided. |
| F3 | Each account manager sees only their own files. Sales manager and MD see everything. |
| F4 | No incident so far. An Excel file was once sent to the wrong person by mistake. |

## Decisions made during the interview

- **D1**: insurer offers are entered manually (see `06-key-decisions.md`, decision D-002).
- **D2**: life insurance is out of scope for the first version.
- **D3**: the approval workflow applies only to quotes with an annual premium > 1,000,000 XOF.
- **D4**: commissions are strictly internal, never on the client PDF.

## Open questions

Tracked in `07-open-points.md`.

## Next step

Functional specification (Step 1): turn these answers into user stories.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-14 | Business Analyst | Written live |
| 1.0 | 2026-12-15 | Project Manager | Validated and distributed |

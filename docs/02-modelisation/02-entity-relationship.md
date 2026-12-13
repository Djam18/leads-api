---
title: Entity-relationship diagram
version: 1.3
status: in review
date: 2026-12-13
author: Technical Architect
audience: Developers
---

# Entity-relationship diagram

**Why this document?** To give a visual, reviewable view of the schema.

```mermaid
erDiagram
    users ||--o{ prospects : owns
    users ||--o{ follow_ups : owns
    users ||--o{ quotes : owns
    users ||--o{ audit_log : acts_on
    prospects ||--o| health_details : has
    prospects ||--o{ follow_ups : receives
    prospects ||--o{ quotes : requests
    quotes ||--o{ quote_offers : contains
    quotes |o--o| quote_offers : recommends
    insurers ||--o{ quote_offers : proposes
    insurers ||--o{ commission_rates : has

    users {
        uuid id PK
        text email
        text role
        bool is_active
    }
    prospects {
        uuid id PK
        uuid owner_id FK
        text full_name
        text phone
        text email
        enum line_of_interest
        enum status
    }
    follow_ups {
        uuid id PK
        uuid prospect_id FK
        uuid owner_id FK
        date due_at
        timestamptz done_at
    }
    quotes {
        uuid id PK
        text number
        uuid prospect_id FK
        enum status
        date validity_until
        uuid recommendation_offer_id FK
        bigint commission_amount
    }
    quote_offers {
        uuid id PK
        uuid quote_id FK
        uuid insurer_id FK
        bigint premium_gross
    }
    insurers {
        uuid id PK
        text name
    }
    commission_rates {
        uuid id PK
        uuid insurer_id FK
        enum line
        numeric rate
    }
    health_details {
        uuid prospect_id PK
        int number_of_beneficiaries
        int number_of_dependants
    }
    audit_log {
        bigserial id PK
        uuid actor_id FK
        text action
        text target_type
        uuid target_id
    }
```

See the [data dictionary](01-data-dictionary.md) for revision, access and delivery records added to the target design.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 1.3 | 2026-12-13 | Project team | Align portfolio design and evidence |

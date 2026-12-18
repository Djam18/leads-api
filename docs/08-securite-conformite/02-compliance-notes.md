# Regulatory Context and Go-Live Conditions

**ACC portfolio scenario · status as of December 13, 2026.** The demo uses synthetic identities, contact details, insurers, rates and documents. The data-processing decisions and validation by a prospective operating brokerage must be formalized before real use.

## OP-01 — Insurance Brokerage

Article 530 of the CIMA Code provides for authorization of brokers by the responsible minister. Benin's finance ministry published a list for 2023, documenting local application for that year. Before using the product, a firm must verify its current authorization, required disclosures on proposals and applicable commission rules. The system provides a brokerage quote and internal estimate. Policy administration, collections and accounting remain in the firm's dedicated tools. [CIMA Code, Article 530](https://cima-afrique.org/wp-content/code-cima/fr/Article530Autorisation-Liste.html) · [Finance Ministry List, 2023](https://finances.bj/communiques/liste-des-courtiers-et-societes-de-courtage-dassurance-a-jour-au-titre-de-lexercice-2023/)

## OP-02 — Personal Data Processing

Book V of the Digital Code governs personal data. The APDP cites Article 405 concerning prior formalities and notes that Law No. 2020-35 amended the 2018 law. Article 391 and related provisions address transfers to a third country. Confirm the applicable regime before choosing VPS hosting, backups, SMTP or any monitoring that receives data. Document the countries, providers, processors, data flows and formalities selected. [APDP — Context and Formalities](https://archive.apdp.bj/evenements/interview-avec-me-luciano-hounkpounou-president-apdp/) · [Digital Code Published by the APDP](https://apiprod.apdp.bj/storage/c46ab3f55e93d40c8545b70add0ea8c7/CODE-DU-NUMERIQUE-DU-BENIN_2018-version-APDP.pdf)

| Data or Operation | Proposed Product Policy |
|---|---|
| Prospects and quotes | Inventory fields and purposes, scope access by portfolio, identify the brokerage contact, and have retention by category approved before real use. |
| Health | Collect only aggregate counts needed to assess the request. Exclude medical data and supporting documents from this workflow. |
| Customer document | Keep only the identity details needed to identify the record. Exclude unnecessary contact details, health counts, internal notes, audit history and commission. The firm approves final PDF disclosures and fields. |
| Access, correction and deletion | Verify the requester's identity through an internal procedure. An administrator can produce a targeted export separately from the global CSV. Application archiving hides the record. The firm still needs to approve erasure conditions, document retention and handling after a restore. |
| Audit and backups | Technical targets are 12 months for audit records and 30 days for operational backups. Obtain approval for these periods and backup access. Test how to reapply an erasure request after a restore. |

Before opening the system to real records, have the firm record the decision, owner and supporting evidence for each item.

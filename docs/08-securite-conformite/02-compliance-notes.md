---
title: Compliance notes — Benin
version: 0.2
status: in review
date: 2026-12-15
author: Business Analyst
audience: Client, Project team
---

# Compliance notes — Benin

**Why this document?** To close OP-01 and OP-02, and to state clearly what we
know, what we still need to verify, and what the client must do.

> **Confidence level: LOW on legal specifics.** The points below are working
> hypotheses based on general principles. **None replaces advice from a Beninese
> lawyer or from APDP (Autorité de Protection des Données Personnelles).**
> The client must confirm before go-live.

## OP-01 — Brokerage regulatory framework

- **Hypothesis**: insurance brokerage in Benin is governed by the CIMA Code
  (regional framework). Broker registration and obligations are set at
  national level through the Ministry of Finance.
- **To verify**: registration procedure, reporting obligations, liability regime.
- **Action**: client to obtain written confirmation from their supervisory
  authority before go-live. Owner: Client (MD).
- **Impact on product**: none in MVP beyond the legal notices block in the PDF
  (BR-04-adjacent, US-21). No regulatory reporting feature is in scope.

## OP-02 — Personal data protection

- **Hypothesis**: Benin has an APDP and a data protection law (Law 2017-20).
  Any processing of personal data must be declared or authorised, and data
  subjects must be informed.
- **To verify**: declaration form, retention periods, cross-border transfer rules.
- **Action**: client to make the formal declaration before go-live; the tool
  must produce the data needed for the declaration (list of fields, purposes,
  retention). Owner: Client (MD) + us as technical contributor.
- **Impact on product**:
  - Data minimisation applied (BR-07: no medical data).
  - Data export (NFR-20) supports subject access requests.
  - Retention is left to the client's policy; the tool does not auto-delete
    in MVP. **To be reviewed before go-live.**

## Data subjects rights

The tool must allow the client to respond to a subject access or deletion
request within the legal deadline. In MVP:

- Export a prospect to CSV: yes (NFR-20).
- Delete a prospect (soft delete): yes (admin only).
- Permanent deletion: not implemented in MVP. **This is a known gap and must
  be added before go-live if APDP requires it.**

## What we explicitly do not claim

- We do not claim the tool is "compliant" with any law.
- We do not claim the compliance analysis is exhaustive.
- We do not replace the client's legal counsel.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Business Analyst | Initial draft |
| 0.2 | 2026-12-15 | Business Analyst | Added subject-rights gap |

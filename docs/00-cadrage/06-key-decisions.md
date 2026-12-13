---
title: Key decisions (lightweight ADR)
version: 1.1
status: in review
date: 2026-12-13
author: Project Manager
audience: Whole project team, Client
---

# Key decisions

**Why this document?** To log important decisions, their context
and their consequences, so they are not reopened three months later.
Format inspired by *Architecture Decision Records*.

## D-001 — Incremental approach rather than waterfall

- **Date**: 2026-12-09
- **Status**: accepted
- **Context**: the business is being discovered as the project progresses. A waterfall approach (document everything → code everything → test everything → deploy) risks delivering an unsuitable tool.
- **Decision**: deliver complete functional slices (mockup → code → tests → client demo) validated one by one.
- **Alternatives rejected**: waterfall, throwaway prototype.
- **Consequences**: documentation produced incrementally; progressive acceptance; client involvement required at every slice.

## D-002 — Quote = manual entry and comparison (Case B)

- **Date**: 2026-12-09
- **Status**: accepted
- **Context**: "quote" can mean premium calculation (Case A) or formatting received offers (Case B).
- **Decision**: the tool **enters and formats** offers obtained from insurers. It does **not calculate** the premium.
- **Alternatives rejected**: tariff calculation engine (complex, regulated, out of MVP scope).
- **Consequences**: no calculation business rules; dependence on manual entry; possible validation with agents from the first demo.

## D-003 — Frozen fictional client ACC

- **Date**: 2026-12-09
- **Status**: accepted
- **Context**: credible but fictional teaching scenario.
- **Decision**: the ACC profile described in `01-client-profile.md` is **frozen** and reused in every document up to go-live.
- **Consequences**: consistency across documents; any change requires a new version of `01-client-profile.md`.

## D-004 — MVP scope limited to 7 features

- **Date**: 2026-12-09
- **Status**: accepted
- **Context**: the client listed many needs beyond the MVP.
- **Decision**: the MVP covers the 7 features listed in §3 of the project charter. Everything else is **out of scope**.
- **Consequences**: additions require a written decision from the client.

## Décisions du scénario portfolio

| ID | Décision | Motif |
|---|---|---|
| D-005 | Seuil sur la prime brute annuelle maximale. Approbation par un responsable commercial distinct du demandeur, liée à la révision. Préparation du PDF puis confirmation de la transmission externe. | Empêcher qu’une offre chère soit communiquée hors contrôle et distinguer l’approbation de l’envoi réel. |
| D-006 | Numéro béninois canonique `+22901XXXXXXXX`. Conversion de huit à dix chiffres réservée aux imports historiques explicitement béninois. Courriel comparé après suppression des espaces externes et mise en minuscules. | Adapter la détection de doublons au plan ARCEP et éviter de transformer un numéro ambigu. |
| D-007 | Taux datés par assureur et branche, saisis par l’admin. À l’acceptation, utiliser la prime nette et le taux en vigueur à la date locale d’acceptation. Arrondir une fois au franc, au plus proche, demi-unité vers le haut. Figer l’assiette, le taux et le montant. Si le taux manque, indiquer « à renseigner » et laisser l’acceptation aboutir. | Expliquer une estimation passée malgré les changements de taux. Les taux de démo sont fictifs. |
| D-008 | Conserver le format `QTYYYY-NNNN` déjà défini par BR-01. L’admin seul exporte le CSV global et archive les prospects. Les assistants peuvent préparer un dossier sous affectation explicite, sans accès aux commissions. | Stabiliser la référence métier et réduire la diffusion de données. |
| D-009 | Conserver le monolithe Spring Boot, React, PostgreSQL 17 et le déploiement mono-hôte. Le PDF final et les données d’envoi sont conservés ensemble dans PostgreSQL. | Les opérations critiques se valident dans une transaction et suivent le même dispositif de restauration. |
| D-010 | Retenir une session serveur avec cookie opaque pour la cible même origine. Le prototype JWT reste la référence jusqu’au lot de transition. | Préserver la révocation immédiate avec un seul identifiant de session côté navigateur. [Décision et transition](../03-architecture/06-authentication-decision.md) |

Les références externes et leur portée figurent dans [le dossier de preuves](11-product-evidence.md). Les décisions sont applicables au scénario fictif.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-09 | Project Manager | Created |
| 1.0 | 2026-12-09 | Project Manager | Validated |
| 1.1 | 2026-12-13 | Project team | Align portfolio design and evidence |

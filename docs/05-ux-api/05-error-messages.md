---
title: User-facing error messages
version: 0.2
status: in review
date: 2026-12-15
author: Business Analyst
audience: Developers, Client
---

# User-facing error messages

**Why this document?** Because "HTTP 422" is not a message a persona can act on.
Every error the UI shows must be written here first.

## Format

Each message has:
- a stable code (returned by the API)
- a French message (shown by the UI)
- an action hint (what the user can do)

## Catalog (initial)

| Code | French message | Action hint |
|---|---|---|
| `AUTH_INVALID` | Identifiants incorrects. | Vérifiez votre email et votre mot de passe. |
| `AUTH_REQUIRED` | Connectez-vous pour continuer. | Reprendre la connexion. |
| `AUTH_CLIENT_REQUIRED` | Requête de connexion non autorisée. | Reprendre l’action depuis l’application. |
| `AUTH_INVALID_REQUEST` | Vérifiez votre e-mail et votre mot de passe. | Corrigez les champs puis réessayez. |
| `PROSPECT_DUPLICATE` | Un prospect similaire existe déjà. | Vérifiez la fiche existante ou confirmez la création. |
| `PROSPECT_NOT_FOUND` | Prospect introuvable. | Il a peut-être été supprimé ; rafraîchissez la liste. |
| `QUOTE_INCOMPLETE` | Le devis ne peut pas être exporté : informations manquantes. | Complétez les champs signalés en rouge. |
| `QUOTE_APPROVAL_REQUIRED` | Ce devis doit être approuvé avant envoi. | Soumettez-le à votre responsable commercial. |
| `QUOTE_INVALID_TRANSITION` | Changement de statut non autorisé. | Rechargez la fiche pour voir le statut actuel. |
| `PERMISSION_DENIED` | Action non autorisée pour votre rôle. | Contactez votre responsable si nécessaire. |
| `IMPORT_FILE_INVALID` | Le fichier ne peut pas être lu. | Vérifiez qu'il s'agit bien d'un fichier Excel (.xlsx). |

The login response uses `AUTH_INVALID` for an invalid password, an unknown account, a locked account or an inactive account. The response does not reveal whether an account exists (US-01).

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Business Analyst | Created |
| 0.2 | 2026-12-13 | Developer | Align authentication errors with the first OpenAPI contract |

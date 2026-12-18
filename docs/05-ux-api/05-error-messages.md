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
| `AUTH_INVALID` | Identifiants incorrects. | Check your email and password. |
| `AUTH_REQUIRED` | Connectez-vous pour continuer. | Sign in again. |
| `AUTH_CLIENT_REQUIRED` | Requête de connexion non autorisée. | Retry the action from within the application. |
| `AUTH_INVALID_REQUEST` | Vérifiez votre e-mail et votre mot de passe. | Correct the fields and try again. |
| `PROSPECT_DUPLICATE` | Un prospect similaire existe déjà. | Review the existing record or confirm creation. |
| `PROSPECT_NOT_FOUND` | Prospect introuvable. | The record may have been deleted. Refresh the list. |
| `QUOTE_INCOMPLETE` | Le devis ne peut pas être exporté : informations manquantes. | Complete the fields marked in red. |
| `QUOTE_APPROVAL_REQUIRED` | Ce devis doit être approuvé avant envoi. | Submit the quote to your sales manager. |
| `QUOTE_INVALID_TRANSITION` | Changement de statut non autorisé. | Reload the record to see the current status. |
| `PERMISSION_DENIED` | Action non autorisée pour votre rôle. | Contact your manager if necessary. |
| `IMPORT_FILE_INVALID` | Le fichier ne peut pas être lu. | Check that the file is an Excel workbook (.xlsx). |

The login response uses `AUTH_INVALID` for an invalid password, an unknown account, a locked account or an inactive account. The response does not reveal whether an account exists (US-01).

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Business Analyst | Created |
| 0.2 | 2026-12-13 | Developer | Align authentication errors with the first OpenAPI contract |

---
title: Increment 1 — Authentication and roles
version: 0.2
status: draft
date: 2026-12-15
author: Developer
audience: Project team, Client
---

# Increment 1 — Authentication and roles

**Why this document?** To log what was actually delivered, demoed, and accepted
for this increment, per the Definition of Done.

<!-- FILL AT STEP 6 (when the increment is developed) -->

## Scope

- User stories: US-01 to US-04
- First slice: sign-in, session restoration and revocation, current account and role, login audit (US-01, US-02 and part of US-04).
- Follow-up slice: admin account management, manually unlocking an account, invitations and password reset (US-01, US-03 and US-04). [W-02](../05-ux-api/wireframes/W-02-utilisateurs.html) and target acceptance cases are ready for design review. Align this implementation with the [session transition decision](../03-architecture/06-authentication-decision.md) before publishing the next contract.

## Demo script (target: 5 to 10 minutes)

1. Open the sign-in page and verify the generic error with incorrect credentials.
2. Sign in as the initial admin and check the displayed role.
3. Reload the page to restore the session, then sign out and verify the session is revoked.
4. Once W-02 is implemented, invite a user, open the invitation in Mailpit and demonstrate an allowed action and a denied action.

## Delivered

- 2026-12-13 — First login slice implemented and exercised locally on PostgreSQL 17. OpenAPI published. Client acceptance remains pending.

- 2026-12-14 — The sign-in slice on `feature/auth-connexion-session` uses the PostgreSQL-backed session, CSRF protection and the BCrypt-to-Argon2id migration. OpenAPI describes the cookie-based contract. Verified on PostgreSQL 17 with seven passing Maven tests and a separate V1-to-V2 migration check using existing account and session rows. The frontend build and design scan passed.

- 2026-12-14 — The sign-in test suite now covers bootstrap, the migration from a populated V1 schema, both session deadlines, account changes and the login form in Chromium. The local verification passed 24 Maven cases and 3 Chromium scenarios. The staging demo and acceptance remain pending.

- 2026-12-14 — W-02 adds the user register, invitations and activation, role changes, deactivation and reactivation, unlock and password reset. The API and Chromium scenarios cover SMTP delivery through Mailpit, single-use links and the last active administrator rule.

## Client feedback

- _(to fill after the demo)_

## Decisions and open points raised

- _(link to `06-key-decisions.md` or `07-open-points.md` if any)_

## DoD checklist

- [ ] All stories demonstrated on staging
- [ ] Client accepted in writing
- [ ] Test cases added to `07-tests/02-test-plan.md`
- [ ] CI green on final commit
- [ ] Coverage ≥ 70% on business logic
- [ ] Documentation updated
- [ ] `openapi.yaml` updated
- [ ] Tagged as `v0.1.0` and added to `changelog.md`

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-15 | Project Manager | Template created |
| 0.2 | 2026-12-13 | Developer | Scoped the first login slice and its OpenAPI contract |

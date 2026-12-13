---
title: Increment 1 — Authentication and roles
version: 0.1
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
- First slice: sign-in, session refresh and revocation, current account and role, login audit (US-01, US-02 and part of US-04).
- Follow-up slice: admin account management, manually unlocking an account, invitations and password reset (US-01, US-03 and US-04). [W-02](../05-ux-api/wireframes/W-02-utilisateurs.html) and target acceptance cases are ready for design review. Align this implementation with the [session transition decision](../03-architecture/06-authentication-decision.md) before publishing the next contract.

## Demo script (target: 5 to 10 minutes)

1. On the prototype branch, open the sign-in page and verify the generic error with incorrect credentials.
2. Sign in as the initial admin and check the account and role.
3. Reload to restore the session, then sign out and verify the session is revoked.
4. After W-02 is implemented, invite a user, open the invitation in Mailpit and demonstrate an allowed action and a denied action.

## Delivered

- 2026-12-13 — First JWT slice recorded on `feature/connexion` at commit `72a06b3`. The code is pending integration into `develop`. The wireframes and documentation are available for review. Staging and client acceptance remain pending.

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

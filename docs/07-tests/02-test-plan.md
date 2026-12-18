# Design Verification Plan

These scenarios apply to the relevant increments. Record the result and version in the test report after execution.

| Scenario | Expected Result |
|---|---|
| Server-side session and CSRF | Successful sign-in replaces the anonymous session. A missing or invalid CSRF token returns 403. Sign-out, absolute expiry and inactivity end a session. Password reset, deactivation and role change revoke affected sessions. |
| Account administration | Invite and activate an account, change its role, then deactivate it. The last active administrator stays protected, and non-admin users cannot perform these actions. |
| Duplicate Benin numbers | National and international formats produce the same key. Historical mode converts an old eight-digit Benin number. A match outside the portfolio reveals neither identifiers nor fields. |
| Concurrent contact writes | Two concurrent creates with the same key and no override create just one prospect. Import uses the same rule. |
| Quote numbering | Concurrent quote creation produces unique numbers. The first quote of a calendar year in Cotonou begins a new sequence. |
| Approval | Exactly 1,000,000 XOF requires no approval. An offer of 1,000,001 XOF triggers approval even if another offer is recommended. Also test self-approval, insufficient rights and a concurrent revision change. |
| Preparation, dispatch and expiry | Preparation alone does not count in the dashboard. Confirming the same preparation twice records one dispatch. Check the earliest offer deadline and an acceptance that races with expiry. |
| Customer document | Extract PDF text and check the public fields. Use distinctive commission values and verify their absence alongside the absence of internal notes. Repeated final PDF downloads return identical bytes. |
| Commission and cohort | The accepted offer fixes the commission basis and rate. Configuration changes preserve the past estimate. An acceptance in a later month counts toward the first-dispatch cohort under the owner recorded at dispatch. |
| Import | A workbook mixing valid and invalid rows produces a report by row. Concurrent replay of the same file in the same mode creates a single batch. Failure before transaction commit leaves no partial batch. |
| Performance and resilience | Seed 1,000 prospects and run 15 simultaneous users searching and reading during a 900-row import. Record p95 latency, throughput, errors and saturation. Measure initial load p90 under simulated 3G. Rehearse the PDF workflow and measure data-entry time separately. |
| Recovery | Restore the demo from an off-host copy to a new host. Measure the age of the most recent restored state and elapsed time until critical workflows succeed. |

Link these cases to the increment's user stories and business rules during implementation. See the [non-functional requirements](../01-specification/04-non-functional-requirements.md) and [acceptance plan](../09-recette/01-uat-plan.md).

## Sign-in

| Level | Automated Cases |
|---|---|
| Bootstrap | Empty database, email normalization, Argon2id hashing, missing or invalid settings, rerun without account changes and a database with an existing user. |
| Migration | Upgrade a populated V1 database to V2, retain the account and password hash, and revoke the old JWT session. |
| API and PostgreSQL | Input validation, generic errors, lockout after five failures, a 15-minute limit, audit, BCrypt migration on sign-in, CSRF, session restoration and revocation, and absolute and idle expiry. |
| Permissions and revocation | Revocation after role or password changes, deactivation and archiving. |
| Browser | Show and hide the password, reject sign-in while keeping the form usable, then verify valid sign-in, reload and sign-out. |

Run Spring tests with `mvn verify` in `api/`. The [local guide](../04-setup-technique/local.md) describes browser tests with a test account.

## W-02 · Account Administration

| Level | Automated Cases |
|---|---|
| API and PostgreSQL | Filtered and paginated lists, validation, duplicates, invitation, delivery with bounded retries, resend, activation, expiry and single use, reset, revocation, unlock, deactivation and reactivation. |
| Permissions and concurrency | Anonymous and non-admin access, missing CSRF, last-admin protection during concurrent mutations, and concurrent use of the same link. |
| Browser and SMTP | Real invitation in Mailpit, link replacement, activation, permissions of the activated account, role and status management, unlock and reset, empty search results, mobile navigation, direct access to and reload of page 2, filter preservation, and axe checks on the register and form. |

## Prospects · US‑05 to US‑09

| Level | Automated Cases |
|---|---|
| API and PostgreSQL | Creation, search and pagination across 1,000 records, editing, stale revision, history, dated notes, health headcounts, archiving and CSV contents. |
| Permissions and concurrency | Portfolio access, assistant assignment, admin-only export and archiving, CSRF, contact normalization, hiding out-of-portfolio matches, audited override and concurrent create. |
| Browser | Creation, editing, note persistence after reload, override, assignment, CSV download and archiving. Check direct reload of page 2, recovery from a stale pagination link and axe on the mobile register. |
| Seed and asynchronous export | Replaying seed data preserves updates and archives. Check export request deduplication, CSRF, persistence on reload, isolation by administrator, CSV expiry, reclaim after lease expiry and failure after three attempts. |

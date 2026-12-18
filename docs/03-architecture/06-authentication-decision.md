# ACC Portal Authentication

**Decision D-010 · December 13, 2026.** The `feature/auth-connexion-session` branch introduces a server-side session for the first sign-in workflow. The [OpenAPI contract](../05-ux-api/openapi.yaml) describes the available routes.

## Target Mechanism

| Option | Benefit | Cost for ACC |
|---|---|---|
| JWT access token and refresh cookie | Bearer format for multiple client types and short-lived access | Two credentials, concurrent refresh handling, signing keys and a session lookup for immediate revocation |
| Server-side session with opaque cookie | One session identifier, immediate revocation and permissions checked at the source | Session storage and CSRF protection for writes |
| OIDC provider | Federation and alignment with an organization's identity policies | Additional provider, integration and administration |

Use a **server-side session with an opaque cookie** for the same-origin React and Spring portal. Store sessions in PostgreSQL so revocation and account checks remain available after restart. Use Spring Security for sessions, rotation at sign-in and CSRF protection for SPA writes. Reassess OIDC if a brokerage requires integration with its identity provider or a second client warrants a different strategy.

## Expected Guarantees

- Over HTTPS, set `Secure`, `HttpOnly` and `SameSite=Lax` on the session cookie and omit the `Domain` attribute. The CSRF token is separate from the authentication cookie. GET requests leave business data unchanged. Send `Cache-Control: no-store` on authenticated responses that contain sensitive data.
- Expire sessions after eight idle hours or twelve hours total in the ACC scenario. Invalidate the session at sign-out and revoke affected sessions after password changes, role changes or account deactivation. Determine roles and record permissions server-side.
- Return generic sign-in and reset responses. Limit attempts and provide an internal signal for monitoring. Invitation and reset links are single-use and expire. Use Argon2id for new passwords with a measured cost. Rehash legacy BCrypt passwords on the next valid sign-in during migration. Evaluate MFA for privileged accounts before real use.
- Test expiry, revocation, portfolio isolation, missing and invalid CSRF tokens, and changes affecting the last active administrator.

## Transition

Flyway creates the Spring Session tables and revokes the old JWT sessions in `V2__server_sessions.sql`. Accounts and their hashes remain in the database. Users signed in to the former prototype must sign in again. React obtains a CSRF token from `GET /api/v1/auth/csrf` before signing in or out. Sign-in replaces the anonymous session with a new session and changes its CSRF token.

[OWASP · Sessions](https://cheatsheetseries.owasp.org/cheatsheets/Session_Management_Cheat_Sheet.html) · [OWASP · Password Storage](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html) · [OWASP · Authorization](https://cheatsheetseries.owasp.org/cheatsheets/Authorization_Cheat_Sheet.html) · [Spring Security · CSRF](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html)

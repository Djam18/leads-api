# Release and Staging Procedure

GitHub Actions publishes commit-tagged API and frontend images to GHCR after validation on develop. Resolve both candidates to immutable image digests. Record the previous pair, the backup reference and the expected schema compatibility before changing staging.

Use a separate Compose project, environment file and volumes for staging. Keep registry pull credentials, database and admin credentials, and link secrets in the environment credential store. Use synthetic data and the staging Mailpit inbox. Keep the Compose and Mailpit ports loopback-bound and terminate HTTPS at the staging ingress.

Use `docker compose --env-file .env.staging -p acc-staging -f compose.yaml -f compose.release.yaml` as the Compose command prefix. Set `ACC_API_IMAGE` and `ACC_FRONT_IMAGE` to the GHCR digests and `ACCOUNT_LINK_ORIGIN` to the HTTPS staging origin. The [release override](../../compose.release.yaml) selects prebuilt images, secure session cookies, request tracing and structured console output.

## Promote and verify

1. Run `config -q` and `pull`. Verify the resolved image pair, Compose project, Caddy configuration and backup manifest. Restrict writes during the migration window.
2. Run `up -d --wait --no-build`. Verify Flyway validation and migration in API startup logs before restoring traffic.
3. From the HTTPS origin, verify health, direct portal navigation and a protected API unauthenticated response. Sign in as a synthetic privileged user, then check an allowed and a denied prospect read with a differently scoped account. Run the workflow smoke tests for the release.
4. Check request IDs and route templates in logs and verify alert delivery to the assigned operator. Record digests, schema version, downtime, smoke results and backup reference.

## Roll back

If the migrated schema supports the previous images, pin the previous digest pair, start without building and repeat smoke checks. Rehearse this in staging with a copy of the data. For an incompatible migration, choose a forward recovery or follow the [restore procedure](03-backup-restore.md) after estimating which post-backup writes would be lost.

## Local rehearsal evidence

The local rehearsal validated the release override and Caddyfile, then ran the current API artifact and frontend build behind Caddy with disposable PostgreSQL and Mailpit. Flyway applied seven migrations to an empty database. Health, API proxy routing, the mobile register, keyboard pipeline navigation and quote draft creation and contract checks passed. The rehearsal used loopback HTTP with a local cookie override. Remote HTTPS ingress, a rollback between hosted digests and staging alert delivery require the actual staging environment.

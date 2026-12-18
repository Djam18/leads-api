# ACC API

- Keep packages organized by feature and reuse access controls and error conventions from the relevant workflow.
- Validate REST inputs, enforce business invariants, and check roles and data scope on the server. Preserve the public contract or update it with its callers when the requested change affects it.
- Use parameterized queries in the module’s SQL resources. Add a Flyway migration for schema changes. Preserve applied migrations.
- Keep writes that must succeed together in the same transaction. Verify concurrent updates and replay when they affect the changed workflow.
- Run the [Maven tests with PostgreSQL](../docs/04-setup-technique/local.md) from `api/`. Use a targeted test during development and `./mvnw verify` for full verification. Cover invariants, permissions, and concurrency as applicable.

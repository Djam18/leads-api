---
title: ACC Local Setup
version: 0.1
status: in review
date: 2026-12-13
author: Developer
audience: Developers
---

# Local Development

Open the [W-01 Sign-in](../05-ux-api/wireframes/W-01-connexion.html) and [W-02 Users](../05-ux-api/wireframes/W-02-utilisateurs.html) wireframes directly in a browser.

## Using an Existing PostgreSQL and Mailpit

Both applications require Java 21 and Node.js 22.23.3, the version selected by `.nvmrc` in CI. With nvm, run `nvm install` and then `nvm use` from the repository.

| Component | Local address |
|---|---|
| Vite frontend | http://127.0.0.1:5173 |
| Spring Boot API | http://127.0.0.1:8080 |
| PostgreSQL | `127.0.0.1:5432`, database `leads_dev`, role `leads` |
| Mailpit | SMTP `127.0.0.1:1025`, inbox http://localhost:8025 |

Create or update a Git-ignored environment file from the [example](../../.env.example). Set the PostgreSQL variables and supply an `ACC_ADMIN_PASSWORD` of at least 12 characters. An existing `.env` works if it uses the example keys. To keep an existing PostgreSQL environment file, put authentication settings in a separate local file such as `.env.acc` and load it after `.env`. Flyway initializes an empty schema. The application creates the first administrator when bootstrap settings are present and no user exists.

From the repository root, `./scripts/dev.sh` starts Spring Boot and Vite against local PostgreSQL and Mailpit. Use `./scripts/dev.sh api` or `./scripts/dev.sh front` to start one at a time. Stop them with `Ctrl+C`.

In the first terminal, load the local environment files from the repository root before starting Java.

```bash
set -a
. ./.env
# Load authentication settings if they use a separate file
[ ! -f ./.env.acc ] || . ./.env.acc
set +a
cd api
./mvnw spring-boot:run
```

In a second terminal, run the following from the repository root.

```bash
cd front
npm ci
npm run dev
```

Open the [local portal](http://127.0.0.1:5173) and sign in with the bootstrapped account. Vite proxies `/api` to Spring Boot. Without Compose, use the local account password. On a database bootstrapped with `.env.acc`, this is the `ACC_ADMIN_PASSWORD` from the first startup. Changing that environment variable later does not update the stored password. Use `AUTH_SECURE_COOKIE=false` for local HTTP and keep it set to `true` with HTTPS.

If the portal shows an unexpected response format, check the proxy with `curl -i http://127.0.0.1:5173/api/v1/auth/session`. Without a session, expect `401 application/json`. If the port returns the portal HTML, stop the active Vite process in its terminal and run `npm --prefix front run dev` from the repository root.

[Swagger UI](http://127.0.0.1:8080/swagger-ui.html) displays the [versioned contract](../05-ux-api/openapi.yaml). Update operations, schemas, and examples alongside the implementation.

Prospect register queries live in `api/src/main/resources/sql/prospects`. The Java repository loads them at startup and binds parameters with `JdbcClient`. Flyway migrations live in `db/migration`. Springdoc serves Swagger UI, and Maven copies the contract to `target/classes/static`. The React application is in `front`.

## Verifying a Change

From a clean clone, install Java 21, the Node version specified in `.nvmrc`, and dependencies with `npm --prefix front ci`. Maven Wrapper needs access to download dependencies on its first run. Run the scripts from the repository root.

**API with Testcontainers.** Start Docker and verify access with `docker info`. Run `./scripts/check-api.sh` with `ACC_TEST_DB_URL` unset. Testcontainers starts disposable PostgreSQL 17 and Flyway initializes the schema.

**API with a dedicated database.** Create an empty PostgreSQL 17 database with an owner role that can create temporary schemas for migration and concurrency tests. Export `ACC_TEST_DB_URL` (a JDBC URL), `ACC_TEST_DB_USERNAME`, and `ACC_TEST_DB_PASSWORD`, then run the same script. Use a database reserved for tests and separate from development or demo. Both modes run the same tests and require no Mailpit.

**Frontend.** Run `./scripts/check-front.sh static` for the contract, lint, TypeScript, and build. For E2E, install Chromium with `cd front && npx playwright install --with-deps --only-shell chromium`. Start an isolated test stack with Mailpit, `ACC_DEMO_ACCOUNTS=true`, and `ACC_DEMO_PROSPECTS=true`, as in [CI](../../.github/workflows/ci.yml). Export the test administrator credentials, `ACC_E2E_URL`, and `ACC_MAILPIT_URL`, then run `./scripts/check-front.sh e2e`. Append a scenario path or `--grep` after `e2e` to select cases. Scenarios write to the test stack database. Run `./scripts/check.sh` for full validation with the same prerequisites.

See the [validation guide](../07-tests/05-validation-automation.md) for evidence to keep and how to regenerate OpenAPI types.

## Starting a Clone with Docker Compose

Copy the [Compose example](../../.env.compose.example) to `.env.compose` and set the database and initial account passwords. Run the following from the clone root.

```bash
docker compose --env-file .env.compose up --build
```

The demo stack publishes the application at http://127.0.0.1:8080 and Mailpit at http://127.0.0.1:18025. PostgreSQL stays within the Compose network. Set `COMPOSE_HTTP_PORT` or `COMPOSE_MAILPIT_UI_PORT` if the default ports are in use.

## Testing W-02 with Mailpit

Generate a Base64 key with `openssl rand -base64 32` and set `ACCOUNT_LINK_SECRET` in `.env.acc` or `.env.compose`. Keep it across restarts. After changing the key, reissue links for emails still pending. Delivered links remain valid until expiry or replacement. `ACCOUNT_LINK_ORIGIN` is the portal origin available to recipients. It defaults to `http://127.0.0.1:5173` with Vite or the exposed HTTP port with Compose. Use `ACCOUNT_MAIL_FROM` to configure the sender.

Sign in as administrator, open **Administrer les comptes**, then **Inviter un utilisateur**. Open the Mailpit link in another window. The register shows the last delivery status and allows resending an expired link or failed email.

## Seeding the W-02 Demo Database

On a development database with an active administrator, start the API once with `ACC_DEMO_ACCOUNTS=true`. Flyway prepares the schema before seeding. The fixture adds 54 addresses from `demo-01@acc.test` to `demo-54@acc.test` across all four statuses. The register has three pages at 20 accounts per page. Restarting preserves existing accounts and their edits. Fixture locks expire after 15 minutes, as in normal use.

```bash
set -a
. ./.env
[ ! -f ./.env.acc ] || . ./.env.acc
set +a
cd api
ACC_DEMO_ACCOUNTS=true ./mvnw spring-boot:run
```

`ACC_DEMO_ACCOUNT_PASSWORD` sets the password for active accounts when they are created. Otherwise the fixture uses a random password. With Compose, set the same variables in `.env.compose` and recreate the API service. CI enables the fixture on its disposable database.

## Seeding the Prospect Register

On a development database, stop the API and restart it with demo fixtures. Run the following from the repository root.

```bash
set -a
. ./.env
[ ! -f ./.env.acc ] || . ./.env.acc
set +a
cd api
ACC_DEMO_ACCOUNTS=true ACC_DEMO_PROSPECTS=true ./mvnw spring-boot:run
```

Flyway applies migrations before the fixture adds 54 fictional prospects across several insurance lines and assigns them to active managers. The SQL files are in `api/src/main/resources/db/seed/prospects`. Seeding is disabled by default. A restart preserves existing, edited, and archived records. One active manager is sufficient when enabling only `ACC_DEMO_PROSPECTS=true`.

In the Vite portal, open [Prospects](http://127.0.0.1:5173/prospects) as administrator to see all three pages. Search for `Adèle`, open a record, and reload to verify session and route persistence.

With that account, select **Exporter en CSV**. Migration V5 creates the PostgreSQL queue. Spring processes one export at a time and the register shows the link when the CSV is ready. Only the requesting administrator can download it. The file remains available for one hour and is limited to 8 MiB.

## Testing Browser Workflows

Start Spring and Vite and use an active test account. Run these commands from the repository root. Tests use the account from `.env.acc` for sign-in and start the browser on demand.

```bash
set -a
. ./.env.acc
set +a
cd front
npm ci
npx playwright install chromium --only-shell
npm run test:e2e
```

Set `ACC_E2E_URL` if the portal uses a different address from port 5173. Set `ACC_MAILPIT_URL` if Mailpit listens somewhere other than `http://127.0.0.1:8025`, such as `http://127.0.0.1:18025` with Compose. Run browser tests against a dedicated test database with the seeded account as its only active administrator and both demo fixtures loaded.

## Changelog

| Version | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-13 | Developer | Document the first workflow and both startup modes. |

## Testing the Pipeline and Follow-ups

Restart the API with `ACC_DEMO_ACCOUNTS=true ACC_DEMO_PROSPECTS=true` as for the register. Flyway applies V6. The fixture adds four follow-ups to demo prospects with stable IDs. Open `/prospects/pipeline` as the assigned manager, change a status, open a record, schedule a follow-up, and complete it. As a sales manager or administrator, open `/prospects/relances` and check overdue items and the manager filter.

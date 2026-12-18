# CI/CD

The [GitHub Actions workflow](../../.github/workflows/ci.yml) runs on pull requests targeting `develop`, pushes to `develop` and manual triggers.

## Continuous integration

- **API.** Java 21 and `./mvnw -B verify`. Testcontainers provides PostgreSQL 17. Maven and JaCoCo reports are attached to the workflow run.
- **Frontend.** Node.js according to `.nvmrc`, `npm ci`, `npm run lint` and `npm run build`. Playwright executes Chromium scenarios on an isolated Compose stack, with the first account bootstrapped by the API and test emails captured by Mailpit. The stack and its test volumes are deleted at the end of the job.

For API changes, update the OpenAPI contract and the functional tests that cover the change. Follow the JaCoCo threshold of 70% on the delivered business logic. From the PDF increment, check which public fields are present and verify that commission values are absent.

## Continuous Delivery

After CI succeeds on a push to `develop`, the workflow publishes the images `ghcr.io/djam18/leads-api-backend:<commit>` and `ghcr.io/djam18/leads-api-frontend:<commit>`. The publication uses the GitHub token of the job. Choose the same revision, or the corresponding digests, for both services when promoting.

Demo deployment follows the [deployment procedure](../10-deploiement/01-deployment-procedure.md) and restore test. No hosting targets are configured in GitHub Actions.

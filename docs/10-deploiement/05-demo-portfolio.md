# Demonstrating ACC with a Zero-CFA-Franc Software Budget

## Reference Setup

Use the **local** stack in the [setup guide](../04-setup-technique/local.md) with PostgreSQL and Mailpit, through Compose or services on the workstation. This reuses the available computer and connection. It shows the real interface, API responses, database records and test emails. Use a dedicated instance with synthetic data and demo accounts.

| Need | Option | Limitation to Record |
|---|---|---|
| Full scheduled demonstration | Local stack, screen sharing and Mailpit inbox | Start before the session. Check the version and demo credentials. |
| Remotely viewable prototype | Penpot, static export or Cloudflare Pages presentation | The static preview performs no business writes. Identify simulated workflows. [Penpot pricing](https://penpot.app/pricing) · [Pages limits](https://developers.cloudflare.com/pages/platform/limits/) |
| Remote demo candidate | One Render Docker service for frontend and API on the same origin, with Neon Free PostgreSQL | Validate the setup in a trial. At the time of review, Render suspended the free service after 15 minutes without traffic and Neon applied quotas. Check startup, connections, memory, HTTPS and persistence. [Render Free](https://render.com/docs/free) · [Docker on Render](https://render.com/docs/docker) · [Neon plans](https://neon.com/pricing) |
| Automated tests and build evidence | Existing GitHub Actions workflow | Standard runners are free for public repositories. Private usage depends on plan terms. [GitHub Actions billing](https://docs.github.com/en/billing/concepts/product-billing/github-actions) |

The official pages were checked on December 13, 2026. For remote sharing, isolate the demo database, provide individual test accounts and restrict infrastructure administration interfaces. The [target topology](../03-architecture/04-deployment-topology.md) covers the firm's availability goals.

## Preparing and Recording a Demo

1. Identify the commit, start the stack and verify sign-in. Prepare only the synthetic data needed for the scenario. Rehearse it at least once.
2. To reset the starting state, use an isolated demo database and reload the scenario data for that version. Confirm the database name before resetting. Reproducible fixtures will be versioned with their increments.
3. Demonstrate the normal scenario and an expected denial. Let the reviewer try the workflow when available.
4. In the [increment log](../06-developpement/README.md), record the date, commit, demo mode, steps, result, feedback and decision. For an asynchronous demo, attach a screenshot or short video using synthetic data.

## First Available Demo

The [authentication increment](../06-developpement/increment-01-auth.md) describes sign-in, session restoration and sign-out. The next increment should let an administrator invite a user and verify permissions. The [W-02 wireframes](../05-ux-api/wireframes/W-02-utilisateurs.html) show the proposed workflow.

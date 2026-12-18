# Developing a Frontend Increment

## Getting Started and Working Loop

1. Choose a story, its user role and a demonstrable outcome. Open the [wireframe](../05-ux-api/01-wireframes.md), [UI guide](../05-ux-api/03-style-guide.md) and [OpenAPI operation](../05-ux-api/openapi.yaml). For a planned operation, agree on its target contract with the backend before coding.
2. Start services using the [local guide](local.md). From `front/`, run `npm ci` and `npm run dev` with the Node version in `.nvmrc`. CI runs lint and build, including the TypeScript check.
3. Organize components, hooks and types by feature. Keep HTTP logic in `front/src/api/`. Apply shared styles and visual roles from the guide. Enforce access control on the server. Account for success, loading, empty states and recoverable errors.
4. Check the workflow with a keyboard and at desktop and narrow widths. Run `npm run typecheck`, `npm run build` and `devibe-scan front` when the tool is installed. Record completed checks and blockers in the increment report.

## State Organization

Import across features with `@/`, such as `@/api/queryClient`. TypeScript and Vite resolve the alias to `front/src`. Neighboring files use `./`. ESLint blocks imports that traverse two or more parent directories.

React Router owns routes and shareable URL state. For W-02, `/admin/comptes` keeps the search, status and page on reload. Caddy serves the React entry point for this route.

TanStack Query holds the session and API results. The register keeps rows visible during paging, scopes its query key to the current administrator, and invalidates results after a mutation. Signing in, signing out and restoring a session clear the register cache. Keep local state in React, including form fields and the active dialog. Spring Security checks every protected request.

## Tools by Need

| Tool | Use |
|---|---|
| Penpot and versioned exports | Create story wireframes, prototypes and examples of agreed states, and link them from the screen inventory. |
| Vite, TypeScript, npm and DevTools | Run the local development loop and inspect requests, rendering and errors. Use npm and its lockfile as the repository reference. |
| ESLint, TypeScript ESLint and React Hooks | Check React, TypeScript, effects and dependencies with `npm run lint`. |
| Lucide React | Use consistent icons for actions with visible labels. |
| OpenAPI and Swagger UI | Verify payloads, status codes and expected responses. The published contract follows implemented operations. |
| Playwright | Add a browser scenario when the feature can be demonstrated end to end. Check observable behavior and retain a trace on failure. [Documentation](https://playwright.dev/docs/intro) |
| Axe in Playwright | Identify WCAG A and AA issues in the register and invitation dialog. Supplement with keyboard testing and visual review. |
| Vitest | Introduce when a rule or interaction benefits from isolated testing. [Documentation](https://vitest.dev/guide/) |
| Lighthouse and manual review | Measure loading and identify accessibility issues. Walk through the workflow by keyboard and verify focus order. [Documentation](https://developer.chrome.com/docs/lighthouse/overview/) |
| Storybook | Introduce when a catalog of reused states becomes useful. [Documentation](https://storybook.js.org/docs) |

The build includes TypeScript checks. Playwright covers sign-in, account administration, page persistence on reload and accessibility in Chromium. Vitest and Storybook remain candidates for future increments. A shared catalog becomes useful when fields, messages, buttons and tables recur across screens.

## Evidence of Progress

Complete each increment with its screen, API operations, migrations and required tests. Link the wireframe or screenshot, version and observed result in the [increment log](../06-developpement/README.md). See also the [demo guide](../10-deploiement/05-demo-portfolio.md).

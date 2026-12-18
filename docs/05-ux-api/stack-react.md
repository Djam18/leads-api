# ACC React Stack

The [package manifest](../../front/package.json) and [lockfile](../../front/package-lock.json) pin installed versions. The repository targets Node `>=22.22.0 <23`. The baseline uses Vite, React, React Router and TanStack Query. Add dependencies in the first increment that uses them.

## Packages

| Category | Package and Status | Role and Rationale | ACC Use |
|---|---|---|---|
| Rendering | `react`, `react-dom` · installed | UI library and DOM renderer already used by the portal | Role-specific screens and business components |
| Build | `vite`, `typescript` · installed | Preserve the static build and CI type checks | Local Spring proxy and portal build |
| Types | `@types/react`, `@types/react-dom` · installed | Development types compatible with repository React | Events, forms and composition points |
| Navigation | `react-router` · installed | Nested routes and URL search with the existing router | Records, quotes and filters on return |
| Server data | `@tanstack/react-query` · installed | Existing cache and invalidation mechanisms | Portfolios, approval queue and CSV export status |
| HTTP | Native `fetch` through [http.ts](../../front/src/api/http.ts) | Centralize cookies, CSRF and errors through existing code | Consistent sessions and mutations |
| UI | Semantic HTML and project CSS · no package | Adapt controls to the mockups and reuse ACC styles | Buttons, tables, fields, native dialogs and states |
| Icons | `lucide-react` · installed | Import icons individually from the existing set | Accessible download and edit controls |
| Forms | `react-hook-form` · proposed for quotes | Manage repeated fields, dirty state and local errors | Quote offers and save status. [Repeatable field API](https://react-hook-form.com/docs/usefieldarray) |
| Validation | `zod` · proposed for quotes | Typed schemas at complex form boundaries | Whole premiums, dates and completion conditions |
| Form integration | `@hookform/resolvers` · proposed with Zod | Use the maintained adapter for field-level schema errors | Normalize and validate a draft before saving. [React Hook Form integrations](https://react-hook-form.com/integrations) |
| Contracts | `openapi-typescript` · development option | Generate types from the published contract | Detect drift in prospect, follow-up and quote types. [CLI documentation](https://github.com/openapi-ts/openapi-typescript/blob/main/docs/cli.md) |
| Charts | `recharts` · reporting option | Render series and point navigation. Retain a table for exact values. | Monthly volumes, loaded on demand. [Chart accessibility](https://github.com/recharts/recharts/blob/main/storybook/stories/API/Accessibility.mdx) |
| Browser scenarios | `@playwright/test` · installed | Continue the repository's end-to-end suite | Portfolio permissions, revision conflicts, preparation and dispatch confirmation |
| Accessibility | `@axe-core/playwright` · installed | Run axe in the same suite | Fields, contrast, accessible names and error views |
| Lint | `eslint`, `@eslint/js`, `typescript-eslint`, `eslint-plugin-react-hooks` · installed | Keep the repository configuration and Hooks rules | Check new screens and hooks |
| Dates and text | Native `Intl` · no package | Use native formatting for French without an extra locale catalog | French XOF formatting, timestamps in `Africa/Porto-Novo`, and ISO business dates without UTC conversion |
| Animation | CSS · no package | Short transitions with `prefers-reduced-motion` | Focus, panel opening and confirmation |

Redux Toolkit and Zustand would duplicate existing state ownership. Query handles server data, the URL holds filters and forms hold input. Axios would duplicate the HTTP layer. MUI, shadcn/ui and a grid engine are outside the baseline. The server handles XLSX and PDF. The mockups have no demonstrated need for `xlsx`, `pdfjs-dist` or a drag-and-drop library. Consider Vitest when pure logic merits isolated tests.

## Getting Started

From the root, run `npm --prefix front ci`, then `npm --prefix front run dev` with the backend described in the [local guide](../04-setup-technique/local.md). The quotes increment proposes the dependencies below. Resolve the versions together and record them in the lockfile during integration.

```bash
npm --prefix front install --save-exact react-hook-form zod @hookform/resolvers
npm --prefix front run build
npm --prefix front run lint
npm --prefix front run test:e2e
```

## Screen Implementation

- Reuse `front/src/api` and `front/src/features`. Separate page, form, query and mutation hooks, types and CSS. Load quotes, dashboard and import when their routes open.
- Preserve published routes. Provide direct links to the record, quote, approval queue and report. Return focus to the trigger when transient panels close. Server permissions govern actions.
- Scope invalidation by user, record, revision and filter. Cancel superseded searches. On a 409, show the current server version and local input. Reuse the business identifier on explicit retry.
- Keep the session cookie and private data out of persistent browser storage. Clear private caches on sign-out. Keep deadlines, approval thresholds, commissions, transitions and public projections on the server.
- Review each mockup with a keyboard and at narrow widths, then test with repository fixtures. Keep rows and columns associated in the comparison and confine horizontal scrolling to the table. Test permission denials and version conflicts. Measure loading under the NFR-01 3G profile.

## Tests, Performance and Release Quality

The existing [CI](../../.github/workflows/ci.yml) installs from the lockfile, runs ESLint and the build, then runs Chromium Playwright against the Docker stack. Existing scenarios are in [front/e2e](../../front/e2e).

| Area | Proposed Addition | Trigger and ACC Use |
|---|---|---|
| Unit tests | `vitest` and `@vitest/coverage-v8` | Start in the quote increment. Test XOF input conversion, validation and error presentation from API responses. Measure business logic against NFR-24. Approval and commission rules stay covered by Spring tests. [Vitest coverage](https://vitest.dev/guide/coverage.html) |
| Component tests | `@testing-library/react`, `@testing-library/user-event` and `jsdom` | Start with the first complex form. Test adding an offer, error focus and retaining input after a conflict. Query by role and label, and test real focus and dialogs in Playwright. [Testing Library interactions](https://testing-library.com/docs/user-event/intro/) · [Vitest environments](https://vitest.dev/guide/features) |
| Network simulation | Playwright `page.route()`, optional `msw` | Simulate a 409 or latency for hard-to-reproduce browser states. Consider MSW when HTTP fixtures are shared across suites or a component catalog. Retain the critical suite against Spring and PostgreSQL. |
| Contract and E2E | Existing OpenAPI and Playwright | Verify permissions and projections at the API, then actions and messages in the browser. Add Firefox, WebKit and emulated Chrome Mobile for NFR-23 acceptance. Also run Safari and Chrome on a real Android device. |
| Accessibility and rendering | Axe, keyboard and focused Playwright screenshots | Review comparison, dialogs, import and error states. Capture stable screens with controlled fixtures. Supplement screenshots and axe with focus, announcement and scrolling checks. |
| Performance | `@lhci/cli` and Vite build analysis | Measure sign-in, register and comparison with a production build and fixtures. Track initial JavaScript bytes, request count and useful content rendering. Set CI thresholds after stable measurements. [Lighthouse CI configuration](https://github.com/GoogleChrome/lighthouse-ci/blob/main/docs/configuration.md) |
| Code architecture | Targeted typed ESLint and OpenAPI type generation | Evaluate `no-floating-promises` and `no-misused-promises` around mutations. Apply to new modules after measuring lint time. For versioned generated OpenAPI types, add a CI drift check. |
| Formatting | Optional `prettier` | Use a shared configuration if style inconsistencies accumulate in reviews. Isolate any bulk reformatting. |
| UI catalog | Storybook or shadcn/ui as needed | Use Storybook to document variants once a shared UI exists. Evaluate shadcn/ui dialog and menu primitives if several routes benefit, with ACC tokens and styling. |
| Operations | CI reports and focused frontend observability | Attach traces and screenshots on failure using synthetic fixtures. If production monitoring is needed, verify URL and event redaction and collect only normalized route, version, outcome and duration. |

### Adoption Order

1. **Quotes.** Add a small Vitest suite and reuse Playwright for revision conflicts, self-approval refusal and dispatch confirmation. After preparation, check that the PDF excludes commission and that repeated downloads return identical bytes. Reuse the lint and build scripts in CI.
2. **Before acceptance.** Add targeted cross-browser checks and establish a performance baseline with the production build. Measure NFR-01 loading on the 3G profile, NFR-02 search API p95 on 1,000 prospects and NFR-03 time through quote and PDF. Use Lighthouse to track regressions, with separate timed measurements for business targets.
3. **When needed.** Add simulation, catalog, formatting and monitoring tools when review or operations warrant them. Keep server-side permission and transition tests, especially around assignment and concurrent actions.

Establish the first budget against the actual build. Record the browser, network profile, fixtures and cache conditions. Check lazy loading of Quotes, Import and Reporting, pipeline column queries and cancellation of stale searches. Use the [monitoring guide](../10-deploiement/04-monitoring.md) for operational measurements.

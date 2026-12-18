# ACC Frontend

- Organize changes by feature. Reuse suitable components, hooks, and types. Separate page, state, and styling responsibilities when they evolve independently.
- Use the [shared HTTP client](src/api/http.ts), preserve session handling, and use the [query client](src/api/queryClient.ts) for server state. Align TypeScript types with the [OpenAPI contract](../docs/05-ux-api/openapi.yaml).
- Follow the user workflows, French UI copy, and the [style guide](../docs/05-ux-api/03-style-guide.md). Cover loading, empty, success, error, and forbidden states as applicable.
- Check labels, keyboard navigation, focus, and small-screen behavior. Enforce authorization on the server.
- From `front/`, use `npm run lint`, `npm run build` (includes TypeScript), and the relevant `npm run test:e2e` scenarios. For visual changes, also run `devibe-scan` on the changed area.

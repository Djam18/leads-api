# 01 — Frontend Architecture, Session Security & UX State Flows

[<- Security, JWT & ABAC](../03-api-design/02-security-jwt-abac-and-privacy.md) | [Index](../README.md) | Next: [Docker, CI & Observability ->](./02-docker-ci-and-observability.md)

---

## 1. Rendering Strategy & Security Boundary (Next.js 15 App Router)

The web application serves two distinct environments: **public mobile prospects over high-latency 3G/4G networks** and **authenticated brokerage advisors working at high speed on desktop**.

To eliminate both client-side token theft (`localStorage` XSS) and slow mobile fetch waterfalls, Next.js 15 acts as both a **Server-Rendered UI** and a thin **Backend-for-Frontend (BFF)** session proxy:

```mermaid
flowchart LR
    subgraph Browser["Browser (Prospect or Advisor)"]
        PublicWizard["Client Island: QuoteWizard"]
        AdvisorDesk["Client Island: LeadsQueueTable & Drawer"]
    end

    subgraph NextServer["Next.js 15 App Router Server"]
        RSC["Server Component (/)\nPre-renders active markets (revalidate: 300s)"]
        MW["Edge Middleware (middleware.ts)\nGuards /advisor/** routes"]
        BFF["Route Handlers (/api/session & /api/proxy/*)\nReads HttpOnly JWT cookie -> attaches Bearer header"]
    end

    SpringAPI["Spring Boot 3.4 API (/api/v1)"]

    RSC -->|"GET /api/v1/markets (ETag)"| SpringAPI
    RSC -->|"Hydrates initial markets"| PublicWizard
    PublicWizard -->|"POST /quotes/simulate & POST /leads"| SpringAPI
    AdvisorDesk -->|"Cookie-authenticated calls"| BFF
    MW --> BFF
    BFF -->|"Authorization: Bearer <jwt>"| SpringAPI
```

### Why `HttpOnly` Cookie BFF Beats `localStorage` JWTs

* **XSS Token Isolation:** Advisor JWTs issued by `POST /api/v1/auth/login` are stored exclusively inside an `HttpOnly; Secure; SameSite=Lax; Path=/` cookie by Next.js `/api/auth/login`. Client-side JavaScript never touches raw token strings.
* **Zero Unauthenticated Flash:** `src/middleware.ts` checks session presence on the server before rendering `/advisor/leads`, redirecting unauthenticated visitors immediately to `/advisor/login`.

---

## 2. Route Map & Module Decomposition

Monolithic page components are prohibited. Every file owns a single responsibility:

```text
frontend/src/
├── middleware.ts                         # Server-side route guard for /advisor/**
├── styles/tokens.css                     # Semantic CSS custom properties (light & dark themes)
├── app/
│   ├── layout.tsx                        # Root shell, typography, skip-to-content accessibility link
│   ├── page.tsx                          # RSC: fetches /markets and mounts QuoteWizard
│   ├── advisor/
│   │   ├── login/page.tsx                # Advisor sign-in view with 401/429 feedback
│   │   └── leads/page.tsx                # Advisor workspace synchronized with URL searchParams
│   └── api/
│       ├── auth/{login,logout}/route.ts  # Sets / clears HttpOnly session cookie
│       └── leads/[...path]/route.ts      # Forwards advisor requests with Bearer JWT & X-Correlation-Id
├── lib/
│   ├── types.ts                          # Strict TypeScript interfaces matching OpenAPI 3.1 (zero any)
│   ├── api-client.ts                     # Typed fetch wrapper + RFC 7807 ProblemDetailError parser
│   ├── currency.ts                       # ISO-4217 formatter respecting currencyMinorUnits (0 vs 2)
│   └── phone.ts                          # National-to-E.164 normalizer per market dialPrefix (+229, +225...)
└── components/
    ├── ui/                               # Reusable primitives (Button, FieldError, Skeleton, Banner)
    ├── quote/                            # MarketSelector, StepProfile, StepCoverage, QuoteResultCard, StepContact
    └── advisor/                          # MarketFilterBar, LeadsQueueTable, AssignLeadButton, LeadStatusBadge, LeadDetailDrawer
```

---

## 3. URL-Driven Queue State & Multi-Market Formatting

* **Bookmarkable Desk Filters:** Active advisor filters (`?country=BJ&status=NEW&mine=false`) live in the URL query string (`useSearchParams`) rather than ephemeral React state, so page refreshes and shared supervisor links preserve exact filter context.
* **Currency & Phone Accuracy:**
  * `formatMoney(18500, "XOF", 0)` renders `"18 500 XOF"` (never `"18,500.00 XOF"`).
  * `formatMoney(340.5, "GHS", 2)` renders `"340.50 GHS"`.
  * Selecting `Benin (BJ)` prefixes `+229` and validates 10-digit national inputs (`01 66 42 18 90` -> `+2290166421890`) via Zod before network submission.

---

## 4. Semantic Design Tokens & Nine Mandatory UI States

Styling uses functional tokens in `tokens.css` anchored on a dense-utilitarian brokerage palette (deep petrol `#0f4c5c` accent, neutral slate surfaces, `[data-theme="dark"]` parity, zero purple gradients, and Lucide SVG icons only).

| UI State | Behavioral & Accessibility Contract |
| :--- | :--- |
| **1. Default** | Clear visual hierarchy, WCAG AA contrast (`>= 4.5:1` text, `>= 3:1` borders/controls) |
| **2. Hover** | Subtle surface token shift (`150 ms`) on pointer devices |
| **3. Focus** | High-visibility `2px` `:focus-visible` outline on every interactive element; full keyboard tab order |
| **4. Active** | Tactile pressed feedback without layout shift |
| **5. Disabled** | Muted token styling with `disabled` attribute explaining prerequisite step when applicable |
| **6. Loading** | `aria-busy="true"` button lock preventing double clicks; fixed-height table row skeletons (`CLS = 0`) |
| **7. Empty** | Actionable guidance (*"No unassigned NEW leads in Benin (BJ)"*) with one-click filter reset or refresh |
| **8. Error** | `aria-live="polite"` banner + inline field mapping from RFC 7807 `errors[]` (`422`) or `Retry-After` timer (`429`) |
| **9. Success** | Prospect confirmation card with reference ID & callback channel; updated row badge & timeline entry for advisors |

---

## 5. Mobile Idempotent Retry & Floor `409 Conflict` Recovery Flows

```mermaid
stateDiagram-v2
    [*] --> ReadyToSubmit : Enter Step 3 -> generate UUID K1
    ReadyToSubmit --> Submitting : Click "Request advisor callback" (Idempotency-Key: K1)
    Submitting --> Confirmed : 201 Created
    Submitting --> NetworkOrServerError : Timeout / 5xx
    NetworkOrServerError --> Submitting : Click "Retry" (reuses exact same K1)
    NetworkOrServerError --> ReadyToSubmit : Prospect edits phone/tier (rotates to new UUID K2)
```

* **Advisor `409 Conflict` Recovery (`AssignLeadButton`):** When two advisors click **"Claim lead"** on `version = 0` simultaneously, the losing caller receives `409 Conflict` (`urn:problem-type:leads-api:concurrent-modification`). `AssignLeadButton` intercepts this specific problem type, renders a non-blocking inline notice (*"Claimed seconds ago by another advisor — list updated"*), and refreshes the current cursor page automatically.

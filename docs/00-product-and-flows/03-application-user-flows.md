# 03 — End-to-End Application User Flows

[<- User Stories Catalog](./02-user-stories-catalog.md) | [Index](../README.md) | Next: [Tech Stack & Versions ->](../00-tech-stack-and-versions.md)

---

## 1. Master Multi-Tenant SaaS User Flow

```mermaid
flowchart TD
    classDef hub fill:#0f172a,stroke:#0f172a,color:#ffffff,font-weight:bold
    classDef sub fill:#1e293b,stroke:#1e293b,color:#ffffff,font-weight:bold
    classDef dec fill:#e0f2fe,stroke:#0369a1,color:#0c4a6e,font-weight:bold
    classDef err fill:#fef2f2,stroke:#b91c1c,color:#7f1d1d

    Entry(["Platform Entry"]) --> EntryRoute{"Visitor Intent?"}:::dec

    %% 1. PUBLIC TENANT FUNNEL & TRACKING
    EntryRoute -->|"Prospect (/t/{tenantSlug})"| PublicPortal["Tenant Public Quote Portal"]:::hub
    PublicPortal --> TrackLink["Track Request (/track/{token})"]
    TrackLink --> PublicTimeline["Privacy-Safe Status View (Zero PII)"]

    PublicPortal --> SelectCountry["1. Select Market (BJ, CI, SN, CM, GH)"]
    SelectCountry --> SimulateStep["2. Simulate Age, Dependents & Coverage Tier"]
    SimulateStep --> ShowPrice["Instant Local Currency Quote (XOF / XAF / GHS)"]
    ShowPrice --> AskCallback{"Request Callback?"}:::dec
    AskCallback -->|"Edit Inputs"| SimulateStep
    AskCallback -->|"Yes"| ContactStep["3. Name, E.164 Phone & Channel (WhatsApp / Call)"]
    ContactStep --> PostLead["POST /public/tenants/{slug}/leads (Idempotency-Key)"]
    PostLead --> PostResult{"201 Created?"}:::dec
    PostResult -->|"Timeout / 5xx"| RetrySame["Tap Retry (Same Idempotency-Key)"]:::err
    RetrySame --> PostLead
    PostResult -->|"201 OK"| ConfirmCard["Confirmation + Tracking Link + Outbox Queued"]

    %% 2. AGENCY ONBOARDING OR STAFF LOGIN
    EntryRoute -->|"Brokerage Agency / Staff"| ExistingAgency{"Existing Workspace?"}:::dec
    ExistingAgency -->|"No (New Brokerage)"| RegisterTenant["Register Agency (/register)\nCreates Tenant + Default Tariffs + First Supervisor"]
    RegisterTenant --> DeskHub
    ExistingAgency -->|"Yes"| SessionGate{"Valid HttpOnly Session?"}:::dec
    SessionGate -->|"Access Expired, Refresh Valid"| RotateToken["Silent Refresh Rotation (POST /auth/refresh)"]
    RotateToken --> DeskHub
    SessionGate -->|"No"| LoginView["Staff Login (/advisor/login)"]
    LoginView --> AuthOk{"Valid & Within Quota?"}:::dec
    AuthOk -->|"401 / 429"| AuthError["Inline Error or Retry-After Timer"]:::err
    AuthError --> LoginView
    AuthOk -->|"200 OK"| DeskHub["Tenant Brokerage Workspace (/advisor/leads)"]:::hub
    SessionGate -->|"Valid"| DeskHub

    %% 3. ADVISOR WORKSPACE
    DeskHub --> QueueSection["Live SSE Queue & Caller Search"]:::sub
    QueueSection --> FilterSearch["Filter Market / Status / Callbacks + Search Phone or Name"]
    FilterSearch --> ClaimAction["Claim NEW Lead (@Version)"]
    ClaimAction --> ClaimCheck{"Won Optimistic Lock?"}:::dec
    ClaimCheck -->|"409 Conflict"| ConflictRecover["Inline Notice + Auto-Refresh Slice"]:::err
    ClaimCheck -->|"200 OK"| DetailDrawer["Lead Qualification Drawer"]:::sub

    DeskHub --> DetailDrawer
    DetailDrawer --> LogCallNote["Log Call Note & Schedule Next Callback"]
    DetailDrawer --> QualifyLead["Advance Status: CONTACTED -> QUALIFIED -> CONVERTED / LOST"]

    %% 4. SUPERVISOR CONSOLE
    DeskHub --> SupCheck{"Role == SUPERVISOR?"}:::dec
    SupCheck -->|"Yes"| SupHub["Supervisor Governance Console"]:::hub
    SupHub --> ReassignCard["Reassign Lead to Colleague (@Version)"]
    SupHub --> TeamPage["Team Management: Add / Deactivate Advisor"]
    SupHub --> TariffPage["Tariff Versioning: Publish v+1 & Evict Cache/ETag"]
    SupHub --> OutboxPage["Outbox Console: Inspect & Retry FAILED Messages"]
    SupHub --> CsvDownload["Export Filtered Tenant Leads (CSV)"]

    %% 5. ACCOUNT & LOGOUT
    DeskHub --> AccountMenu["Account Security"]:::sub
    AccountMenu --> UpdatePassword["Change Password (Revokes Old Refresh Tokens)"]
    AccountMenu --> LogoutEnd(["Log Out (Revoke Server Refresh Token & Clear Cookies)"]):::hub
    LogoutEnd --> LoginView
```

---

## 2. Prospect Mobile Retry & Idempotency Flow (`US-P2`, `US-P3`, `US-P4`)

```mermaid
flowchart LR
    Step2["Quote Simulated\n(e.g. BJ BALANCED = 32,400 XOF)"] --> EnterStep3["Open Contact Form\nGenerate UUID Key K1"]
    EnterStep3 --> Submit["POST /public/tenants/sante-malin/leads\nHeader: Idempotency-Key: K1"]
    Submit --> Outcome{"Network & HTTP Outcome"}

    Outcome -->|"Dropped 3G packet / 503"| RetryUI["Prospect taps 'Retry'"]
    RetryUI -->|"Reuses exact K1"| Submit
    RetryUI -->|"Edits phone or tier"| RotateKey["Rotate to new UUID K2"] --> Submit

    Outcome -->|"201 Created"| Done["Display Reference & /track/{trackingToken}\n1 Lead + 1 Outbox Confirmation Queued"]
```

---

## 3. Supervisor Governance & Cache/Session Side-Effects Flow (`US-S2`..`US-S5`)

```mermaid
flowchart TD
    SupActor(["Authenticated SUPERVISOR (JWT tid = T1)"]) --> Action{"Governance Action"}

    Action -->|"Deactivate Advisor A"| DeactTx["ACID Tx: SET advisor.active = FALSE\n+ REVOKE all refresh_tokens for Advisor A"]
    Action -->|"Publish Tariff v2 (BJ BALANCED)"| TariffTx["ACID Tx: Archive v1 (active = FALSE)\n+ Insert v2 (active = TRUE)\n+ Evict Tenant Cache & Rotate ETag"]
    Action -->|"Reassign Lead #42 to Advisor B"| ReassignTx["Verify Advisor B belongs to Tenant T1\n+ Check @Version + Record REASSIGNED Event"]
    Action -->|"Retry FAILED Outbox Message"| OutboxTx["Verify message.tenant_id == T1\n+ Reset status = PENDING, attempt_count = 0"]
```

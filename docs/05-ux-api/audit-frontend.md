# ACC Frontend Audit

Snapshot taken on December 15, 2026 on `feature/quote-drafts`. Compare the branch with the [handoff](../PROJECT-CONTEXT.md), [stories](../01-specification/01-user-stories.md), [personas](../01-specification/03-personas.md), [acceptance criteria](../01-specification/05-acceptance-criteria.md), [states](../02-modelisation/03-state-machines.md), [permissions](../02-modelisation/04-access-matrix.md), [decisions](../00-cadrage/06-key-decisions.md), [workflow](../03-architecture/05-workflow-design.md), [test plan](../07-tests/02-test-plan.md) and [OpenAPI](openapi.yaml).

## Findings Before Design

| Priority | Finding and Evidence | Design Implication |
|---|---|---|
| High | US-01 calls for a dashboard after sign-in. At the time, `front/src/App.tsx` showed the account panel at the root, including for management. Routing is now under [app/App.tsx](../../front/src/app/App.tsx). | Define the landing view for each role. |
| High | The previous W-03 to W-05 and W-09 to W-10 inventory omitted assistants and administrators. The access matrix allows work according to assignment and permissions. The register and drafts already existed in code. | Include permission variants and forbidden deep links. |
| High | The matrix allows administrators to submit a quote. The state machine and workflow reserve submission for account managers and sales managers. The matrix reserves approval for a sales manager other than the submitter. | Resolve administrator submission. See H2. |
| High | The [narrative contract](04-api-contract.md) specifies a global PATCH for follow-ups and global quote routes. Published OpenAPI nests these routes under prospects and has a follow-up completion action. Numbered drafts and validity edits existed. Later steps still needed a contract. | Connect screens to the published contract increment by increment. |
| Medium | [ProspectWorkspace.tsx](../../front/src/features/prospects/ProspectWorkspace.tsx) marked “Prospects” as current even on “Pipeline” and “Retards”. | Derive `aria-current` from the active route. |
| Medium | [QuoteDraftPanel.tsx](../../front/src/features/prospects/QuoteDraftPanel.tsx) grouped read, create and edit errors and shared mutation status across rows. | Give each affected action its own feedback and recovery path. |
| Medium | [PipelineBoard.tsx](../../front/src/features/prospects/PipelineBoard.tsx) issued one query per column and exposed the two initial manual transitions to the account manager. The handoff still listed the pipeline and follow-ups as the next increment despite both views being present in the branch. | Document later transitions and measure the cost on 3G. |
| Medium | The [error catalog](05-error-messages.md) was preliminary. The approval text referred to dispatch even though approval already gates preparation. The duplicate prompt assumed an accessible record. PDF validation relied on red color in the text. | Provide contextual variants and field-level errors. |
| Medium | The permission matrix included insurers, commission schedules and the global audit log, all absent from the old inventory. US-19 and US-20 were also missing. CSV, assignment, archiving and account links lacked individual screen entries. | Include views and subflows, with a business reference when no dedicated story exists. |
| Low | The contract conventions listed `per_page` as a response property, while the register documented `perPage`. The UX index mentioned Figma and Penpot mockup notes. | Distinguish parameters from properties. Use local HTML mockups for this delivery. |

`devibe-scan front` examined 34 files and reported zero findings. Its scope did not include behavior or accessibility.

## Open Questions and Mockup Assumptions

| Ref. | To Confirm | Assumption |
|---|---|---|
| H1 | Landing pages for account managers and assistants after sign-in (US-01). | Account managers open the pipeline, assistants open their register, and management and sales managers open volumes. |
| H2 | Administrator submission and exact follow-up permissions by role. | Account managers and sales managers submit quotes. Sales managers and administrators have read access to overdue items per the existing navigation. Follow-up actions follow API responses. |
| H3 | OP-04, the actual workbook, and synchronous or asynchronous handling after measurement. | Use the workflow's demo template and a waiting state compatible with both modes. |
| H4 | OP-06, the final logo and visual guidelines. | Text-based ACC identity and the existing style guide palette. |
| H5 | Global audit contract, editable insurer fields, rate versioning, dispatch channels and autosave conflicts. | Minimal filters and fields, a read-only audit log and no production activation of channels or mutation states before the relevant contract is published. |
| H6 | Exact role access to draft previews and allowed reporting windows. | Watermarked preview for account managers and sales managers. Month selection and breakdown follow future contracts. |

OP-01 and OP-02 apply to real use. OP-03 remains a workload assumption. OP-05 and OP-07 are fixed for the demo. OP-08 through OP-11 follow the published decisions.

# Roadmap

## Iteration 1 — Foundation (implemented)

The [product scope](product.md) and [REST specifications](specifications/README.md) describe the account and learning-material workflows present in source. The [decision log](adr/README.md) records the choices that shaped them. Presence in source does not establish release readiness.

## Iteration 2 — Learning Foundation (implemented)

[Learning Foundation](iteration-2.md) supports deck-scoped scheduling, study, retry-safe grading and private reports. Before deploying to a large existing database, measure migration lock duration, queue and aggregate query plans, and storage growth for session and retry history.

## Open Iteration 1 acceptance work

These checks remain separate from feature development. Remove an item when its completion evidence is available. Record verified revisions and outcomes in the [project status](../PROJECT_STATUS.md). Keep raw logs local.

| Work | Evidence needed to close it |
| --- | --- |
| Dependency review | Restore authenticated NVD feed access for OWASP Dependency-Check. An OSV check of public Maven runtime coordinates cleared the reported Tomcat advisory after the patch update. It does not cover the whole deployment. |

Local Compose verification covered a fresh database, migrations, role grants, authenticated grading and replay. Existing volumes require a separate [privilege review](security.md#secrets-and-database-roles).

## Candidates requiring a decision

These are possible improvements, without a delivery commitment.

- Evaluate a retention procedure for expired refresh families. Keep replay evidence while a session is active.
- Measure search latency with realistic note collections before selecting a different index or search strategy.
- Assess whether deployments need overlapping verification keys or stronger logout guarantees across access tokens. The [security model](security.md) defines current behavior.

## Iteration 3 — Adaptive Learning (implemented)

[Adaptive learning](specifications/planning.md) supports per-deck budgets, historical goals, optional timing and recommended sessions. [Simulation](simulations.md) validates synthetic cases only. Cross-deck coordination remains deferred.

## Planned delivery

### Iteration 4 — Frontend MVP

Build private account, subject, note, deck and card workflows. Support manual and planned study, algorithm comparison, history, observed statistics, goal lifecycle and budget controls. Keep conditional workload estimates visibly experimental. Follow the [browser integration guide](specifications/walkthrough.md#browser-integration).

### Iteration 5 — Document Ingestion & OCR

Import PDF and image sources, track processing state, let the owner correct extracted content and save an editable note. Resolve storage, retention and failure handling before implementation.

### Iteration 6 — RAG & AI Assistance

Limit retrieval to explicitly selected owned material. Review proposals before creating cards. The open design questions below remain deferred until this phase.

### Iteration 7 — Predictive Analytics

Depend on versioned settings and goals, actual review evidence, measured effort and validated models. Evaluate current and future retention, workload forecasts, preparation estimates, weak areas, recommendations, simulation and strategy comparisons. Resolve calibration, sparse data and policy bias through the [validation plan](specifications/planning.md#analytics-and-validation). No universal readiness formula is selected.

## Future interface

The future deck settings screen must list the algorithms available through the API. Compare how they work, their advantages, limitations and recommended uses in plain language. Show a worked example using the same rating sequence, explain the workload effect of changing target retention and distinguish a predicted probability from observed results. Before confirming a switch, show its effect on history, existing due dates and unfinished sessions. Use the actual catalogue and settings for the selected deck. Show observed outcomes separately from estimates, forecasts, plan limitations and recommended actions.

## Outside the current iteration

AI and retrieval-augmented generation (RAG) are planned. Neither has an implemented workflow. The following questions guide a future [feature specification](specifications/README.md#maintaining-a-specification) during Iteration 6.

| Possible capability | Decisions to make before implementation |
| --- | --- |
| AI-assisted authoring | Determine which content may leave the service, who approves generated text and how to validate it against the existing note or flashcard rules. Isolate a provider behind a port only once a use case needs it. |
| RAG | Define how retrieval checks ownership before disclosing text, how citations refer to source notes and how moves, edits and deletions affect derived data. Current [note search](specifications/notes.md) matches literal text. |

Preserve [feature boundaries](architecture.md#contracts-between-features). Defer provider interfaces, dependencies, storage and workers until a concrete requirement justifies them. A client editor, OCR and document ingestion also remain outside the current iteration.

# Roadmap

## Implemented in Iteration 1

The [product scope](product.md) and [REST specifications](specifications/README.md) describe the account and learning-material workflows present in source. The [decision log](adr/README.md) records the choices that shaped them. Presence in source does not establish release readiness.

## Open Iteration 1 acceptance work

These checks remain separate from feature development. Remove an item when its completion evidence is available. Record verified revisions and outcomes in the [project status](../PROJECT_STATUS.md). Keep raw logs local.

| Work | Evidence needed to close it |
| --- | --- |
| Generated API contract | Resolve the missing `components.schemas.ProblemDetail` observed by `OpenApiIT`. Verify every error reference resolves and security declarations agree with the controllers. |
| Complete regression run | The committed baseline passed, while the local Springdoc changes failed one integration check. Run the [full Maven lifecycle](testing-strategy.md) again on the intended integrated revision. Review both test reports, including the container and architecture suites. |
| Local stack | Start all three Compose services on an isolated fresh database. Verify health, migrations, runtime role privileges, key mounts and an authenticated workflow. Check Redis persistence across a restart. Preserve existing developer volumes. |
| Dependency review | Obtain a successful vulnerability-feed update and review the resolved dependencies. The previous Dependency-Check attempt had no usable NVD data. Record findings and disposition before claiming a clean scan. |

## Candidates requiring a decision

These are possible improvements, without a delivery commitment.

- Evaluate a retention procedure for expired refresh families. Keep replay evidence while a session is active.
- Measure search latency with realistic note collections before selecting a different index or search strategy.
- Assess whether deployments need overlapping verification keys or stronger logout guarantees across access tokens. The [security model](security.md) defines current behavior.

## Iteration 2 proposal

The [learning plan](iteration-2.md) awaits owner approval. It proposes a backend for subject-scoped study sessions, versioned SM-2 and FSRS scheduling, progress, history and statistics. See the [API proposal](specifications/learning.md) and [scheduling examples](specifications/scheduling.md). No learning endpoint or migration exists yet.

## Future interface

The future study-set settings screen must list the algorithms available through the API. Compare how they work, their advantages, limitations and recommended uses in plain language. Show a worked example using the same rating sequence, explain the workload effect of changing target retention and distinguish a predicted probability from observed results. Before confirming a switch, show its effect on history, existing due dates and unfinished sessions. Use the actual catalogue and settings for the selected subject. This is a future UI requirement, outside the backend iteration.

## Outside the current iteration

AI and retrieval-augmented generation (RAG) remain future possibilities. Neither has an implemented workflow. The following questions guide a future [feature specification](specifications/README.md#maintaining-a-specification) if the owner selects one.

| Possible capability | Decisions to make before implementation |
| --- | --- |
| AI-assisted authoring | Determine which content may leave the service, who approves generated text and how to validate it against the existing note or flashcard rules. Isolate a provider behind a port only once a use case needs it. |
| RAG | Define how retrieval checks ownership before disclosing text, how citations refer to source notes and how moves, edits and deletions affect derived data. Current [note search](specifications/notes.md) matches literal text. |

Preserve [feature boundaries](architecture.md#contracts-between-features). Defer provider interfaces, dependencies, storage and workers until a concrete requirement justifies them. A client editor, OCR and document ingestion also remain outside the current iteration.

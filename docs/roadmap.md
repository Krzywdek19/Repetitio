# Roadmap

## Implemented in Iteration 1

The [product scope](product.md) and [REST specifications](specifications/README.md) describe the account and learning-material workflows present in source. The [decision log](adr/README.md) records the choices that shaped them. Presence in source does not establish release readiness.

## Open acceptance work

These checks remain separate from feature development. Remove an item when its completion evidence is available. Record verified revisions and outcomes in the [project status](../PROJECT_STATUS.md). Keep raw logs local.

| Work | Evidence needed to close it |
| --- | --- |
| Generated API contract | Resolve the missing `components.schemas.ProblemDetail` observed by `OpenApiIT`. Verify every error reference resolves and security declarations agree with the controllers. |
| Complete regression run | Run the [full Maven lifecycle](testing-strategy.md) on the intended revision. Review both test reports, including the container and architecture suites. |
| Local stack | Start all three Compose services on an isolated fresh database. Verify health, migrations, runtime role privileges, key mounts and an authenticated workflow. Check Redis persistence across a restart. Preserve existing developer volumes. |
| Dependency review | Obtain a successful vulnerability-feed update and review the resolved dependencies. The previous Dependency-Check attempt had no usable NVD data. Record findings and disposition before claiming a clean scan. |

## Candidates requiring a decision

These are possible improvements, without a delivery commitment.

- Evaluate a retention procedure for expired refresh families. Keep replay evidence while a session is active.
- Measure search latency with realistic note collections before selecting a different index or search strategy.
- Assess whether deployments need overlapping verification keys or stronger logout guarantees across access tokens. The [security model](security.md) defines current behavior.

## Outside the current iteration

A client editor, spaced repetition scheduling, review history, AI-generated material, OCR and document ingestion have no implemented workflow here. No schedule or infrastructure for these features is assumed. Start with a proposed [feature specification](specifications/README.md#maintaining-a-specification) when one enters scope.

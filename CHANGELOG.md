# Changelog

Use `git log --oneline` for individual commits and [the backlog](BACKLOG.md) for historical verification evidence.

## Iteration 2 — Learning Foundation

- Final review hardened request parsing, registry consistency, database evidence and role grants. Limited queue sorting and strengthened ArchUnit boundaries. Updated embedded Tomcat to 11.0.29.

- Added default and custom decks, legacy-compatible membership migration and private study APIs.
- Implemented versioned SM-2 and FSRS-6 scheduling, transactional review replay, bounded practice, history and observed statistics. See [delivery details](docs/iteration-2.md).
- Restored the generated OpenAPI problem schema and scoped Swagger UI headers to development.

## Learning design revision — Documentation only

- Replaced the initial subject-based study proposal with [independent decks](docs/domain-model.md#learning-model), hybrid projections and retry-safe relearning. Revised ADRs 0006–0008 and added 0009–0011.
- Separated [scheduling](docs/specifications/scheduling.md) from [adaptive planning and predictive evidence](docs/specifications/planning.md). The [roadmap](docs/roadmap.md#planned-delivery) separates backend foundations, planning, analytics and the frontend.

## Iteration 1 — Core and Security

- Established the application baseline, local Git exclusions, infrastructure configuration and Liquibase schema.
- Added account access, distributed security controls, session rotation and protected learning materials.
- Added architectural, HTTP, concurrency and failure coverage. Aligned JWT validation clocks and tested key constraints.
- Organized technical documentation under [docs](README.md#documentation), including retrospective ADRs and feature specifications.
- Added [agent instructions](AGENTS.md) and project handoff documents to version control so a fresh checkout includes them.
- Documented [module contracts](docs/architecture.md#contracts-between-features), the limits of [ArchUnit enforcement](docs/testing-strategy.md#architecture-checks) and review criteria for sensitive operations.
- Consolidated the [local Git workflow](AGENTS.md#verification-and-local-git-workflow) and reserved publication for the project owner.

[Project status](PROJECT_STATUS.md) identifies pending local work. No release has been verified.

# Changelog

Use `git log --oneline` for individual commits and [the backlog](BACKLOG.md) for historical verification evidence.

## Iteration 2 — Proposal only

- Documented the [learning model and delivery plan](docs/iteration-2.md), [proposed API](docs/specifications/learning.md) and [SM-2 and FSRS examples](docs/specifications/scheduling.md). Implementation awaits owner approval.
- Recorded the [future algorithm comparison screen](docs/roadmap.md#future-interface) as a separate user interface requirement.

## Iteration 1 — Core and Security

- Established the application baseline, local Git exclusions, infrastructure configuration and Liquibase schema.
- Added account access, distributed security controls, session rotation and protected learning materials.
- Added architectural, HTTP, concurrency and failure coverage. Aligned JWT validation clocks and tested key constraints.
- Organized technical documentation under [docs](README.md#documentation), including retrospective ADRs and feature specifications.
- Added [agent instructions](AGENTS.md) and project handoff documents to version control so a fresh checkout includes them.
- Documented [module contracts](docs/architecture.md#contracts-between-features), the limits of [ArchUnit enforcement](docs/testing-strategy.md#architecture-checks) and review criteria for sensitive operations.
- Consolidated the [local Git workflow](AGENTS.md#verification-and-local-git-workflow) and reserved publication for the project owner.

[Project status](PROJECT_STATUS.md) identifies pending local work. No release has been verified.

# AGENTS.md — Repetitio

These instructions apply to the entire repository. Repetitio is a monorepo with a Java backend and React client for private learning materials. Use English for source code, identifiers, technical documentation and commit messages.

## Before editing

1. Read [project status](PROJECT_STATUS.md) and [the backlog](BACKLOG.md). Compare the recorded revision with `git log -5 --oneline`. Inspect `git status --short --branch`, `git diff` and `git diff --cached`. Identify changes that belong to someone else or to a different task.
2. Confirm the requested behavior against the relevant code, tests, configuration and approved decisions. Use `backend/pom.xml` and the Maven Wrapper for actual versions. Preserve existing behavior outside the task. Do not change dependencies or architectural decisions without approval.
3. For non-trivial work, outline a brief plan with independently verifiable steps. State assumptions. Ask the owner before making consequential decisions outside the approved scope.

## Where to read and update

Use the linked guide for the details of each rule. Update the document that owns the information and link to it from other places.

| Question | Maintained source |
| --- | --- |
| How do I run the backend or configure it? | [README](README.md) |
| What exists today and what is proposed? | [Product](docs/product.md) and [roadmap](docs/roadmap.md) |
| Where does a change belong and why? | [Architecture](docs/architecture.md) and [decision records](docs/adr/README.md) |
| What must stay consistent across writes? | [Domain model](docs/domain-model.md) |
| What may a client send, read or change? | [API specifications](docs/specifications/README.md) and [security model](docs/security.md) |
| How should I write and test it? | [Coding standards](docs/coding-standards.md) and [testing strategy](docs/testing-strategy.md) |

Run Maven inside `backend/`, npm inside `frontend/` and Compose and infrastructure scripts from the root. Follow [ADR 0014](docs/adr/0014-browser.md) for client changes. Verify affected applications independently and run real API tests for cross-project changes.

## Architecture and scope

- Preserve the **modular monolith**. Organize code by business domain (**package by feature**). Apply **hexagonal architecture (Ports & Adapters)** inside each feature. Follow the [dependency rules](docs/architecture.md#dependency-rules).
- Keep the domain independent of frameworks, transport, configuration and infrastructure. Application services coordinate use cases through contracts. Adapters implement infrastructure details. Access another feature only through its explicit inbound contract. Keep the module graph acyclic.
- Apply [DDD, SOLID, KISS and YAGNI](docs/architecture.md#applying-design-principles) pragmatically. Name the business rule first. Use the smallest design that protects it. Require a concrete need for each abstraction. Introducing microservices, messaging, CQRS, event sourcing or reactive programming requires an approved use case.
- Consult the relevant [ADRs](docs/adr/README.md) and [specifications](docs/specifications/README.md) before implementation. Distinguish approved direction, technical proposals, open research and running behavior. Record architectural decisions before changing boundaries. Keep future scope on the [roadmap](docs/roadmap.md).
- Follow the [learning boundaries](docs/architecture.md#learning-boundaries). Keep mathematics deterministic and independent of frameworks, storage, serialization and system time. Pin references and parameters, check assumptions and numerical edge cases, and validate examples before changing a model. Repeat the [reference comparison](docs/specifications/scheduling.md#reference-verification) for FSRS numerical changes.
- Follow [adaptive planning boundaries](docs/adr/0012-adaptive-learning.md). Repeat deterministic simulations when changing estimation or selection. Keep the manual session path available during pause.
- Preserve ordered review history. Separate baseline scheduling from planning and observed outcomes from predictions. Document limitations and evidence before presenting an estimate.

## Engineering safeguards

Apply the [critical change review](docs/architecture.md#review-of-critical-changes) with the rigor expected in commercial fintech and insurtech systems. For each affected invariant identify where it is enforced, how it fails and which test demonstrates the outcome.

- **Security.** Deny access by default. Derive identity from verified authentication. Check ownership of the resource, destination and every reference. Validate DTOs and request bounds. Preserve the [security controls](docs/security.md), including ES256, Argon2id, refresh rotation, CSRF and atomic Redis limits. Fail closed when required controls are unavailable. Never log credentials, tokens, private keys or sensitive request bodies.
- **Integrity and concurrency.** Define the transaction, database constraint and conflict behavior before changing a write. Consider concurrent requests across instances. Review shared SQL, migrations and deletion effects. Do not infer destructive cascade policies or rely on process-local locking for distributed correctness.
- **Reliability.** Bound work, connections, timeouts and retries. Account for replay and partial failures. Keep request state out of singletons and expensive external calls outside database transactions when possible.
- **Testability.** Keep domain decisions testable without Spring. Control time, mock ports where appropriate and test real adapter behavior. Run [ArchUnit](docs/testing-strategy.md#architecture-checks) for boundary changes. Extend its selections when adding a feature. Review dependencies outside its coverage explicitly.

## Verification and local Git workflow

The owner authorizes agents to create **local atomic commits** autonomously. **Never run `git push` or publish changes through another tool. Only the project owner publishes.**

Complete each coherent step in the following order.

1. Implement only the agreed change. Include corresponding tests with functional changes. Update affected specifications, configuration instructions and guides. Keep proposals separate from implemented behavior.
2. Verify compilation and run relevant tests with the Maven Wrapper. Run the full `clean verify` lifecycle when feasible. For documentation changes, check links and examples against source. Inspect failures, errors and skips. If a required check fails, investigate before committing and keep the last verified revision identifiable. Never weaken a test, security control or verification step to make a build pass.
3. Review the diff for scope, readability, data integrity, security and races. Stage only intended paths or hunks. Review the exact staged patch with `git diff --cached` and run `git diff --cached --check` for that scope. Preserve unrelated staged and unstaged work. If the index already contains unrelated files, isolate the commit and verify its contents afterwards.
4. Commit the verified step locally without waiting for further permission. Use English Conventional Commits such as `docs: clarify feature boundaries`. Keep each commit focused on one responsibility, including its tests. Never commit secrets, private machine paths, raw logs, generated artifacts or unrelated changes.
5. Update [BACKLOG.md](BACKLOG.md) and [PROJECT_STATUS.md](PROJECT_STATUS.md) after each step. Record the verified commit hash, checks and outcomes, next step and unresolved issues. Distinguish committed results from local changes. Keep detailed reproduction steps in project status and task state in the backlog. A handoff commit references the work it records.

Keep `README.md`, `docs/` and the root agent documents tracked. Never rewrite history, discard user changes or modify unrelated branches. Other destructive Git operations require explicit owner approval. Obtain approval before creating a branch. A staged change alone grants no permission to commit it.

Finish by summarizing the local commits, changes, tests actually run and remaining risks. Report failures, unrun checks and blockers honestly. Do not present unverified work as complete. Make the handoff usable without the conversation history.

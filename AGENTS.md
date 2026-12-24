# AGENTS.md — Repetitio

## Start here

Read [project status](PROJECT_STATUS.md) and [the backlog](BACKLOG.md) before resuming work. Compare the recorded revision with `git log -5 --oneline`. Inspect `git status --short --branch`, `git diff` and `git diff --cached` before editing. A staged change is not permission to include it in a commit.

| Task | Start with |
| --- | --- |
| Run the backend or configure its dependencies | [README](README.md) |
| Confirm scope and pending work | [Product](docs/product.md) and [roadmap](docs/roadmap.md) |
| Change a feature or its storage | [Architecture](docs/architecture.md), [domain model](docs/domain-model.md) and [decision records](docs/adr/README.md) |
| Change an HTTP contract or access rule | [Feature specifications](docs/specifications/README.md) and [security](docs/security.md) |
| Write and verify a change | [Coding standards](docs/coding-standards.md) and [testing strategy](docs/testing-strategy.md) |

Use the implementation, tests and configuration to verify current behavior. Keep the corresponding guide or specification up to date. Link to it from other documents. Record the reasoning for significant decisions in a new ADR and label proposed features separately from implemented behavior.

### Git and handoff

- Track `README.md`, `docs/` and the six root documents `AGENTS.md`, `BACKLOG.md`, `PROJECT_STATUS.md`, `ARCHITECTURE.md`, `API.md` and `CHANGELOG.md`. Keep secrets, private machine paths and raw logs out of the handoff.
- The project owner authorizes local atomic commits after each verified implementation step. Include the relevant tests and documentation. Verify compilation, run the relevant checks and review the staged diff and its whitespace before committing. Use focused English Conventional Commits. Preserve unrelated work, including anything already staged. Never commit generated output, credentials or signing keys.
- Push only when the owner explicitly requests it for the current changes. Do not rewrite history or create a branch without explicit authorization.
- After each completed step, update both `BACKLOG.md` and `PROJECT_STATUS.md` with the latest verified commit hash, checks and results, next step and unresolved issues. Distinguish committed work from changes specific to a local checkout. If a check fails, record the failure and keep the last verified revision identifiable.

## 1. Purpose and scope

These instructions apply to the entire repository. Repetitio is a learning and spaced repetition application. The current priority is a secure, maintainable backend for accounts, subjects, notes and flashcards.

- Prefer simple, readable, correct and maintainable solutions over clever or speculative ones.
- Implement only the requested scope. Do not introduce future features, dependencies or abstractions without a concrete reason.
- Treat the existing `pom.xml`, Maven Wrapper, configuration and approved project decisions as the source of truth for actual versions and conventions. Do not upgrade dependencies or change architectural decisions without approval.
- Inspect the relevant existing code and tests before making changes. Preserve existing behavior unless a change is explicitly requested.
- Use English for source code, identifiers, technical documentation and commit messages.

## 2. Clean code and Java conventions

### Naming

- Use descriptive, domain-specific names that communicate intent. Prefer `subjectId`, `noteContent`, `passwordHasher` and `refreshTokenExpiresAt` over `id`, `data`, `manager` and `tmp` when the broader names are ambiguous.
- Name classes and interfaces using nouns or noun phrases (`Flashcard`, `NoteRepository`, `PasswordHasher`). Name methods using verbs or verb phrases (`createSubject`, `findByIdAndOwnerId`, `verifyPassword`).
- Name booleans so they read naturally: `isExpired`, `hasAccess`, `canEdit`. Avoid double negatives and unclear boolean arguments.
- Use `PascalCase` for types, `camelCase` for methods and variables, `UPPER_SNAKE_CASE` for constants and lowercase package names.
- Avoid abbreviations except established ones such as `id`, `jwt`, `api` and `url`. Do not encode types in names.
- Use consistent terminology across the domain, API, database mappings and tests. Do not introduce multiple names for the same concept.
- Use `var` only when the inferred type is obvious and the declaration remains readable.

### Methods and classes

- Follow the Single Responsibility Principle. A method should perform one coherent operation; a class should have one clear responsibility.
- Keep methods small and at a consistent level of abstraction. Aim for roughly 5–20 meaningful lines when natural; review methods exceeding 30 lines. These are guidelines, not arbitrary limits.
- Prefer methods with 0–3 parameters when practical. Use a meaningful command or value object for a cohesive group of parameters, not merely to satisfy a numerical rule.
- Prefer guard clauses and early returns to deep nesting. Aim for no more than two levels of nesting in ordinary business logic.
- Extract meaningful operations rather than creating trivial wrappers or splitting readable code solely to reduce line count.
- Avoid hidden side effects. A query should not unexpectedly mutate state. Make state-changing operations explicit.
- Prefer composition over inheritance and immutability where appropriate. Use records for immutable DTOs or value objects where suitable, not blindly for mutable JPA entities.
- Keep fields `private` and dependencies `final` where possible. Prefer constructor injection; do not use field injection.
- Avoid shared mutable state in singleton Spring beans.
- Avoid magic numbers and strings. Use named constants for meaningful domain or configuration values; externalize environment-dependent settings.
- Apply SOLID, KISS, YAGNI and DRY pragmatically. Do not introduce abstractions solely because duplication might occur in the future.

### Readability, errors and comments

- Prefer explicit, readable control flow over deeply nested lambdas, complex ternaries or unnecessarily clever streams.
- Use streams when they clearly express transformations; use loops when simpler, especially for stateful operations.
- Use `Optional` primarily for return values representing possible absence. Avoid unchecked `Optional.get()`, returning null from Optional-returning methods, and using Optional as a default field or parameter type.
- Validate input at boundaries and enforce business invariants in the domain or application layer.
- Use meaningful exceptions and preserve their causes. Do not silently swallow exceptions or catch broad exceptions without a justified boundary or recovery strategy.
- Do not use exceptions for normal control flow when a clear alternative exists.
- Write comments to explain **why**, business rules, non-obvious constraints or concurrency/security decisions. Do not narrate obvious code or leave commented-out implementations.
- Use four-space indentation, consistent imports, no wildcard imports and no unused code. Follow the repository's formatter if one exists.

## 3. Architecture

Target: a modular monolith, organized by business feature, using pragmatic Ports & Adapters (hexagonal architecture). Prefer one Maven application until a real need for additional build modules or services emerges.

```text
pl.exceptionhandled.repetitio
├── auth
├── subject
├── note
├── flashcard
├── shared
└── configuration
```

A feature may contain:

```text
feature/
├── domain/
├── application/
│   ├── port/in/
│   ├── port/out/
│   └── service/
└── adapter/
    ├── in/web/
    └── out/persistence/
```

Create additional adapter packages such as `security` or `redis` only when needed. Do not generate empty packages or boilerplate interfaces just to match this example.

- The domain owns business models, invariants and domain behavior. Keep it independent of Spring MVC, JPA, Redis, HTTP and infrastructure implementations.
- Application services orchestrate use cases, authorization and transaction boundaries. They depend on outbound port contracts rather than concrete infrastructure adapters. Pragmatic Spring transaction and wiring annotations are acceptable in the application layer.
- Inbound adapters translate HTTP requests and authentication context into use-case inputs and translate results into response DTOs. Controllers remain thin.
- Outbound adapters implement ports for persistence, token signing, password hashing, rate limiting and external services. Keep JPA entities, repositories and infrastructure mappings in the persistence adapter.
- Dependencies point inward. The domain must not import application services or adapters; application logic must not depend on concrete adapters.
- Introduce ports at real architectural boundaries. Do not create an interface for every class or duplicate models without a meaningful boundary. Separate domain and persistence representations where required to preserve domain independence.
- Modules communicate through explicit application contracts. Do not access another module's internal repositories or entities directly; avoid cyclic dependencies.
- Keep `shared` small and limited to genuinely shared concepts. Do not turn it into a dumping ground for utilities or business logic.
- Use REST DTOs rather than exposing persistence entities. Avoid generic base controllers/services/repositories that obscure feature-specific behavior.
- Do not introduce microservices, CQRS, event sourcing, message brokers or reactive programming without an approved requirement.

## 4. Persistence and data integrity

- Use PostgreSQL, Spring Data JPA and Liquibase. Schema changes must be expressed as versioned Liquibase changesets; never rewrite changesets already applied in shared environments.
- Use Hibernate schema validation rather than automatic schema updates; disable Open Session in View.
- Use UUIDs for business identifiers and `Instant` for timestamps; store time consistently in UTC using appropriate PostgreSQL types.
- Enforce critical invariants with database constraints, including foreign keys, uniqueness and non-null constraints. Add indexes based on actual access patterns, including ownership and foreign-key queries.
- Use explicit transaction boundaries around operations requiring atomicity. Avoid slow external calls or expensive password hashing inside database transactions when possible.
- Prevent N+1 queries and avoid loading unbounded collections. Paginate list endpoints and enforce maximum page sizes.
- Use parameter binding for every user-controlled SQL/JPQL value. Never concatenate untrusted input into queries. Allowlist dynamic identifiers and sort fields when needed.
- Check ownership in repository queries and application operations. UUIDs are not an authorization mechanism.
- Validate all referenced resources, including flashcard source notes and destination subjects. Preserve data ownership and consistency across relationships.
- Use optimistic locking and a client-supplied version (or equivalent concurrency contract) for updates where lost writes are possible. Map conflicts to an appropriate API error.
- Resolve deletion behavior explicitly and prevent orphan records. Do not invent destructive cascade policies when requirements are unclear.

## 5. Security

- Deny access by default; explicitly allow only intended public endpoints. Enforce authentication and resource ownership on the backend, not just in the frontend.
- Use Spring Security and established cryptographic libraries. Do not implement custom cryptographic primitives.
- Access tokens must use JWT signed with ES256 (ECDSA P-256 with SHA-256). Verify the expected algorithm, signature, expiration, issuer and audience; validate other required claims, and reject invalid tokens.
- Keep signing keys outside the repository. Never log passwords, tokens, private keys or other secrets. Use separate development and production secrets.
- Use Argon2id with a unique random salt and configurable, benchmarked cost parameters. Do not use plain hashes such as SHA-256 for password storage. Apply request limits before expensive password verification and bound concurrent hashing work.
- Use generic authentication failure responses. Avoid revealing whether an account exists through login responses or obvious timing differences.
- Use Redis for distributed authentication rate limiting. Counter updates, limit checks and expiration must be atomic, using Lua or an equivalent proven mechanism. Do not rely on JVM-only counters for distributed security controls.
- Explicitly define behavior when Redis is unavailable; do not silently bypass required authentication controls.
- If refresh tokens are introduced, generate them with a cryptographically secure RNG, store only their digest, rotate them atomically, and define revocation/reuse behavior. Never log them.
- Define secure token storage, CSRF and CORS together. Use TLS outside local development; never combine credentialed CORS with unrestricted origins. Protect cookie-authenticated state-changing requests against CSRF.
- Validate DTOs and request sizes. Avoid mass assignment, unsafe HTML rendering and untrusted URLs in rich-text content. Enforce safe Tiptap document handling when implemented.
- Return safe error responses without stack traces, SQL details or confidential data. Use a consistent strategy for inaccessible resources.
- Check dependency vulnerabilities and security-sensitive configuration. Never disable verification, tests or security controls merely to make a build pass.

## 6. Concurrency and reliability

- Assume HTTP requests can execute concurrently and that multiple application instances may exist.
- Keep services stateless. Do not store request or user-specific state in singleton fields or static mutable collections.
- Use database constraints and transactions for uniqueness and atomicity; application-level check-then-act logic alone is insufficient.
- Use atomic database updates, locking or optimistic version checks according to the invariant being protected. Do not use `synchronized` as a replacement for distributed coordination.
- Do not introduce `@Async`, custom thread pools or background workers without a concrete use case. When needed, use bounded resources, timeouts and explicit error handling; do not assume security or transaction context propagates automatically.
- Configure bounded connection pools, request limits and timeouts appropriate to the deployment. Do not retry non-idempotent operations blindly.

## 7. REST API and configuration

- Use versioned endpoints under `/api/v1` and consistent resource-oriented URLs, HTTP methods and status codes.
- Validate request DTOs with Bean Validation. Keep domain invariants independent of HTTP validation.
- Centralize API error mapping using Spring's `ProblemDetail` and appropriate Spring Security handlers.
- Return `401` for missing/invalid authentication, `403` for forbidden actions where disclosure is acceptable, `404` for inaccessible private resources where appropriate, `409` for conflicts and `429` for exceeded rate limits.
- Never expose internal entities, password hashes, secrets or unnecessary personal information in responses.
- Use structured configuration with `@ConfigurationProperties` where appropriate. Validate required configuration at startup; avoid insecure fallback values for secrets.
- Use environment variables for environment-dependent configuration and mounted secrets or an approved secret store for sensitive material. Commit only placeholders in `.env.example`.
- Keep Docker images reproducible, use a non-root application user and multi-stage builds where appropriate. Configure Docker Compose healthchecks, volumes and private networking for PostgreSQL and Redis. Avoid exposing infrastructure ports publicly by default.
- Document new configuration properties and API changes when introducing them.

## 8. Testing

- Add or update tests as part of each functional change. Do not postpone all testing until the end of an iteration.
- Use JUnit, Mockito and the Spring testing tools appropriate to the project's selected versions. Use Testcontainers with real PostgreSQL and Redis for infrastructure integration tests; do not substitute H2 for PostgreSQL-specific behavior.
- Prefer fast, isolated unit tests for business rules and application services. Mock architectural boundaries rather than implementation details.
- Use Arrange–Act–Assert (or Given–When–Then) and descriptive names, e.g. `shouldRejectNoteUpdateWhenUserIsNotOwner`.
- Each test should verify one coherent behavior. Avoid shared mutable fixtures, arbitrary sleeps, execution-order dependencies and excessive mocking. Use a controllable clock for time-dependent logic.
- Require at least two meaningful integration scenarios per major feature: a successful flow and a relevant failure or authorization scenario. This is a minimum, not a cap.
- Add negative tests for validation, cross-account access, tampered/expired JWTs, refresh-token replay when implemented, SQL injection attempts and rate limiting. Test relevant race conditions with coordinated concurrent requests.
- Test Liquibase migrations against an empty PostgreSQL database and verify application startup with the expected schema.
- Use ArchUnit when configured to enforce module boundaries and dependency direction.
- Assert observable behavior, status codes and persisted state where relevant. Do not write tests merely to raise coverage statistics.
- Run relevant tests after changes and the full verification suite when feasible. Prefer the repository's Maven Wrapper (`./mvnw clean verify` or `mvnw.cmd clean verify` on Windows). Ensure integration tests are actually included in verification.
- Never claim tests passed unless they were executed successfully. Report any unrun tests and environmental blockers.

## 9. Agent workflow

Before implementation, identify the requested behavior, inspect the existing implementation and tests, and choose the smallest coherent change. For non-trivial work, outline a brief plan.

During implementation:

1. Follow existing approved conventions and the architectural boundaries above.
2. Implement the requested behavior, including validation, ownership checks and relevant failure paths.
3. Add or update tests and documentation affected by the change.
4. Review the diff for readability, duplication, unintended behavior changes, security and concurrency risks.
5. Run relevant checks and inspect their actual results.

Do not make unrelated refactors, overwrite existing user changes, remove failing tests, alter dependency versions or introduce infrastructure without a justified and approved scope. Do not commit, push, create branches or perform destructive Git operations unless explicitly requested. Do not invent business requirements or hide uncertainty: state assumptions and blockers; ask before making consequential decisions when necessary.

After implementation, provide a concise summary of changed behavior, important design decisions, tests actually executed and remaining risks or limitations. Distinguish implemented work from proposed or deferred work.

## 10. Definition of done

A change is complete when it meets the requested behavior, respects module boundaries, is readable and appropriately tested, preserves data integrity and security, introduces no known unintended regressions, and documents any new configuration or API contracts. Required verification must pass, or its blockers must be explicitly reported; an unverified change must not be presented as fully validated.

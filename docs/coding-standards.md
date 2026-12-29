# Coding standards

Apply these conventions to new work. Follow the [architecture map](architecture.md) for package placement and the [testing strategy](testing-strategy.md) for verification. The existing Maven build and wrapper determine versions.

## Java and naming

- Use English and four spaces. Follow the project formatter where available. Remove unused code and imports. Avoid wildcard imports. Use `PascalCase` for types, `camelCase` for methods and variables, `UPPER_SNAKE_CASE` for constants and lowercase package names.
- Use domain names consistently. A `subjectId` is a learning subject ID. A JWT subject identifies the user. Name that value `userId` after extracting it.
- Use nouns for types, verbs for actions and positive predicates such as `isActive` and `hasAccess`. Prefer established domain terms and abbreviations. Use `var` when the initializer makes the type clear.
- Give each class one responsibility. Keep fields private, prefer composition, make dependencies final and use constructor injection. Use records for immutable commands, values and DTOs when suitable. Copy mutable collections at the boundary. Keep mutable JPA state in persistence adapters.
- Keep request state out of singleton beans. Use the injected `Clock` for business time. Avoid logging records containing credentials or token values, even in tests.

## Methods and errors

- Keep a method at one level of abstraction. Aim for 5–20 meaningful lines when natural. Review methods over 30 lines, more than three parameters or more than two levels of nesting. Use these as review prompts. Extract a command only when the values belong together.
- Prefer guard clauses and clear loops for state changes. Use streams for simple transformations. Keep queries free of hidden writes. Use named constants for domain limits and configuration for deployment settings.
- Use `Optional` primarily for return values that can be absent. Avoid unchecked `get()`, nullable optionals and optional fields or parameters.
- Use meaningful errors and preserve causes internally. Avoid exceptions as ordinary control flow. Catch broad exceptions only at a justified handling boundary. Comment on non-obvious invariants, races and security constraints. Remove commented-out code.

## A change through the layers

For a new editable field on a note, work in this order.

1. Check the [note specification](specifications/notes.md) and [domain rules](domain-model.md). Decide whether the value is stored, derived or part of the structured document.
2. Enforce the business rule in the domain. Validate the incoming DTO separately. Clients supply an expected version on edits. The server controls the persisted version, owner and timestamps.
3. Extend the application command and service. Preserve the owned lookup and version check. Call another feature through its inbound contract.
4. Update the outbound port only when the boundary changes. Keep Spring Data repositories, JPA mappings and SQL inside persistence adapters. Add a new ordered Liquibase changeset for schema changes. Never edit applied changesets.
5. Map the result to an explicit response DTO. Use feature-specific request names to keep generated schemas distinct. Update the relevant specification and tests together.

## Persistence and concurrency

- Preserve the [domain model](domain-model.md) and its PostgreSQL constraints. Use UUID business identifiers and UTC `Instant` values. Add indexes for actual access patterns. Keep Hibernate schema validation enabled and Open Session in View disabled.
- Bind all user-controlled SQL and JPQL values. Use fixed or allowlisted sort keys and identifiers. Scope resource lookups to the owner, paginate lists, enforce maximum sizes and fetch related data in batches.
- Choose transaction boundaries, constraints, optimistic versions or locks according to the [operation](architecture.md#transactions-and-failure-boundaries). Define how a concurrent edit or deletion is reported. Keep slow work such as Argon2 hashing outside database transactions.
- Introduce asynchronous work only for an approved use case. Bound queues and execution time, handle failures explicitly and establish the required security and transaction context.

## HTTP and runtime configuration

- Follow the [v1 conventions and error mapping](specifications/README.md). Use resource-oriented paths, Bean Validation on explicit DTOs, Spring `ProblemDetail` and security handlers. Never bind requests directly to entities or expose internal fields, credentials, stack traces or SQL.
- Preserve the [security model](security.md) when changing authentication, authorization, rich text or logging. Use Spring Security and established cryptographic libraries. Review dependency vulnerabilities and security-sensitive configuration. Never implement cryptographic primitives.
- Validate typed settings with `@ConfigurationProperties` at startup. Externalize deployment values. Use mounted keys or an approved secret store and separate development credentials. Keep only placeholders for secrets in `.env.example`.
- Keep images reproducible with a non-root runtime. Preserve Compose health checks, volumes and private infrastructure networking. Document settings and setup changes in the [README](../README.md).

## Browser code

Use strict TypeScript and typed feature APIs. Keep remote snapshots in TanStack Query and drafts in React state. Apply SCSS BEM blocks with visible focus and responsive grid or flex layouts. Run ESLint and Prettier in frontend/. See [ADR 0014](adr/0014-browser.md).

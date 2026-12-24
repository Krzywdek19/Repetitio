# Coding standards

Apply these conventions to new work. Follow the [architecture map](architecture.md) for package placement and the [testing strategy](testing-strategy.md) for verification. The existing Maven build and wrapper determine versions.

## Java and naming

- Use English and four spaces. Keep imports explicit. Use `PascalCase` for types, `camelCase` for methods and variables, `UPPER_SNAKE_CASE` for constants and lowercase package names.
- Use domain names consistently. A `subjectId` is a learning subject ID. A JWT subject identifies the user. Name that value `userId` after extracting it.
- Use verbs for actions and predicates that read naturally. Prefer `findOwned` and `isActive` over generic names. Use `var` when the initializer makes the type clear.
- Keep methods focused. Prefer guard clauses and straightforward loops where state changes. Use records for immutable commands, values and DTOs. Copy mutable collections at the boundary. Keep dependencies final and inject through constructors.
- Keep request state out of singleton beans. Use the injected `Clock` for business time. Avoid logging records containing credentials or token values, even in tests.

## A change through the layers

For a new editable field on a note, work in this order.

1. Check the [note specification](specifications/notes.md) and [domain rules](domain-model.md). Decide whether the value is stored, derived or part of the structured document.
2. Enforce the business rule in the domain. Validate the incoming DTO separately. Do not let clients select the authenticated owner, timestamps or persisted version.
3. Extend the application command and service. Preserve the owned lookup and version check. Call another feature through its inbound contract.
4. Update the outbound port only when the boundary changes. Keep Spring Data repositories, JPA mappings and SQL inside persistence adapters. Add a new ordered Liquibase changeset for schema changes. Never edit applied changesets.
5. Map the result to an explicit response DTO. Use feature-specific request names to keep generated schemas distinct. Update the relevant specification and tests together.

## Review criteria

| Check | What to look for |
| --- | --- |
| Ownership | A UUID alone never authorizes a request. Validate the parent, destination and every linked resource. |
| Persistence | Bind values, use fixed or explicitly allowed sort keys, paginate lists and avoid one query per item. Define deletion behavior. |
| Transactions | Protect multi-row changes in one transaction. Enforce uniqueness in the database. Keep expensive hashing outside database transactions. |
| Failures | Preserve causes internally. Use safe domain errors and the shared HTTP mapping. See the [status table](specifications/README.md#errors). |
| Scope | Add a port for a real boundary. Keep feature-specific rules out of `shared`. Avoid new dependencies and abstractions without a current requirement. |

For changes to permissions, credentials or sensitive logging, review the [security model](security.md). Record a lasting architectural change in the [decision log](adr/README.md).

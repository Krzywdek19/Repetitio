# Architecture

[ADR 0013](adr/0013-monorepo.md) separates backend/ and frontend/ builds. Compose and provisioning stay at the root. The [browser client](adr/0014-browser.md) consumes REST without sharing Java internals or accessing storage directly.

The Repetitio backend is a **modular monolith**. One [Maven application](../backend/pom.xml) produces a Spring Boot JAR. [RepetitioApplication](../backend/src/main/java/pl/exceptionhandled/repetitio/RepetitioApplication.java) starts MVC and scans configuration properties under `pl.exceptionhandled.repetitio`. Code is grouped by business capability (**package by feature**). Each feature uses hexagonal architecture (**Ports & Adapters**) within its package. [ADR 0001](adr/0001-feature-boundaries.md) explains the deployment and coupling trade-offs.

## Browser runtime

[App](../frontend/src/app/App.tsx) composes protected routes, the query provider and feature pages. The dashboard reads one selected deck at a time. Route-level imports load the editor on demand. [HTTP](../frontend/src/shared/api/http.ts) bounds requests and fences retries by login identity. Feature hooks invalidate remote snapshots after writes. Drafts retain the version that was edited. [Session handling](specifications/authentication.md#browser-session) is shared by all protected features.

The learning feature consumes server offers and retains the original submission in memory for retries. Planning provides its revision to the same opening control. Only the last session identifier per account and deck is persisted for resumption. A reload asks the server for the current offer. No client-side scheduler or prediction model is involved.

## Runtime path

```mermaid
flowchart LR
    Client[HTTP client] --> Filters[Body limit and Spring Security]
    Filters --> Web[Feature controller]
    Web --> Service[Application service]
    Service --> Domain[Domain model]
    Service --> Port[Outbound port]
    Adapter[Outbound adapter] -. implements .-> Port
    Adapter --> PG[(PostgreSQL)]
    Adapter --> Redis[(Redis)]
    Adapter --> Keys[Mounted EC keys]
    Filters --> Revocation[RevocationFilter]
    Revocation --> SecurityStore[SecurityStore]
    SecurityStore -. backed by .-> Redis
```

The diagram distinguishes calls from interface implementations. A particular request uses only the relevant adapters. PostgreSQL holds accounts, learning materials and refresh history. Redis holds temporary security state. [Security](security.md) describes the checks that run before a request reaches a controller.

## Package map

This map covers implemented packages. See [learning boundaries](#learning-boundaries) for the study flow.

| Package under [the application root](../backend/src/main/java/pl/exceptionhandled/repetitio) | Entry points and outbound boundaries |
| --- | --- |
| `auth` | `AccountController` and `SessionController` call `AccountService` and `SessionService`. Ports include `AccountStore`, `RefreshSessionStore`, `PasswordHasher`, `AccessTokens`, `RefreshSecrets` and `SecurityStore`. |
| `subject` | `SubjectService` manages owned collections through `SubjectStore` and exposes [SubjectAccess](../backend/src/main/java/pl/exceptionhandled/repetitio/subject/application/port/in/SubjectAccess.java). |
| `note` | `NoteService` manages structured content and search through `NoteStore` and exposes [NoteAccess](../backend/src/main/java/pl/exceptionhandled/repetitio/note/application/port/in/NoteAccess.java). |
| `planning` | GoalService appends preference revisions. PlanService calls DeckAccess, LearningEvidence and SelectedStudy. See [ADR 0012](adr/0012-adaptive-learning.md). |
| `learning` | Settings, scheduling, session queues, transactional grading, history and observed statistics. |
| `flashcard` | `DeckService` owns decks and implements `DeckAccess`. `FlashcardService` manages questions, answers and note links through `FlashcardStore`. |
| `shared` | Domain errors and value checks, page request/result records, request size filter and HTTP error mapping. |
| `configuration` | Security chain, typed settings, OpenAPI configuration and UTC clock. |

## Dependency rules

Follow dependencies in source as well as calls at runtime. A service calls a port at runtime. The application owns the interface, and the adapter depends on that interface to implement it.

| Location within a feature | Responsibility and allowed dependencies |
| --- | --- |
| `domain` | Own invariants and state transitions. Current domain imports are Java types and `shared.domain`. Keep framework annotations, transport types, configuration, SQL and application services outside the domain. |
| `application/service` | Coordinate a use case, check access, choose the transaction boundary and invoke domain behavior. Depend on application contracts. Spring wiring and transactions are permitted here. |
| `application/port/in` | Expose a capability another feature actually needs. Keep its signature free of internal domain types, repositories, persistence entities and transport DTOs. |
| `application/port/out` | Express what this feature requires from storage, signing, hashing or another external system. Keep implementation details in the adapter. |
| `adapter/in/web` | Translate HTTP input and verified identity into use-case arguments. A controller can call its own application service directly. Map results to response DTOs. |
| `adapter/out` | Implement outbound ports. Keep JPA entities, repositories and SQL under `persistence`. Auth also has `redis` and `security` adapters. |

Keep `shared` limited to concepts that already have multiple consumers. Preserve layering inside it. In particular, a domain type may use `shared.domain.Checks` but cannot use the shared HTTP error mapper. `configuration` wires infrastructure. Auth services also read typed settings such as `RateLimitProperties`. This dependency stops at the application layer. The security filter calls `SecurityStore` directly for revocation checks.

## Contracts between features

The following are the current Java dependencies between business features. The provider owns the inbound contract. Public visibility alone does not make a class a supported integration point.

| Caller | Provider and operation | Purpose |
| --- | --- | --- |
| `NoteService` | `subject` · `SubjectAccess.requireOwned(subjectId, userId)` | Check the parent for creation and listing, and the destination for an update. |
| `DeckService`, `FlashcardService` | `subject` · `SubjectAccess.requireOwned(subjectId, userId)` | Check the parent for creation and listing. |
| `FlashcardService` | `note` · `NoteAccess.requireSources(userId, subjectId, noteIds)` | Validate the complete source set on creation and update. |
| Planning application services | `flashcard` · `DeckAccess` and `learning` · `LearningEvidence`, `SelectedStudy` | Authorize changes, read measured evidence and execute the selected session under the deck lock. |
| Learning application services | `flashcard` · `DeckAccess` | Authorize reads, lock owned decks, verify live content and versions. |

[DeckService](../backend/src/main/java/pl/exceptionhandled/repetitio/flashcard/application/service/DeckService.java), [SubjectService](../backend/src/main/java/pl/exceptionhandled/repetitio/subject/application/service/SubjectService.java) and [NoteService](../backend/src/main/java/pl/exceptionhandled/repetitio/note/application/service/NoteService.java) implement the authoring contracts. EvidenceService and StudyService implement the learning contracts. Resource controllers obtain the user ID from the authenticated JWT. They do not call `auth` internals.

Keep the graph acyclic. A feature must never reach into another feature's service implementation, domain, outbound ports, repository or adapters. If a change appears to require a reverse call, first reconsider which use case owns the decision. Avoid routing a cycle through `shared`. See the [ArchUnit checks and their limits](testing-strategy.md#architecture-checks).

## Applying design principles

- **DDD** starts with the [domain vocabulary](domain-model.md) and the rule being protected. For example, `Subject.rename` compares the expected version, the service obtains the owned subject and persistence detects a competing write. Introduce an aggregate boundary when an invariant needs one. A table alone does not justify a new aggregate.
- **SOLID** keeps the reasons for change separate. A different password encoder belongs behind `PasswordHasher`. A caller that needs an ownership decision receives `SubjectAccess` without receiving subject CRUD operations.
- **KISS and YAGNI** favor the smallest design that meets the current use case. Add a port when a real boundary appears. Avoid empty package trees, one interface per class, generic CRUD bases and speculative infrastructure. [Future integrations](roadmap.md#outside-the-current-iteration) have no runtime components today.

## Trace a flashcard write

1. [FlashcardController](../backend/src/main/java/pl/exceptionhandled/repetitio/flashcard/adapter/in/web/FlashcardController.java) validates a dedicated request record and passes the authenticated user UUID separately.
2. [FlashcardService](../backend/src/main/java/pl/exceptionhandled/repetitio/flashcard/application/service/FlashcardService.java) resolves the owned subject for creation or the owned card for updates. The domain validates the card, including the expected version on updates.
3. `NoteAccess.requireSources` compares the requested set size with a single owner-and-subject-scoped count. An empty set needs no lookup.
4. [JpaFlashcardStore](../backend/src/main/java/pl/exceptionhandled/repetitio/flashcard/adapter/out/persistence/JpaFlashcardStore.java) writes the card with Spring Data JPA and manages links through `NamedParameterJdbcTemplate` in the same transaction. The database enforces [source consistency](adr/0002-source-integrity.md).
5. The controller returns a response record. A list fetches source links for the page in one query, avoiding a query per card.

## Transactions and failure boundaries

| Operation | Boundary and mechanism |
| --- | --- |
| Subject, note and flashcard queries | Application services default to read-only transactions. Lookups include ownership directly or via a join to `subjects`. |
| Subject rename and note update | Write transaction, domain version comparison and JPA `@Version`. A move detaches links before the note update. Failure rolls back both changes. |
| Flashcard update | A conditional SQL update on ID and version increments the version even for a source-only edit. Zero rows means conflict. Source replacement follows in the transaction. |
| Register and sign in | Auth persistence adapters own short transactions. Redis checks and Argon2 work occur outside the account database transaction. Uniqueness is resolved in PostgreSQL. |
| Rotate and revoke | A database lock serializes refresh-family writes. Logout also changes Redis independently. See [ADR 0003](adr/0003-session-lifecycle.md). |

[Liquibase](../backend/src/main/resources/db/changelog/db.changelog-master.yaml) owns the schema. Hibernate validates mappings at startup. Open Session in View is off. The adapters use fixed sort expressions and bound query parameters.

**Shared SQL requires explicit review.** [NoteRepository](../backend/src/main/java/pl/exceptionhandled/repetitio/note/adapter/out/persistence/NoteRepository.java) joins `subjects` for ownership and deletes rows from `flashcard_sources` when a note moves. `JpaFlashcardStore` replaces source rows on card writes. This is a shared database dependency even though `note` has no Java dependency on `flashcard`. Review both writers, the [foreign keys and cascades](domain-model.md#changes-and-their-consequences) and the relevant PostgreSQL tests before changing the relationship.

## Review of critical changes

Use the engineering discipline expected in commercial fintech and insurtech systems in proportion to the risk of each change. These review criteria make no claim of regulatory certification. For a sensitive operation, connect each decision to an observable outcome and a reproducible check.

| Review question | Evidence expected |
| --- | --- |
| Who may act and what information can leave the system? | Identify the trusted principal, owner-scoped query and allowed response fields. Test a second account and inspect error and log output for sensitive data. |
| What must stay true under concurrent requests? | Name the invariant, transaction and database constraint, version check or lock. Exercise conflicting operations together and assert the stored result. |
| What if a dependency fails or a request is repeated? | Specify timeouts, resource bounds, partial effects and safe recovery. Avoid blind retries of writes. Use the [logout failure case](security.md#logout-and-failure-boundaries) as an example. |
| How can the behavior be verified and maintained? | Isolate domain decisions, control time, exercise real infrastructure at adapter boundaries and link the contract, migration and tests. Document any residual risk and a safe recovery path for data changes. |

## Deployment

[Compose](../compose.yaml) puts PostgreSQL and Redis on an internal network with named volumes. The backend joins that network and an edge network. Only its HTTP port is published on host loopback. Health checks gate backend startup. The [Dockerfile](../backend/Dockerfile) builds with a JDK and uses a non-root JRE runtime. Packaging skips tests, so image assembly alone provides no test evidence.

[Setup](../README.md) covers running the stack. [Testing strategy](testing-strategy.md) explains what Testcontainers exercises. [Roadmap](roadmap.md) tracks outstanding verification.

## Learning boundaries

The flashcard feature owns decks and cards. Learning depends on its [inbound contract](../backend/src/main/java/pl/exceptionhandled/repetitio/flashcard/application/port/in/DeckAccess.java). The authoring feature has no Java dependency on Learning. SQL still crosses this boundary. JdbcStudyStore selects card IDs and versions for the queue through an owner-scoped join. JdbcReportStore counts live cards and validates history filters after ownership checks. Only the authoring contract returns current question and answer text.

| Operation | Consistency boundary |
| --- | --- |
| Preview | A single snapshot selects due cards first and fills remaining slots from the creation index using an anti-join against progress. The final sort handles at most the requested limit. The database may still scan previously introduced cards. No reservation or progress write. |
| Open, complete, grade or change settings | A Spring transaction locks the owned deck row first. This serializes first writes even before progress exists. Different decks share no write lock. |
| Resume and report | Repeatable-read transactions keep counts, settings, versions and content in one snapshot. Recheck on write. |
| Grade | Resolve durable replay before expiry or version rejection. Lock the matching live card and existing progress. Capture time once at microsecond precision. Persist the receipt, projections, consumed flag and any delayed successor atomically. |

The deck lock guards session and item writes, so they require no separate lock round trips. The database enforces [membership and evidence constraints](domain-model.md#transition-from-subject-owned-cards). Queue position is stable. A stale head requires opening another run. A settings version mismatch supersedes unfinished runs without updating their rows.

[Scheduling](specifications/scheduling.md) is pure. A versioned registry selects the baseline while both typed strategies consume the same observations. The [planner](specifications/planning.md) can advance selected dates. The accepted receipt reports the next baseline. Planning has no write access to memory. JdbcEvidenceStore reads bounded learning and card projections after the ownership check. A database trigger links each new receipt to the last durable preference revision. Reporting reads committed evidence without a separate counter cache. See [attempt consistency](adr/0008-review-consistency.md).

# Architecture

One [Maven application](../pom.xml) produces a Spring Boot JAR. [RepetitioApplication](../src/main/java/pl/exceptionhandled/repetitio/RepetitioApplication.java) starts MVC and scans configuration properties under `pl.exceptionhandled.repetitio`. The business modules are Java packages in the same process. See [ADR 0001](adr/0001-feature-boundaries.md) for the reasons behind this arrangement.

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

| Package under [the application root](../src/main/java/pl/exceptionhandled/repetitio) | Entry points and outbound boundaries |
| --- | --- |
| `auth` | `AccountController` and `SessionController` call `AccountService` and `SessionService`. Ports include `AccountStore`, `RefreshSessionStore`, `PasswordHasher`, `AccessTokens`, `RefreshSecrets` and `SecurityStore`. |
| `subject` | `SubjectService` uses `SubjectStore` and exposes [SubjectAccess](../src/main/java/pl/exceptionhandled/repetitio/subject/application/port/in/SubjectAccess.java) for ownership checks. |
| `note` | `NoteService` uses `NoteStore` and `SubjectAccess`. [NoteAccess](../src/main/java/pl/exceptionhandled/repetitio/note/application/port/in/NoteAccess.java) validates a set of candidate source IDs. |
| `flashcard` | `FlashcardService` uses `FlashcardStore`, `SubjectAccess` and `NoteAccess`. |
| `shared` | Domain errors and value checks, page request/result records, request size filter and HTTP error mapping. |
| `configuration` | Security chain, typed settings and UTC clock. The [Springdoc work under verification](roadmap.md) adds OpenAPI configuration here. |

Each feature has a `domain`, `application/service`, `application/port/out`, `adapter/in/web` and `adapter/out/persistence` where needed. Auth also has security and Redis adapters. Controllers call their own application services directly. Cross-feature calls use `application/port/in`. Resource controllers read the verified JWT subject without importing account repositories.

## Trace a flashcard write

1. [FlashcardController](../src/main/java/pl/exceptionhandled/repetitio/flashcard/adapter/in/web/FlashcardController.java) validates a dedicated request record and passes the authenticated user UUID separately.
2. [FlashcardService](../src/main/java/pl/exceptionhandled/repetitio/flashcard/application/service/FlashcardService.java) resolves the owned subject for creation or the owned card for updates. The domain validates the card, including the expected version on updates.
3. `NoteAccess.requireSources` compares the requested set size with a single owner-and-subject-scoped count. An empty set needs no lookup.
4. [JpaFlashcardStore](../src/main/java/pl/exceptionhandled/repetitio/flashcard/adapter/out/persistence/JpaFlashcardStore.java) writes the card with Spring Data JPA and manages links through `NamedParameterJdbcTemplate` in the same transaction. The database enforces [source consistency](adr/0002-source-integrity.md).
5. The controller returns a response record. A list fetches source links for the page in one query, avoiding a query per card.

## Transactions and failure boundaries

| Operation | Boundary and mechanism |
| --- | --- |
| Subject, note and flashcard queries | Application services default to read-only transactions. Lookups include ownership directly or via a join to `subjects`. |
| Subject rename and note update | Write transaction, domain version comparison and JPA `@Version`. A move detaches links before the note update. Failure rolls back both changes. |
| Flashcard update | A conditional SQL update on ID and version increments the version even for a source-only edit. Zero rows means conflict. Source replacement follows in the transaction. |
| Register and sign in | Auth persistence adapters own short transactions. Redis checks and Argon2 work occur outside the account database transaction. Uniqueness is resolved in PostgreSQL. |
| Rotate and revoke | A database lock serializes refresh-family writes. Logout also changes Redis independently. See [ADR 0003](adr/0003-session-lifecycle.md). |

[Liquibase](../src/main/resources/db/changelog/db.changelog-master.yaml) owns the schema. Hibernate validates mappings at startup. Open Session in View is off. The adapters use fixed sort expressions and bound query parameters. Java package boundaries coexist with shared SQL tables, particularly `flashcard_sources`. [ArchitectureTest](../src/test/java/pl/exceptionhandled/repetitio/ArchitectureTest.java) checks Java dependencies and cannot inspect SQL access.

## Deployment

[Compose](../compose.yaml) puts PostgreSQL and Redis on an internal network with named volumes. The backend joins that network and an edge network. Only its HTTP port is published on host loopback. Health checks gate backend startup. The [Dockerfile](../Dockerfile) builds with a JDK and uses a non-root JRE runtime. Packaging skips tests, so image assembly alone provides no test evidence.

[Setup](../README.md) covers running the stack. [Testing strategy](testing-strategy.md) explains what Testcontainers exercises. [Roadmap](roadmap.md) tracks outstanding verification.

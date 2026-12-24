# Testing strategy

Run commands from the repository root. The [Maven build](../pom.xml) uses Spring Boot's managed JUnit Jupiter stack, Surefire for `*Test` and `*Tests`, and Failsafe for `*IT`. On Unix substitute `sh ./mvnw` for `.\mvnw.cmd`. Use JDK 21. Docker must be running for all Spring context tests that import the container configuration.

## Choose a check

| Purpose | Windows PowerShell command | Requires Docker |
| --- | --- | --- |
| Compile application and tests | `.\mvnw.cmd -B test-compile` | No |
| Domain, crypto, error mapping and ArchUnit | `.\mvnw.cmd -B '-Dtest=ArchitectureTest,CredentialsTest,NoteContentTest,BoundaryValidationTest,ApiErrorsTest,JwtKeyConfigurationTest' test` | No |
| Surefire including context startup | `.\mvnw.cmd -B test` | Yes |
| Focused note and relationship checks | `.\mvnw.cmd -B '-Dtest=NoteContentTest' '-Dit.test=NoteIT,FlashcardIT' verify` | Yes |
| Generated API contract in a checkout with Springdoc | `.\mvnw.cmd -B '-Dtest=ArchitectureTest' '-Dit.test=OpenApiIT' verify` | Yes |
| Complete lifecycle | `.\mvnw.cmd -B clean verify` | Yes |

`test` alone includes [RepetitioApplicationTests](../src/test/java/pl/exceptionhandled/repetitio/RepetitioApplicationTests.java), which starts real containers. It does not execute Failsafe. A filtered run is evidence for its selected scenarios only. Check both `target/surefire-reports` and `target/failsafe-reports` for counts, failures, errors and skips. The next clean build removes these generated reports.

## Where to add coverage

All class names below refer to [the test tree](../src/test/java/pl/exceptionhandled/repetitio).

| Change | Relevant tests and observations |
| --- | --- |
| Validation or failures | `CredentialsTest`, `NoteContentTest`, `BoundaryValidationTest` and `ApiErrorsTest` check invalid inputs, redaction, limits and retry headers. |
| Signing or authentication | `JwtKeyConfigurationTest` uses generated key pairs and a controlled clock. `AccountIT` and `SecurityIT` exercise hashing, duplicate accounts, bearer validation, CSRF and request size. |
| Refresh and Redis | `RefreshSessionIT` checks rotation, replay, coordinated reuse and logout at service level. `RedisSecurityIT` races real counters. `RedisOutageIT` stops a dedicated container and expects HTTP 503. |
| Persistence or authorization | `SchemaIT` checks migrations and constraints. `SubjectIT`, `NoteIT` and `FlashcardIT` cover ownership, edits and deletion effects. `NoteIT` treats an SQL-like query as literal text. |
| HTTP integration and concurrency | `HttpWorkflowIT` exercises several modules through MockMvc. `ConcurrencyIT` coordinates competing registrations and renames. `OpenApiIT` checks selected generated paths, security declarations and the problem schema. |
| Dependencies between packages | [ArchitectureTest](../src/test/java/pl/exceptionhandled/repetitio/ArchitectureTest.java) checks domain independence, adapter separation, cross-feature imports and cycles. Add new business features to its explicit package selections. |

## Fixtures and limits of the evidence

[TestcontainersConfiguration](../src/test/java/pl/exceptionhandled/repetitio/TestcontainersConfiguration.java) registers PostgreSQL and Redis service connections. [TestKeyFiles](../src/test/java/pl/exceptionhandled/repetitio/TestKeyFiles.java) generates temporary P-256 key files. [The test profile](../src/test/resources/application-test.yaml) supplies test-only settings. No developer key or running Compose stack is needed for these tests.

The container fixtures do not run the Compose role initialization script or prove its health checks, mounted keys, Redis persistence or runtime role privileges work. Use the [Compose procedure](../README.md#local-startup) for that separate check. MockMvc exercises the filter chain without making a real browser enforce cookie policy. The [walkthrough](specifications/walkthrough.md) is a manual HTTP exercise.

## Change criteria

- Pair each functional change with a successful case and a meaningful failure or authorization case. Assert persisted state or HTTP results. Mock ports only where real integrations are outside the test's purpose.
- For ownership changes use two accounts and check direct lookup, list/search and relationship writes. For races coordinate the requests with a barrier, then assert the winning result and final state. Avoid sleeps.
- After adding a changeset, test an empty database and update the explicit changelog count in `SchemaIT` to match the legitimate new migration. Preserve the existing constraint assertions.
- Record the command without secrets, tested revision or working tree, outcome and blockers in the [project status](../PROJECT_STATUS.md). Keep raw logs local. [Roadmap](roadmap.md) lists outstanding acceptance work.

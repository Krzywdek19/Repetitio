# Testing strategy

[GitHub Actions](../.github/workflows/verify.yml) runs the full Maven Wrapper lifecycle on pull requests and pushes to main with JDK 21 and Docker on Ubuntu.

Run Maven commands from `backend/`. The [Maven build](../backend/pom.xml) uses Spring Boot's managed JUnit Jupiter stack, Surefire for `*Test` and `*Tests`, and Failsafe for `*IT`. On Unix substitute `sh ./mvnw` for `.\mvnw.cmd`. Use JDK 21. Docker must be running for all Spring context tests that import the container configuration.

## Choose a check

| Purpose | Windows PowerShell command | Requires Docker |
| --- | --- | --- |
| Compile application and tests | `.\mvnw.cmd -B test-compile` | No |
| Architecture checks only | `.\mvnw.cmd -B '-Dtest=ArchitectureTest' test` | No |
| Domain, crypto, error mapping and ArchUnit | `.\mvnw.cmd -B '-Dtest=ArchitectureTest,CredentialsTest,NoteContentTest,BoundaryValidationTest,ApiErrorsTest,JwtKeyConfigurationTest' test` | No |
| Surefire including context startup | `.\mvnw.cmd -B test` | Yes |
| Focused note and relationship checks | `.\mvnw.cmd -B '-Dtest=NoteContentTest' '-Dit.test=NoteIT,FlashcardIT' verify` | Yes |
| Scheduling and application boundaries | `.\mvnw.cmd -B '-Dtest=Sm2Test,Fsrs6Test,SchedulersTest,ReviewServiceTest,ArchitectureTest' test` | No |
| Migration, authorization and races | `.\mvnw.cmd -B '-Dtest=ArchitectureTest' '-Dit.test=SchemaIT,FlashcardIT,LearningIT,HttpWorkflowIT' verify` | Yes |
| Generated API contract | `.\mvnw.cmd -B '-Dtest=ArchitectureTest' '-Dit.test=OpenApiIT' verify` | Yes |
| Complete lifecycle | `.\mvnw.cmd -B clean verify` | Yes |

`test` alone includes [RepetitioApplicationTests](../backend/src/test/java/pl/exceptionhandled/repetitio/RepetitioApplicationTests.java), which starts real containers. It does not execute Failsafe. A filtered run is evidence for its selected scenarios only. Check both `target/surefire-reports` and `target/failsafe-reports` for counts, failures, errors and skips. The next clean build removes these generated reports.

## Learning checks

[LearningIT](../backend/src/test/java/pl/exceptionhandled/repetitio/LearningIT.java) uses a controlled UTC clock, independent transactions and PostgreSQL. Verify the one-microsecond eligibility boundary, waiting, offer changes, simultaneous first writes and duplicate replay, rollback, lock timeout and isolation. The lock test deliberately holds one deck for the database timeout. Direct SQL regression cases check projection values, append-only receipts, practice references and the split-role migration. The [reference comparison](specifications/scheduling.md#reference-verification) is separate from Maven. [SchemaIT](../backend/src/test/java/pl/exceptionhandled/repetitio/SchemaIT.java) also upgrades populated legacy tables in a transaction-local test schema. HttpWorkflowIT covers real JWT access and response status codes. OpenApiIT checks local schema references and both acceptance and replay responses.

## Where to add coverage

All class names below refer to [the test tree](../backend/src/test/java/pl/exceptionhandled/repetitio).

| Change | Relevant tests and observations |
| --- | --- |
| Validation or failures | `CredentialsTest`, `NoteContentTest`, `BoundaryValidationTest` and `ApiErrorsTest` check invalid inputs, redaction, limits and retry headers. |
| Signing or authentication | `JwtKeyConfigurationTest` uses generated key pairs and a controlled clock. `AccountIT` and `SecurityIT` exercise hashing, duplicate accounts, bearer validation, CSRF and request size. |
| Refresh and Redis | `RefreshSessionIT` checks rotation, replay, coordinated reuse and logout at service level. `RedisSecurityIT` races real counters. `RedisOutageIT` stops a dedicated container and expects HTTP 503. |
| Persistence or authorization | `SchemaIT` checks migrations and constraints. `SubjectIT`, `NoteIT` and `FlashcardIT` cover ownership, edits and deletion effects. `NoteIT` treats an SQL-like query as literal text. |
| HTTP integration and concurrency | `HttpWorkflowIT` exercises several modules through MockMvc. `ConcurrencyIT` coordinates competing registrations and renames. `OpenApiIT` checks selected generated paths, security declarations and the problem schema. |
| Dependencies between packages | See [architecture checks](#architecture-checks) for the enforced package rules and their limits. |

## Architecture checks

[ArchitectureTest](../backend/src/test/java/pl/exceptionhandled/repetitio/ArchitectureTest.java) runs automatically in Maven's `test` phase, including during `verify`. ArchUnit imports production bytecode under `pl.exceptionhandled.repetitio` and excludes tests. Six JUnit methods check the following rules.

| Scope | Dependencies that fail the build |
| --- | --- |
| Domain | Classes under `domain` depending on `org.springframework`, `jakarta.persistence`, `tools.jackson` or packages named `adapter`, `application` or `configuration`. |
| Application and web | Application code depending on any adapter, Jakarta Persistence or Spring Data. Web adapters depending on persistence adapters. |
| Business module cycles | Cycles between the top-level feature slices selected for `auth`, `subject`, `note`, `flashcard`, `learning` and `planning`. |
| Cross-feature access | Any reference to another selected feature outside its `application.port.in` packages. |
| Planning | Planning domain has its own Java and shared domain allowlist. Learning cannot depend on planning. |
| Learning domain | Any dependency beyond learning and shared domain types and the Java language, math, time and utility packages. |

The [dependency policy](architecture.md#dependency-rules) is broader. The checks do not automatically discover new features, cover every third-party library or include `shared` and `configuration` in the feature cycle test. Java dependency checks cannot establish SQL ownership, transaction behavior or runtime authorization. Review these separately and test them against the real adapters.

When adding a business feature, extend the shared FEATURES list for both cycle and cross-feature checks. When introducing a new internal package, check whether the existing rules cover it. Run the focused command above and fix violations at the boundary. Do not exclude classes to make the test pass.

## Fixtures and limits of the evidence

[TestcontainersConfiguration](../backend/src/test/java/pl/exceptionhandled/repetitio/TestcontainersConfiguration.java) registers PostgreSQL and Redis service connections. [TestKeyFiles](../backend/src/test/java/pl/exceptionhandled/repetitio/TestKeyFiles.java) generates temporary P-256 key files. [The test profile](../backend/src/test/resources/application-test.yaml) supplies test-only settings. No developer key or running Compose stack is needed for these tests.

The container fixtures do not run the Compose role initialization script or prove its health checks, mounted keys, Redis persistence or runtime role privileges work. Use the [Compose procedure](../README.md#local-startup) for that separate check. MockMvc exercises the filter chain without making a real browser enforce cookie policy. The [walkthrough](specifications/walkthrough.md) is a manual HTTP exercise.

## Change criteria

- Use JUnit, Mockito and Spring test support from the build. Keep domain and service unit tests isolated. Mock ports when real integrations are outside the test's purpose. Use real PostgreSQL and Redis through Testcontainers for infrastructure behavior.
- Give each test one observable purpose, a descriptive name and a clear arrange, act and assert sequence. Use an injected clock for time-dependent behavior. Avoid shared mutable fixtures and test-order dependencies.
- Pair each functional change with success and relevant failure coverage. Each major feature needs at least two meaningful integration scenarios, including a failure or authorization case. Assert persisted state or HTTP results. Include relevant negative cases for malformed input, tampered or expired JWTs, refresh replay, rate limits and injection attempts.
- For ownership changes use two accounts and check direct lookup, list/search and relationship writes. For races coordinate the requests with a barrier, then assert the winning result and final state. Avoid sleeps.
- After adding a changeset, test an empty database and update the explicit changelog count in `SchemaIT` to match the legitimate new migration. Preserve the existing constraint assertions.
- Record the command without secrets, tested revision or working tree, outcome and blockers in the [project status](../PROJECT_STATUS.md). Keep raw logs local. [Roadmap](roadmap.md) lists outstanding acceptance work.

Run [SimulationTest](simulations.md) when changing planning. LearningIT also verifies deadline crossings, concurrent settlement and session selection, pause, rollback and timing replay. SchemaIT exercises the populated 009 upgrade.

## Browser checks

From frontend/ use Node 24, npm ci, npm run lint, npm test and npm run build (includes strict type checking). Vitest runs component and contract tests in jsdom. Playwright runs separately with a real isolated backend. Do not retain traces or credentials.

Install Chromium from frontend/ with `npx playwright install chromium`. From the repository root run `pwsh -NoProfile -File ./scripts/Test-Browser.ps1` (PowerShell 7.3+, Docker, free localhost ports 3000 and 39199). The script copies only infrastructure and backend build inputs, generates local credentials and uses a unique disposable Compose project. It removes only that project's volumes and temporary files. Use -Port to select another API port. Playwright starts Vite, exercises two accounts and drops one real accepted grade response to verify replay. Never point this write test at a shared deployment.

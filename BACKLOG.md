# Repetitio backlog

## Iteration 4 — Frontend MVP

Next — owner review of feat/frontend-mvp and separate squash authorization. No local verification blocker. See [verified stages](PROJECT_STATUS.md#iteration-4--frontend-mvp) through `e48cd6e99f4499c8a4f769947f95a08cb5fe331e`. Backend 128 passed, frontend 17 passed and one Chromium journey passed against real Compose.

- Plan Iteration 5 after review. Define upload limits, storage ownership, retention, OCR error handling and confirmation before persisting normalized note content. Keep approved database decisions in force.
- Consider a wider browser matrix and hosted Playwright once CI usage is known. Current browser coverage is Chromium on localhost.
- Validate the production HTTPS deployment and cookie configuration separately before public use. Review accessibility and visual identity in the future design iteration.

## Backend audit



- Verified `b6eb3fe628b7fa9a6361cf3f5a3f8fa690defe54` with 69 + 59 passing, zero skips, fresh installation and populated Compose upgrade. [Audit results](PROJECT_STATUS.md#backend-audit) include the database mapping and fixed P1 issues. No P0 or P1 outstanding.
- P2 — restore NVD access, measure lock and history costs at deployment scale and validate experimental estimates on real data. Details below.
- P3 — consider checking generated client compatibility in CI when a client exists and tracking plan latency under representative workloads.

## Iteration 3

- Review complete through `7c559e84956f18bc5e44d6c35410f9fedfbdaefb`. Clean verify passed 69 + 58 without skips. The isolated Compose upgrade from 4fad3ef retained existing measured sessions. Stop old backend writers before deploying migration 013. See [policy comparison](docs/simulations.md).
- Review the synthetic tradeoff between material coverage and aging debt. Validate pace on chronological held-out samples and prospective data before using predictions in Iteration 7. Keep mastery and causal claims deferred.
- Rehearse migration locks and retained history costs at deployment scale. Verify privileges on existing installations. Planning revisions protect parent subjects against deletion. A retention or erasure policy requires a separate decision.
- Monitor large-deck read latency, review backlog and partial timing coverage. Investigate admission limits if concurrent planning saturates the database. Restore independent NVD audit access.

## Iteration 2 — Learning Foundation

Completed final review at `78d85c1ea51b3a371d0d660fbb41e7e098128feb` on feat/learning. All 101 tests passed. See [final verification](PROJECT_STATUS.md#iteration-2-review) for smoke checks, algorithm comparison, review commits and limitations.

Next, restore authenticated NVD feed access. Measure operational costs before a large deployment. Review [upgrade privileges](docs/security.md#secrets-and-database-roles) for existing volumes.

## Verified stages

- dcaacf0 · verify review authorization order and generated learning contracts. 2 application tests, 4 architecture checks and 2 OpenAPI integration tests passed.
- 9e3e3ed · bound learning lock waits and translate PostgreSQL contention. 6 architecture and API error tests and 12 PostgreSQL learning scenarios passed. Confirmed safe retry after SQLSTATE 55P03.
- 5fa32cf · report private review history and observed learning statistics. ArchitectureTest, HttpWorkflowIT and LearningIT passed (17 tests).
- e5c31a3 · grade attempts atomically with durable replay and controlled relearning. 4 architecture rules and 15 integration scenarios passed across LearningIT, SchemaIT, HttpWorkflowIT and OpenApiIT.
- 192317c · persist bounded deck study sessions and validate live offers. ArchitectureTest, SchemaIT and LearningIT passed (9 tests) after replacing the JSONB operator parsed as a placeholder with jsonb_exists_all.
- 38210f0 · expose algorithm catalogue and versioned deck settings. 13 scheduler and architecture tests and 7 HTTP and schema tests passed.
- 0532ffe · schedule parallel SM-2 and FSRS projections by versioned strategy. 33 domain and architecture tests passed.
- 1498a2f · manage owned decks and scope flashcard creation and listing. ArchitectureTest, FlashcardIT, SchemaIT, HttpWorkflowIT and OpenApiIT passed (15 tests).
- 7ab7b4a · migrate existing flashcards into subject default decks. ArchitectureTest, SchemaIT, SubjectIT and FlashcardIT passed (12 tests).
- 1876e77 · retain the OpenAPI problem schema and isolate Swagger UI security headers. ArchitectureTest, OpenApiIT and SecurityIT passed (8 tests).

## Iteration 1 acceptance

The local startup and regression checks are complete. The [NVD audit](PROJECT_STATUS.md#outstanding-iteration-1-issues) remains open.

| Step | State | Next action | Dependency |
| --- | --- | --- | --- |
| I12 deployment | Verified locally | Fresh Compose smoke passed. Verify grants separately on upgrades. | Existing volume configuration |
| I12 audit | Blocked | Obtain usable vulnerability data for the resolved dependencies and assess any findings. Do not record private credentials. | Feed access |

I01 through I11 have implementation evidence below. I08 was introduced before HTTP authentication and exercised again in the later HTTP tests. The iteration remains open. See [scope](docs/product.md) and [future work](docs/roadmap.md) before adding work.

## Historical verification ledger

These are earlier results at the named commits. They do not establish the health of the current working tree.

| Step | Work | Commit | Recorded evidence |
| --- | --- | --- | --- |
| I01 | Initial baseline and exclusions | `911135d8ffa46eb6bc80a99544165aa9eed2725b` | Compiled. Initial context test failed when Docker was unavailable. |
| I02 | Private infrastructure and profiles | `2141b1d944cb098315261d2994911b08815342e9` | Test compilation and Compose validation passed. Docker 29.2.1 became available. |
| I03 | Liquibase schema | `76aa89c0f5cadee028059209c3985c72fb82e6fc` | Context startup and 2 schema integration tests passed on an empty database. |
| I04 | Validation, pagination and errors | `21c97f2e92cb7f0daf7cf6aa50aad9295d1dffbc` | 4 focused tests passed. |
| I08 | Redis adapter | `f7fb99f9fa1865551f2017255f04055f4c5113e7` | 4 unit and 2 integration tests passed. 5 of 12 concurrent requests admitted as intended. |
| I05 | Accounts and hashing | `e69ea1e4bb9b7cb1f7ac72b30b33cc6967562048` | 6 unit and 2 integration tests passed. One local registration and verification measurement took 1339 ms. |
| I06 | HTTP authentication and JWT | `2b97ba00415c14b8fe8f7e41d375307776e6c669` | 6 unit and 3 HTTP integration scenarios passed, including CSRF and invalid tokens. |
| I07 | Refresh rotation and logout | `d0ad2ca502c9ae6e76af272cb11fb912792b41c2` | 6 unit and 6 security integration scenarios passed, including concurrent reuse. |
| I09 | Subjects | `151b6bdb687a21dc44bd26017bf8ae5da8afef3a` | 6 unit and 2 subject scenarios passed, including ownership and stale versions. |
| I10 | Structured notes and literal search | `55e8c436fa26b7020c3760d44cd727e1a6af831a` | 9 unit and 2 note scenarios passed, including cross-account denial and SQL-like input. |
| I11 | Flashcards and source links | `526609347cf641e032fc7593eb8d8df1b8f6068f` | 9 unit and 3 integration scenarios passed, including move and deletion effects. |
| I12 | Architecture | `a77939791b06f67b2b0b758e9973eae86ae0f6ad` | 4 architecture rules passed. |
| I12 | HTTP, concurrency and outage tests | `38344ca95f849582310ec98b6b6a784d2eb2eaa7` | 13 unit or architecture tests and 5 integration scenarios passed, including Redis outage. |
| I12 | JWT clock and key verification | `d3dfe9a6f5188b9ed646978378fe8535f4ed95a5` | 3 key tests passed on controlled clocks, wrong keys and invalid curves. |
| I12 | Technical documentation | `fce833ab341cfc82e71bb1641da53d1eeb5ad01e` | 16 focused tests passed. Checked Compose syntax, 22 routes, 21 environment settings, JSON, shell examples and links. |
| I12 | Versioned agent handoff | `04193a19e8687d3fa08e0d20d7e122c32eada50e` | 16 focused tests and 200 internal links passed. Verified that local credentials and generated output stay ignored. |
| I12 | Feature boundaries and ArchUnit coverage | `71effc5c016f599487e1734f2f75c08182832e53` | All 4 architecture tests passed. Checked 213 internal documentation links. |
| I12 | Agent workflow | `5094cb5b12a3c7c119203fb30434ec4d2af8d3c2` | 16 focused tests passed. |
| I12 | Last committed baseline before planning | `3beda59c2705d09c5c5fd788814f52e83535da2a` | Clean export passed 17 Surefire and 24 Failsafe tests. Staged changes have a separate contract failure. |

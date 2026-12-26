# Repetitio backlog

## Iteration 3

Next step — Review invariants and run full regression. Synthetic validation only.

- f8e49ec395fc7e7662220907d3769af210be7172 · test(planning): verify populated upgrades and exact deadline acceptance. 11 unit/architecture and 25 integration checks passed including 009 upgrade, split permissions, boundary and manual study.

- 79008e281cf6780cdef766f9a4e96fd993c13551 · feat(api): expose owned planning preferences, goals and selected sessions. 9 unit/architecture and 7 HTTP/OpenAPI integration checks passed including malformed timing, cross-account and schema references.

- 23de171f7ca0d3f17a6c5c682d7ad8c26d249fd0 · test(planning): compare synthetic workloads and tune the robust window. 13 unit/architecture checks passed including 57 repeated trajectories, grid and four sizes.

- 16f56580cb3c19d2906d303d8adf0ce0f2de824a · feat(planning): recompute committed inputs and bind plan revisions to study sessions. 19 unit/architecture and 23 integration checks passed including rollback, pause and retry.

- 11b1501e5d640072bf935d6e4f7c6f1450562d90 · feat(planning): select deadline-aware tasks and assess soft capacity. 10 unit/architecture checks passed including determinism and shortfall.

- ee35f5e8bc27fb98f31a4912f5de8db5ec9c316a · feat(planning): estimate pace with a bounded median and MAD guarded EWMA. 8 unit/architecture checks passed. Cold start, drift and zero MAD covered.

- 6494698032cfd19efaadb5cca22ca5bc4681adb4 · feat(learning): bind optional validated study time to review receipts. 9 unit/architecture and 21 integration checks passed including concurrent timing replay.

- f57373c6655bf04ca0e6370018d10435f860ab6e · feat(planning): persist versioned goals and settle expired periods. 9 unit/architecture and 20 integration checks passed including concurrent settlement and immutable history.

- 5c980a49a5da970e330fd6ea9fb8ccbb00016aa3 · docs(planning): define adaptive learning architecture and policies. Base 5f772be clean verify passed 54 + 47 after starting Docker. Links passed.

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

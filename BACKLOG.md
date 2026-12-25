# Repetitio backlog

## Iteration 2 — Learning Foundation

Verified design revision `dceb9a45fc923dabd7b3a23611fe439ee7e2d606`. All 16 selected baseline tests passed. Implementation started. The isolated FSRS-6 numerical model and feature boundary checks passed 15 tests at `e8d88a5101269252924170c8b3144456919b4230`. See the [seven decisions](docs/iteration-2.md#decision-map), [delivery sequence](docs/iteration-2.md#delivery-sequence) and [roadmap](docs/roadmap.md#planned-delivery). Previous plans at `0ad6998` are historical.

- Native SM-2 and FSRS-6 calculations verified at `1188393ff98b28c64b159e1200c7896f80d3d414`. Clean export passed 61 tests. The working tree still fails only the separate OpenAPI contract. See [implementation verification](PROJECT_STATUS.md#learning-implementation-verification).
- Next, resolve L0 before schema or authoring work. Choose the deck authoring boundary, compatibility for existing card writes and a retention policy for deletion and transfer.
- L1–L4 are incomplete. Design the backfill, mathematical fixtures, rating eligibility and projection readiness before making a strategy selectable.
- L5–L8 are pending. Decide queue bounds, retry retention and time measurement. Verify concurrency, history and statistics.
- Later goal planning, forecasting and frontend work depend on reliable observations. No planner, model calibration or UI is part of Learning Foundation.

## Iteration 1 acceptance

See [verification evidence and blockers](PROJECT_STATUS.md#iteration-1-verification). The committed baseline passed. The local OpenAPI contract still fails, the dependency audit lacks data and the runtime stack is unverified.

| Step | State | Next action | Dependency |
| --- | --- | --- | --- |
| I12 OpenAPI | Failing | Inspect the generated document and make `OpenApiIT` pass without weakening its checks. Review the separate staged changes before committing any of them. | Docker, Springdoc work |
| I12 deployment | Pending | Verify local bootstrap, role privileges, startup and persistence using isolated resources. Avoid exposing credentials or modifying existing volumes. | Docker, staged infrastructure |
| I12 audit | Blocked | Obtain usable vulnerability data for the resolved dependencies and assess any findings. Do not record private credentials. | Feed access |
| I12 regression | Pending | Run the complete Maven suite after the outstanding changes. Review both reports and rerun affected checks after fixes. | Docker, contract fix and intended configuration |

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

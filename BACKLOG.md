# Iteration 1 backlog

## Current handoff

- The verified technical documentation baseline is `fce833ab341cfc82e71bb1641da53d1eeb5ad01e`. Use `git log -1 --format=%H -- AGENTS.md BACKLOG.md PROJECT_STATUS.md` to identify the handoff revision.
- The original working tree included local application changes. All 16 selected tests passed with zero failures, errors or skips. See [project status](PROJECT_STATUS.md) for the scope of verification.
- The next implementation step is to resolve the generated `ProblemDetail` schema failure in the local OpenAPI work. Check whether that work is present before trying to reproduce it.
- Remaining blockers are the failing contract test and unavailable dependency audit data. Full verification and Compose runtime checks are pending. The [roadmap](docs/roadmap.md) defines acceptance evidence.

## Remaining work

| Step | State | Next action | Dependency |
| --- | --- | --- | --- |
| I12 documents | Done | Maintain the [documentation map](README.md#documentation) with changes. | I01–I11 |
| I12 OpenAPI | Failing | Inspect the generated document and make `OpenApiIT` pass without weakening its checks. Review the separate staged changes before committing any of them. | Docker, Springdoc work |
| I12 deployment | Pending | Verify local bootstrap, role privileges, startup and persistence using isolated resources. Avoid exposing credentials or modifying existing volumes. | Docker, staged infrastructure |
| I12 audit | Blocked | Obtain usable vulnerability data for the resolved dependencies and assess any findings. Do not record private credentials. | Feed access |
| I12 regression | Pending | Run the complete Maven suite after the outstanding changes. Review both reports and rerun affected checks after fixes. | Docker, contract fix and intended configuration |

I01 through I11 have implementation evidence below. I08 was introduced before HTTP authentication and exercised again in the later HTTP tests. The iteration remains open. See [scope](docs/product.md) and [future work](docs/roadmap.md#outside-the-current-iteration) before adding work.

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

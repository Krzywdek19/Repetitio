# Repetitio project status

## Resume here

Iteration 1 covers Core and Security. Final application acceptance remains open. Follow [AGENTS.md](AGENTS.md) to compare your checkout with this handoff. Use `git log -1 --format=%H -- BACKLOG.md PROJECT_STATUS.md` to identify the handoff commit itself.

The latest verified change is `5094cb5b12a3c7c119203fb30434ec4d2af8d3c2` for the agent workflow and coding standards. The architecture guide was verified at `71effc5c016f599487e1734f2f75c08182832e53`. The most recent committed application change is `d3dfe9a6f5188b9ed646978378fe8535f4ed95a5`.

The original development checkout has 15 staged application, test and infrastructure changes. They include Springdoc, web security and DTO changes, the OpenAPI test, database role separation, local setup scripts, container patches and configuration. These changes are absent from a fresh checkout of this handoff. Review any local changes independently before making an implementation commit. See the [checkout guide](README.md#check-your-checkout).

## Verification

- `.\mvnw.cmd -o -B '-Dtest=ArchitectureTest' test` passed all 4 architecture tests on JDK 21. Main and test classes were up to date.
- `.\mvnw.cmd -o -B '-Dtest=ArchitectureTest,CredentialsTest,NoteContentTest,BoundaryValidationTest,ApiErrorsTest,JwtKeyConfigurationTest' test` passed all 16 selected tests, including the 4 architecture checks, with zero failures, errors or skips. Verified the Git workflow has a single publication rule in [AGENTS.md](AGENTS.md#verification-and-local-git-workflow).
- All 226 internal links resolved across 26 Markdown files. The Maven checks used the original working tree, including staged code. No application code or tests changed. The full Docker-based `clean verify` suite was not run for this documentation change. See [the verification ledger](BACKLOG.md#historical-verification-ledger) for earlier results.

## Next implementation step and blockers

1. Inspect `OpenApiIT.shouldDescribeResourceVersionsAndAuthenticationSecurity` and `OpenApiConfiguration` if the local Springdoc changes are present. The last saved run failed at line 29 with no value for `$.components.schemas.ProblemDetail`. The historical log was `target/openapi-verify.log` and can disappear on a clean build. Reproduce with `.\mvnw.cmd -B '-Dtest=ArchitectureTest' '-Dit.test=OpenApiIT' verify` using Docker. Inspect the generated schema and references before deciding on a fix. Preserve the contract assertions.
2. Keep the unrelated deployment changes separate. Runtime startup, isolated database initialization, role privileges, mounted keys and Redis persistence are unverified. A valid Compose template proves syntax only.
3. The previous Dependency-Check 13.0.0 run lacked an NVD API key and usable feed data. No clean vulnerability result is available. Full Maven verification remains pending.

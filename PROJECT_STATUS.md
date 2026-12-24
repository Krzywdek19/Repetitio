# Repetitio project status

## Resume here

Iteration 1 covers Core and Security. Final application acceptance remains open. The verified [technical documentation](README.md#documentation) baseline is `fce833ab341cfc82e71bb1641da53d1eeb5ad01e` on `main`. The most recent committed application change at handoff is `d3dfe9a6f5188b9ed646978378fe8535f4ed95a5`.

Read [AGENTS.md](AGENTS.md), then compare `git log -5 --oneline`, `git status --short --branch` and `git diff --cached --stat` with this handoff. The six root handoff documents are tracked. Use `git log -1 --format=%H -- AGENTS.md BACKLOG.md PROJECT_STATUS.md` to identify the handoff revision.

The original development checkout has 15 staged application, test and infrastructure changes. They include Springdoc, web security and DTO changes, the OpenAPI test, database role separation, local setup scripts, container patches and configuration. These changes are absent from a fresh checkout of this handoff. Review any local changes independently before making an implementation commit. See the [checkout guide](README.md#check-your-checkout).

## Checks for the documentation step

These checks used the actual working tree including the staged application changes. No application source, configuration or test was edited for this task.

- `.\mvnw.cmd -o -B '-Dtest=ArchitectureTest,CredentialsTest,NoteContentTest,BoundaryValidationTest,ApiErrorsTest,JwtKeyConfigurationTest' test` passed using JDK 21. Main and test classes were up to date. All 12 unit tests and 4 ArchUnit rules passed without errors or skips.
- `docker compose --env-file .env.example config --quiet` passed without starting services.
- Compared Markdown route tables against 5 controller classes. All 22 method/path pairs matched. All 21 template settings appeared in the README. Checked 160 internal links in the shared documents, including section references. Parsed 15 JSON blocks and 2 inline JSON payloads.
- Checked 6 command blocks with `bash -n` or the PowerShell parser. The HTTP walkthrough was not run. No full `clean verify` was performed during this documentation task.
- Reviewed the staged documentation and ran `git diff --cached --check -- README.md docs`. The path-limited local commit included 20 Markdown files.
- When adding the handoff files to Git, the same Maven selection passed again. All 200 internal links across 26 Markdown documents resolved. Git still ignores local credentials, key files, logs and build output.

## Next implementation step and blockers

1. Inspect `OpenApiIT.shouldDescribeResourceVersionsAndAuthenticationSecurity` and `OpenApiConfiguration` in the staged work. The last saved run failed at line 29 with no value for `$.components.schemas.ProblemDetail`. The historical log was `target/openapi-verify.log` and can disappear on a clean build. Reproduce with `.\mvnw.cmd -B '-Dtest=ArchitectureTest' '-Dit.test=OpenApiIT' verify` using Docker. Inspect the generated schema and references before deciding on a fix. Preserve the contract assertions.
2. Keep the unrelated deployment changes separate. Runtime startup, isolated database initialization, role privileges, mounted keys and Redis persistence are unverified. A valid Compose template proves syntax only.
3. The previous Dependency-Check 13.0.0 run lacked an NVD API key and usable feed data. No clean vulnerability result is available. Full Maven verification remains pending.

See [backlog and earlier test results](BACKLOG.md) for work order and [testing strategy](docs/testing-strategy.md) for the verification commands. Update both handoff files after every verified step.

# Repetitio project status

## Resume here

On `feat/learning` the [approved direction](docs/iteration-2.md#decision-map) replaces the earlier subject-based design. The Learning domain contains isolated SM-2 and FSRS-6 calculations. No learning routes or tables exist yet. Read [AGENTS.md](AGENTS.md), the [backlog](BACKLOG.md) and [ADR index](docs/adr/README.md). Check the local index before staging. Only the owner publishes.

Next, review the [remaining decisions](docs/iteration-2.md#decisions-still-needed). The owner authorized Iteration 2 implementation. Confirm deck ownership boundaries, compatibility, deletion, scheduling and session policy before dependent work. Preserve the existing staged work and isolate any Iteration 1 repair.

## Learning implementation verification

- Latest verified implementation `1188393ff98b28c64b159e1200c7896f80d3d414`. All 24 focused tests passed with `.\mvnw.cmd -o -B "-Dtest=Sm2Test,Fsrs6Test,ArchitectureTest" test`. This includes nine SM-2 tests. Checked 309 internal file links.
- Docker Desktop was initially stopped. After startup, `.\mvnw.cmd -o -B verify` in the working tree passed 37 Surefire tests and 24 of 25 Failsafe tests. Only the pre-existing staged OpenApiIT failed on the missing ProblemDetail schema. No skips. Keep the 15 staged changes isolated unless the owner authorizes a separate repair.
- A temporary export of the preceding revision plus the SM-2 patch passed `.\mvnw.cmd -o -B clean verify` with PostgreSQL and Redis (37 Surefire and 24 Failsafe). Reproduce by exporting the verified implementation with git archive into an empty directory and running that command with Docker active. No learning database behavior was exercised. Next, confirm the L0 choices and rehearse migration against populated subjects.

- `e8d88a5101269252924170c8b3144456919b4230` passed compilation and all 15 tests with `.\mvnw.cmd -o -B "-Dtest=Fsrs6Test,ArchitectureTest" test` on Java 21. No skips. The numerical fixtures use direct power expressions calculated independently of the Java implementation. The upstream Python runtime was not executed. The 15 previously staged paths retained their original index hashes.

## Learning design verification

The latest verified design commit is `dceb9a45fc923dabd7b3a23611fe439ee7e2d606`. Identify the handoff itself with `git log -1 --format=%H -- PROJECT_STATUS.md`.

- The offline Maven selection recorded below passed 16 tests including four ArchUnit checks. Compilation was up to date. This is baseline evidence only. No learning implementation, migration, forecast or scheduler was executed.
- Checked 304 internal links across 36 Markdown files, the 11-record ADR index and the seven-decision map. Reviewed the retry example, recalculated the FSRS example and checked the Europe/Warsaw deadline boundary. Full container verification was not repeated for this documentation revision.
- Open design risks include cascades erasing history, cross-deck access, duplicate queue advances, unsupported short-step behavior and biased predictions. See the backlog above for next steps.

## Iteration 1 verification

- Exported committed revision `3beda59c2705d09c5c5fd788814f52e83535da2a` to an isolated directory and ran `.\mvnw.cmd -o -B clean verify` on JDK 21 with Docker and Testcontainers. All 41 tests passed (17 Surefire, 24 Failsafe). There were no skips.
- In the original checkout, `.\mvnw.cmd -o -B verify` passed 17 Surefire and 24 of 25 Failsafe tests. One failure, no errors or skips. `OpenApiIT` line 29 still cannot find `$.components.schemas.ProblemDetail`. The staged Springdoc work and this extra test are absent from the committed baseline.
- `docker compose --env-file .env.example config --quiet` passed. This checks the template only. The previous dependency audit had no usable NVD data. Runtime validation and the audit are still open. Iteration 1 acceptance remains incomplete.
- The original development checkout has 15 staged application, test and infrastructure changes. They include Springdoc, web security and DTO changes, the OpenAPI test, database role separation, local setup scripts, container patches and configuration. These changes are absent from a fresh checkout of this handoff. Review any local changes independently before making an implementation commit. See the [checkout guide](README.md#check-your-checkout).

## Historical checks before the deck revision

- `.\mvnw.cmd -o -B '-Dtest=ArchitectureTest,CredentialsTest,NoteContentTest,BoundaryValidationTest,ApiErrorsTest,JwtKeyConfigurationTest' test` passed all 16 selected checks. The four ArchUnit tests cover existing packages only.
- Compared SM-2 progression and FSRS-6 examples against the references in the [numerical specification](docs/specifications/scheduling.md). No learning code, migrations or tests exist yet.
- `.\mvnw.cmd -o -B '-Dtest=ArchitectureTest,BoundaryValidationTest' '-Dit.test=SchemaIT,SubjectIT,FlashcardIT' verify` passed 6 Surefire and 7 Failsafe checks for the existing architecture, validation, schema, subject and flashcard features. The original proposed routes and sample receipt are superseded.

- Final handoff checks resolved 271 internal links across 32 Markdown files. The focused `ArchitectureTest` run passed all 4 checks again.

## Outstanding Iteration 1 issues

- Reproduce the OpenAPI failure with `.\mvnw.cmd -B '-Dtest=ArchitectureTest' '-Dit.test=OpenApiIT' verify` using Docker if the staged work is present. Inspect `OpenApiConfiguration` and the generated schemas. Preserve the assertions.
- Verify the local stack on isolated resources and repeat the dependency audit with usable data. See [acceptance criteria](docs/roadmap.md#open-iteration-1-acceptance-work). Run full verification on the intended integrated revision after any repair.

# Repetitio project status

## Resume here

The review branch is `feat/learning`. Its planning handoff is `0dd5683822384d22c2641628c755ddade696bbb0`. The README navigation update passed all 4 architecture tests and 274 internal link checks.

**Iteration 2 awaits explicit owner approval.** Latest verified planning commit `0ad6998076443313d41042ce676c3275134e2c5b`. The proposed decisions and numerical notes are at `6ea695e7e86eacbc6c0e02ea29fdcf52d15ae587`. Use `git log -1 --format=%H -- BACKLOG.md PROJECT_STATUS.md` to identify the handoff itself.

- Read [AGENTS.md](AGENTS.md), [backlog](BACKLOG.md), the [plan and decision checklist](docs/iteration-2.md#approval-checklist) and [REST proposal](docs/specifications/learning.md). The next step is owner review of the study-set definition, scheduling and switch behavior, retention, session limits and baseline. No approval is implied by these commits.
- After approval, start at L0. Keep repairs to the pre-existing staged work separate and within the approved scope. No Java files, dependencies, tests, application configuration or migrations were changed in planning.

## Iteration 1 verification

- Exported committed revision `3beda59c2705d09c5c5fd788814f52e83535da2a` to an isolated directory and ran `.\mvnw.cmd -o -B clean verify` on JDK 21 with Docker and Testcontainers. All 41 tests passed (17 Surefire, 24 Failsafe). There were no skips.
- In the original checkout, `.\mvnw.cmd -o -B verify` passed 17 Surefire and 24 of 25 Failsafe tests. One failure, no errors or skips. `OpenApiIT` line 29 still cannot find `$.components.schemas.ProblemDetail`. The staged Springdoc work and this extra test are absent from the committed baseline.
- `docker compose --env-file .env.example config --quiet` passed. This checks the template only. The previous dependency audit had no usable NVD data. Runtime validation and the audit are still open. Iteration 1 acceptance remains incomplete.
- The original development checkout has 15 staged application, test and infrastructure changes. They include Springdoc, web security and DTO changes, the OpenAPI test, database role separation, local setup scripts, container patches and configuration. These changes are absent from a fresh checkout of this handoff. Review any local changes independently before making an implementation commit. See the [checkout guide](README.md#check-your-checkout).

## Planning verification

- `.\mvnw.cmd -o -B '-Dtest=ArchitectureTest,CredentialsTest,NoteContentTest,BoundaryValidationTest,ApiErrorsTest,JwtKeyConfigurationTest' test` passed all 16 selected checks. The four ArchUnit tests cover existing packages only.
- Compared SM-2 progression and FSRS-6 examples against the references in the [numerical specification](docs/specifications/scheduling.md). No learning code, migrations or tests exist yet.
- `.\mvnw.cmd -o -B '-Dtest=ArchitectureTest,BoundaryValidationTest' '-Dit.test=SchemaIT,SubjectIT,FlashcardIT' verify` passed 6 Surefire and 7 Failsafe checks for the existing architecture, validation, schema, subject and flashcard features. Checked the 10 proposed method/path pairs separately from 22 implemented routes. Validated the example JSON, settings versions and interval in the sample receipt.

- Final handoff checks resolved 271 internal links across 32 Markdown files. The focused `ArchitectureTest` run passed all 4 checks again.

## Outstanding Iteration 1 issues

- Reproduce the OpenAPI failure with `.\mvnw.cmd -B '-Dtest=ArchitectureTest' '-Dit.test=OpenApiIT' verify` using Docker if the staged work is present. Inspect `OpenApiConfiguration` and the generated schemas. Preserve the assertions.
- Verify the local stack on isolated resources and repeat the dependency audit with usable data. See [acceptance criteria](docs/roadmap.md#open-iteration-1-acceptance-work). Run full verification on the intended integrated revision after any repair.

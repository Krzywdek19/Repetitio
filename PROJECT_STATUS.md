# Repetitio project status

## Iteration 4 — Frontend MVP

**Ready for owner review on feat/frontend-mvp.** Started at main cdfd4d3. Last verified implementation `e48cd6e99f4499c8a4f769947f95a08cb5fe331e`. The following handoff changes documentation only. Resolve its SHA with `git log -1 --format=%H -- PROJECT_STATUS.md`. No merge or push authorized. Next — owner review, then scope [Iteration 5](docs/roadmap.md#planned-delivery). No known blocking integration failure.

### Final checks

- Stage 4.0 introduced the minimum independently buildable React entry point before feature development. Stage 4.1 completed its tooling. The source tree hash for main:src and HEAD:backend/src is identical, including all Liquibase paths below the classpath root. No changes to application logic, approved model, migrations, developer credentials or existing database volumes. The ERD document received relative link adjustments only.
- JDK 21, Maven Wrapper and Testcontainers passed two clean verify runs (69 Surefire including six ArchUnit, 59 Failsafe, no skips). Docker Compose config, PostgreSQL, Redis and backend health passed. The isolated database applied 14 changesets. OpenAPI retained 31 paths and 47 operations.
- Local Node 25.9.0, npm 11.12.1. Clean install, ESLint, TypeScript, 17 Vitest checks and Vite production build passed. Node emitted a localStorage warning in jsdom. The test setup supplies an in-memory fallback. CI targets Node 24 and has not run remotely.
- [Browser test procedure](docs/testing-strategy.md#browser-checks) passed one combined Chromium scenario covering both account lifecycles, concurrent reload, materials, editor formatting across saves, settings, timed manual study with a deliberately lost accepted response, single observation, goal and budget, untimed recommended study and isolation. No hosted HTTPS, other browsers or production load tested. The client resumes the last known session per deck. Exact pending grade payloads live only in memory.

### Verified stage commits

- e48cd6e99f4499c8a4f769947f95a08cb5fe331e · feat(learning): allow grading without submitting active time. Fresh npm ci, lint, typecheck, 17 Vitest checks and Vite production build passed. Chromium passed simultaneous two-tab restoration, timed replay and untimed grade against isolated Compose.

- cfe6ba087ed0fc1754891e578e282b16dda14d97 · test(e2e): isolate Compose fixtures from developer data. Separate Compose project healthy, Chromium workflow passed. Backend clean verify repeated with 128 passed and zero skips.

- c53fff0ec615dedc46c390ef013a4f89ce8337b6 · fix(auth): fence request retries across accounts and enforce retry delays. Lint, 17 tests including account change and renewal and build passed.

- 36d2ff9d046191d89fc0b6790654ccba04f3790e · test(frontend): exercise browser workflows and preserve editor focus. Real Playwright flow passed from registration through isolation, including a lost grade response, reload and planned study. Lint, 15 tests and build passed.

- 102e7712b1622045797d0d26fda6904a87a17239 · feat(frontend): add deck dashboard and observed review reports. Lint, fifteen tests including missing recall and production build passed.

- 5d2a515ff7ae4e38bb9f12ac06f1a6fa2675629f · feat(planning): manage goals and launch revision-bound sessions. Lint, fourteen tests including calendar dates and units and build passed.

- ff8faa04f5ede31e519db0c62bb74b59f3245573 · feat(learning): support server offers and retry-safe timed grading. Lint, twelve tests including timer, terminal states and grading and build passed.

- 7fca48b341aaf392bef7bea93d754bd2a48fbe97 · feat(learning): configure deck algorithms from catalogue metadata. Lint, nine tests including parameter selection and build passed.

- a63b090d2e1e9fbc771e0c99c1f49c7cec07652a · feat(cards): manage subject decks and source-linked flashcards. Lint, eight tests including source selection and build passed.

- 41900b49f5d26a947cd67a85d843ca9fd13d6457 · feat(notes): edit constrained documents and protect unsaved changes. Lint, seven tests including Tiptap round trips and build passed.

- dfc84ecf69e6dd26940e72557b226717550f85bd · feat(subjects): manage paginated subjects with versioned changes. Lint, validation and conflict tests and build passed.

- c12a2d09d41975e7ffee83b464a2c3659c376614 · feat(auth): protect browser routes and serialize cookie rotation. Lint, three tests including ambiguous refresh and production build passed.

- 380060e9651605ff827c6c5c35d7e535e27a05de · feat(frontend): add typed Fetch transport and query-backed navigation. Lint, two tests and build passed.

- 5ad88d0f22d8aa129598281f8ff48ed4544e08d3 · chore(frontend): configure linting and independent CI checks. Lint, one test and production build passed. Hosted CI pending publication.

- 0462501688cdafd53dd78e6072b4e32d94876cad · refactor(repo): reorganize project into backend and frontend monorepo. Maven clean verify 69 + 59 passed, zero skips. Identical src tree, 14 migrations, Compose config, isolated startup, health UP, 47 operations, Markdown paths, frontend build and one mount test passed.

## Backend audit

**Historical baseline before Iteration 4.** No open P0 or P1 in scope. Verified implementation `b6eb3fe628b7fa9a6361cf3f5a3f8fa690defe54` on feat/adaptive-learning. Only handoff files follow. Identify the local integration commit with `git log -1 --format=%H main -- PROJECT_STATUS.md` and compare its tree with the feature tip. Publication belongs to the owner.

- P1 resolved in 05dcf17 and 5499e59. Trusted browser preflight now accepts Idempotency-Key. OpenAPI removes the spurious CSRF query parameter and requires refresh and CSRF cookies with the header on rotation. See the [integration walkthrough](docs/specifications/walkthrough.md) and roadmap updated in 4a7fc74.
- P2 resolved in 0e8f7b7. Minimal JDK 21 GitHub Actions verification added. YAML parsed locally, hosted run pending publication.
- JDK 21, Docker and `sh ./mvnw -o -B clean verify` (now from backend/) passed 69 Surefire tests including six ArchUnit checks and 59 Failsafe tests with zero failures, errors or skips. Includes fresh Liquibase installation, populated upgrade regression, ownership, contention, refresh replay, Redis outage, scheduling and synthetic planning. No changes to mathematics or query strategy. Earlier reference comparisons and scale measurements remain applicable.
- Isolated Compose with generated local credentials passed health checks and HTTP smoke before and after upgrade. Register, authenticate, create subject, note, deck and linked card, switch to FSRS, configure budget and goal, pause and resume, read plan, study, grade with 500 ms timing, retry with one observation, rotate refresh, read statistics and log out. Preflight 200, logout 204, Swagger UI 200, OpenAPI 31 paths and 47 operations. Browser verification follows in the Iteration 4 record above.
- OSV returned no matches for 142 Maven runtime coordinates. This excludes image and host analysis. Independent NVD access remains unavailable. See [backlog](BACKLOG.md#backend-audit) for operational limits.

### Database verification through 014

P1 resolved in b6eb3fe. Compared section 6 of the approved database design and the [logical ERDs](docs/domain-model.md) with PostgreSQL for Iterations 1–3. [014](backend/src/main/resources/db/changelog/changes/014-review-relations.sql) renames learning_progress to review_schedules and accepted_reviews to review_logs in place. Four JDBC stores use the new names. No JPA mapping referenced either table. Historical changesets and approved design remain unchanged.

| Module | Physical tables and integrity |
| --- | --- |
| Auth | users, refresh_sessions, refresh_tokens. Sessions belong to users and group rotation history. |
| Subject and note | subjects belong to users. notes belong to subjects. |
| Flashcard | decks, flashcards, flashcard_sources. Subject FK plus same-subject deck membership and many-to-many note links. |
| Learning | learning_settings, study_sessions, study_items (session items), review_schedules (progress), review_logs (accepted attempts). BR-11 allows zero schedules until first grading and one thereafter. Deleting a card removes its checkpoint. BR-09 retains the card ID and attempt through the item and owned deck without the deleted text. |
| Planning | planning_history retains deck revisions linked by the review preference version FK. |
| Liquibase | databasechangelog and databasechangeloglock are inaccessible to the runtime role. |

Stopped the older backend on a populated 013 volume and rebuilt with 014. Both table OIDs and full serialized rows for a measured review and its checkpoint matched. Compared PostgreSQL catalogs before and after accounting for the two names. Across 16 tables, 147 columns including types, nullability and defaults, 15 primary keys, 14 unique constraints, 23 foreign keys including deletion actions, 68 checks, 18 additional indexes and seven triggers were preserved. The migrator owns the tables. Runtime grants stayed unchanged with SELECT and INSERT only on review_logs and planning_history. Retained constraint names are technical identifiers. Follow the [upgrade instructions](README.md#upgrading-the-backend) before deploying.

Owner deferred source_documents, note_chunks, generation_jobs, generation_job_notes and flashcard_proposals to Iterations 5–6. No outstanding database mismatch within the approved scope.

## Iteration 3

### Iteration 3 code review

Verified implementation `7c559e84956f18bc5e44d6c35410f9fedfbdaefb` against pre-review head 4fad3ef. Resolve the documentation handoff via `git log -1 --format=%H -- PROJECT_STATUS.md`.

- JDK 21, Docker Desktop, `.\mvnw.cmd -o -B clean verify` passed 69 Surefire including six architecture checks and 58 Failsafe tests in 97 seconds. No failures, errors or skips. Included fresh PostgreSQL, upgrade from populated 009, JWT ownership, retry, rollback, concurrent writers, pause, immutable evidence and OpenAPI. No changes to scheduler mathematics, dependencies or module direction.
- Reproduced all previous 57 trajectories and 18 sensitivity rows before revising the simulator. The [updated report](docs/simulations.md) matches all 60 paired trajectories and 18 sensitivity rows. An independent JavaScript check reconstructed java.util.Random from the seeds, sorted median and absolute deviations independently and updated the EWMA using the weighted sum form. All 90 rounded error metrics matched. Simulations do not establish educational efficacy.
- Stop old backend writers before [migration 013](docs/domain-model.md#planning-deployment). Schema 013 requires planned selections at insert. Refresh unexecuted hybrid-1 previews because hybrid-2 changes selection and forecast rules. Existing sessions retain their receipts.
- Rehearsed the 012 to 013 upgrade with separate Compose credentials and volumes. Built 4fad3ef, recorded a planned grade with active time via HTTP, stopped the backend, rebuilt 7c559e8 on the same volumes and verified 13 changesets plus the original measured selection. A second owner flow produced a second measured selection. Swagger returned 200, six planning paths were available and replay preserved sequence 1.
- Operational limits remain. Forecast shortfall is an optimistic lower bound with divisible work, future failures are unknown and server timing cannot establish attention. Practice references still require a live session head check. Evaluate the coverage versus overdue tradeoff prospectively. No new external vulnerability scan, production load test or real learner calibration.

### Review commits

- 7c559e84956f18bc5e44d6c35410f9fedfbdaefb · fix(learning): persist immutable session decisions and first start times. Clean verify passed 69 Surefire and 58 Failsafe including migration 013, replay and write protection.

- 07d9d10dafe45260884dfced9a681e50a560b2e3 · fix(api): reject coercion of pause flags and goal dates. 9 architecture/domain and 7 HTTP/OpenAPI checks passed. Invalid input does not advance versions.

- 1ddb9deb2e0b0a394c8c883eb19d67a314c0dbf7 · fix(planning): preserve the inclusive recall threshold in domain scoring. 34 unit and architecture checks passed including adjacent doubles, 0/1 bounds, simulations and both schedulers.

- cde9b59ca0311c6785c42e1aa5a6579b9a42adc6 · test(planning): pair simulated outcomes and verify actual deadline overrides. 11 checks passed. All 60 trajectories and 18 sensitivity rows match the report. Independent recomputation matched 90 rounded error metrics.

- 6b7e490abec96e27adbab8b2e6197febbdd2bb3d · fix(learning): lock and validate owned slots before planned session creation. 10 unit/architecture and 28 integration checks passed. Mixed decks, stale versions and duplicates roll back.

- aa3d2205424a9dd7b228b9d4b969d41a98359ad5 · fix(planning): respect release times and local day capacity in feasibility. 15 unit and architecture checks passed. All 57 policy and 18 estimator rows reproduced.

### Pre-review handoff at 4fad3ef

Verified code and test revision `735d4ba18ce65af02d9493579d96f510fc5b1af9` from main 5f772be. The following handoff commit changes documentation only. Use `git log -1 --format=%H -- PROJECT_STATUS.md` to resolve its SHA.

### Pre-review checks

- JDK 21, Docker Desktop, `.\mvnw.cmd -o -B clean verify` passed 67 Surefire tests (including six ArchUnit checks) and 56 Failsafe tests. Zero failures, errors or skips. Maven time 89 seconds. Baseline 54 + 47. See [simulation methods and results](docs/simulations.md) for all 57 policy trajectories, parameter sensitivity and scale runs.
- SchemaIT applied all 12 changesets on fresh PostgreSQL and verified the SQL upgrade on a separate populated 009 schema with a real receipt. Existing timing and preference references remained null. Role checks passed. No user database was migrated.
- Smoke tested runtime revision 79008e2 (later commits changed tests and documentation only). Export a clean archive, initialize fresh local credentials with scripts/Initialize-LocalEnvironment.ps1, choose a unique Compose project and loopback port and run `docker compose up --build --wait`. Follow [the API examples](docs/specifications/planning.md#http-contract) with a current date. Register and log in with CSRF, create subject, deck and card, set budget and goal, open a planned session, start timing and submit GOOD with 500 ms. Observed one plausible sample, sequence 1 on replay and a changed plan. Swagger UI returned 200 and six planning paths. Restarting the backend preserved the revision. Runtime UPDATE and DELETE on planning_history were false. Disposed only the temporary project and its files.
- EXPLAIN ANALYZE on that isolated PostgreSQL with 50000 live cards and one progress row used the deck and progress indexes in a merge left join (20.918 ms). One matching timing sample used review_pace (0.026 ms). Synthetic inserts rolled back. These timings exclude transfer and application work.
- Reviewed cross-account access, retry conflicts, time payloads, stale session protection, deadline equality, bounded histories and rollback. No dependency changes. No new external vulnerability scan, production load test or real learner calibration. Prior NVD limitation remains. SM-2 and FSRS equations are unchanged. Only visibility of the existing FSRS curve changed.

### Implementation checkpoints

- 735d4ba18ce65af02d9493579d96f510fc5b1af9 · test(planning): exercise early grading, capacity and concurrent session delivery. 9 unit/architecture and 22 integration checks passed. Compose 79008e2 healthy, HTTP, Swagger and revision restart verified.

- f8e49ec395fc7e7662220907d3769af210be7172 · test(planning): verify populated upgrades and exact deadline acceptance. 11 unit/architecture and 25 integration checks passed including 009 upgrade, split permissions, boundary and manual study.

- 79008e281cf6780cdef766f9a4e96fd993c13551 · feat(api): expose owned planning preferences, goals and selected sessions. 9 unit/architecture and 7 HTTP/OpenAPI integration checks passed including malformed timing, cross-account and schema references.

- 23de171f7ca0d3f17a6c5c682d7ad8c26d249fd0 · test(planning): compare synthetic workloads and tune the robust window. 13 unit/architecture checks passed including 57 repeated trajectories, grid and four sizes.

- 16f56580cb3c19d2906d303d8adf0ce0f2de824a · feat(planning): recompute committed inputs and bind plan revisions to study sessions. 19 unit/architecture and 23 integration checks passed including rollback, pause and retry.

- 11b1501e5d640072bf935d6e4f7c6f1450562d90 · feat(planning): select deadline-aware tasks and assess soft capacity. 10 unit/architecture checks passed including determinism and shortfall.

- ee35f5e8bc27fb98f31a4912f5de8db5ec9c316a · feat(planning): estimate pace with a bounded median and MAD guarded EWMA. 8 unit/architecture checks passed. Cold start, drift and zero MAD covered.

- 6494698032cfd19efaadb5cca22ca5bc4681adb4 · feat(learning): bind optional validated study time to review receipts. 9 unit/architecture and 21 integration checks passed including concurrent timing replay.

- f57373c6655bf04ca0e6370018d10435f860ab6e · feat(planning): persist versioned goals and settle expired periods. 9 unit/architecture and 20 integration checks passed including concurrent settlement and immutable history.

- 5c980a49a5da970e330fd6ea9fb8ccbb00016aa3 · docs(planning): define adaptive learning architecture and policies. Base 5f772be clean verify passed 54 + 47 after starting Docker. Links passed.

## Historical Iteration 2 handoff

Iteration 2 implementation and final review are complete. Verified code revision `78d85c1ea51b3a371d0d660fbb41e7e098128feb` on `feat/learning` passed `.\mvnw.cmd -o -B clean verify` on JDK 21 with Docker, 54 Surefire and 47 Failsafe tests. No failures, errors or skips. Pre-squash hashes below identify the preserved feature branch. On main, use `git log -1 --format=%H -- PROJECT_STATUS.md` to identify the local handoff. Only the owner publishes.

Review [delivery details](docs/iteration-2.md) and [REST contracts](docs/specifications/README.md). Next, restore the NVD feed for an independent audit and measure production-sized migration and history costs.

## Iteration 2 review

- Compared [36,864 FSRS transitions](docs/specifications/scheduling.md#reference-verification) with py-fsrs 6.3.4. No day mismatches. Reviewed native SM-2 progression, previous ease, lapse and practice policy against the linked original description.
- Fresh isolated Compose reached UP with nine changesets and separate non-superuser roles. Real HTTP registration, login, deck and card creation, grading, retry and statistics succeeded. Verified one observation after 201 and 200. Checked Swagger UI, 39 OpenAPI operations, unauthenticated denial, Redis persistence and effective PostgreSQL grants. The temporary stack was removed.
- The initial PostgreSQL queue plan sorted candidates from 50,000 new cards. A limited due-first plan used the creation index for the remaining slots. This is a local query plan check, not a production latency guarantee.
- OWASP Dependency-Check 13.0.0 could not obtain NVD data. OSV initially reported [GHSA-hjgg-fgrg-v37h](https://github.com/advisories/GHSA-hjgg-fgrg-v37h) against embedded Tomcat 11.0.27. No RewriteValve configuration was found. After the approved patch OSV reported no matching advisories for the 142 Maven runtime entries checked. This excludes images, test tooling and future advisories.

- `78d85c1ea51b3a371d0d660fbb41e7e098128feb` · fix: restrict runtime privileges on migration metadata and review history. 24 migration, learning and architecture checks passed. Fresh Compose completed nine migrations and authenticated HTTP review replay. PostgreSQL denied metadata edits and history updates.

- `bec77a7d3f6c07dd915244d648f03f27a7e22420` · perf: bound due and unseen card selection before queue ordering. 24 HTTP, database and architecture checks passed. Verified ordering with mixed due and new cards.

- `37e03bdabed7da232ca1795d348927fee9bc034b` · test: enforce inbound contracts across all feature packages. All 5 ArchUnit checks passed including the learning domain dependency allowlist.

- `608ace8e2d87ee4f043e88b4f705774e53530a3a` · fix: enforce immutable review evidence and valid projection checkpoints. 21 tests passed across LearningIT, SchemaIT and ArchitectureTest, including direct invalid SQL writes.

- `00685bd0921fcca53c237f3c5a4774029d17f249` · fix: upgrade embedded Tomcat to 11.0.29. 14 context, security, HTTP and architecture tests passed. OSV reported no matches for 142 runtime coordinates after the update. OWASP NVD data remains unavailable.

- `e9f7a9090791865ee8c66ad61908fd77bef38c95` · refactor: derive scheduler discovery and validation from registered strategies. 38 math and architecture checks passed including retention endpoints.

## Learning implementation verification

The following checks predate the final review. Commit `fb4bbeb` includes the previously staged infrastructure changes and HTTP validation fixes.

On JDK 21 with Docker Desktop, `.\mvnw.cmd -o -B clean verify` passed twice. Both the working tree including the eight staged infrastructure paths and a fresh `git archive` export of `dcaacf0` passed 48 Surefire and 43 Failsafe tests with zero failures, errors or skips. Reviewed all 24 test class reports. The full runs covered all seven changesets and representative HTTP workflows through MockMvc. Source inspection found 39 controller operations. Testcontainers provides PostgreSQL and Redis. This does not certify the Compose deployment or the dependency audit.
- `dcaacf09df94d1d43fb33442cc7ee19922a3c27d` · test: verify review authorization order and generated learning contracts. 2 application tests, 4 architecture checks and 2 OpenAPI integration tests passed.
- `9e3e3ede20a7c3e855a3bf9d34cf0da742e94974` · fix: bound learning lock waits and translate PostgreSQL contention. 6 architecture and API error tests and 12 PostgreSQL learning scenarios passed. Confirmed safe retry after SQLSTATE 55P03.
- `5fa32cf1a510d6d8ca9d223a35f78239cdafd45b` · feat: report private review history and observed learning statistics. ArchitectureTest, HttpWorkflowIT and LearningIT passed (17 tests).
- `e5c31a387be01865e991a2e378b0792671b6c2fb` · feat: grade attempts atomically with durable replay and controlled relearning. 4 architecture rules and 15 integration scenarios passed across LearningIT, SchemaIT, HttpWorkflowIT and OpenApiIT.
- `192317ce037c01c4c3a6e7a9f1df7b29d9c3f11d` · feat: persist bounded deck study sessions and validate live offers. ArchitectureTest, SchemaIT and LearningIT passed (9 tests) after replacing the JSONB operator parsed as a placeholder with jsonb_exists_all.
- `38210f02c77c22d8755b05920bdb0f843f2a6065` · feat: expose algorithm catalogue and versioned deck settings. 13 scheduler and architecture tests and 7 HTTP and schema tests passed.
- `0532ffe27ce9d61d199c517f742ed8a995044f76` · feat: schedule parallel SM-2 and FSRS projections by versioned strategy. 33 domain and architecture tests passed.
- `1498a2fbb1a0f9b301f2f4a9caef0ccc7edc7323` · feat: manage owned decks and scope flashcard creation and listing. ArchitectureTest, FlashcardIT, SchemaIT, HttpWorkflowIT and OpenApiIT passed (15 tests).
- `7ab7b4a4e4fff6601275f64e9e5163c48c097a77` · feat: migrate existing flashcards into subject default decks. ArchitectureTest, SchemaIT, SubjectIT and FlashcardIT passed (12 tests).
- `1876e779b52643828977deaba54d63e8e6da13b1` · fix: retain the OpenAPI problem schema and isolate Swagger UI security headers. ArchitectureTest, OpenApiIT and SecurityIT passed (8 tests).

- Initial mathematical implementation `1188393ff98b28c64b159e1200c7896f80d3d414`. All 24 focused tests passed with `.\mvnw.cmd -o -B "-Dtest=Sm2Test,Fsrs6Test,ArchitectureTest" test`. This includes nine SM-2 tests. Checked 309 internal file links.
- Docker Desktop was initially stopped. After startup, `.\mvnw.cmd -o -B verify` in the working tree passed 37 Surefire tests and 24 of 25 Failsafe tests. Only the pre-existing staged OpenApiIT failed on the missing ProblemDetail schema. No skips. This predates the approved repair.
- A temporary export of the preceding revision plus the SM-2 patch passed `.\mvnw.cmd -o -B clean verify` with PostgreSQL and Redis (37 Surefire and 24 Failsafe). Reproduce by exporting the verified implementation with git archive into an empty directory and running that command with Docker active. No learning database behavior was exercised. Next, confirm the L0 choices and rehearse migration against populated subjects.

- `e8d88a5101269252924170c8b3144456919b4230` passed compilation and all 15 tests with `.\mvnw.cmd -o -B "-Dtest=Fsrs6Test,ArchitectureTest" test` on Java 21. No skips. The numerical fixtures use direct power expressions calculated independently of the Java implementation. The upstream Python runtime was not executed. The 15 paths staged at that time retained their original index hashes. Seven were subsequently approved for the OpenAPI fix.

## Learning design verification

The latest verified design commit is `dceb9a45fc923dabd7b3a23611fe439ee7e2d606`. Identify the handoff itself with `git log -1 --format=%H -- PROJECT_STATUS.md`.

- The offline Maven selection recorded below passed 16 tests including four ArchUnit checks. Compilation was up to date. This is baseline evidence only. No learning implementation, migration, forecast or scheduler was executed.
- Checked 304 internal links across 36 Markdown files, the 11-record ADR index and the seven-decision map. Reviewed the retry example, recalculated the FSRS example and checked the Europe/Warsaw deadline boundary. Full container verification was not repeated for this documentation revision.
- Open design risks include cascades erasing history, cross-deck access, duplicate queue advances, unsupported short-step behavior and biased predictions. See the backlog above for next steps.

## Iteration 1 verification

Historical results before the Learning implementation follow. The Springdoc failure was resolved at `1876e77`.

- Exported committed revision `3beda59c2705d09c5c5fd788814f52e83535da2a` to an isolated directory and ran `.\mvnw.cmd -o -B clean verify` on JDK 21 with Docker and Testcontainers. All 41 tests passed (17 Surefire, 24 Failsafe). There were no skips.
- In the original checkout, `.\mvnw.cmd -o -B verify` passed 17 Surefire and 24 of 25 Failsafe tests. One failure, no errors or skips. `OpenApiIT` line 29 could not find `$.components.schemas.ProblemDetail`. The staged Springdoc work and this extra test are absent from the committed baseline.
- `docker compose --env-file .env.example config --quiet` passed. This checks the template only. The previous dependency audit had no usable NVD data. Runtime validation and the audit are still open. Iteration 1 acceptance remains incomplete.
- The original checkout had 15 staged paths. Eight infrastructure changes remained staged until fb4bbeb. See the [checkout guide](README.md#check-your-checkout).

## Historical checks before the deck revision

- `.\mvnw.cmd -o -B '-Dtest=ArchitectureTest,CredentialsTest,NoteContentTest,BoundaryValidationTest,ApiErrorsTest,JwtKeyConfigurationTest' test` passed all 16 selected checks. The four ArchUnit tests cover existing packages only.
- Compared SM-2 progression and FSRS-6 examples against the references in the [numerical specification](docs/specifications/scheduling.md). No learning code, migrations or tests exist yet.
- `.\mvnw.cmd -o -B '-Dtest=ArchitectureTest,BoundaryValidationTest' '-Dit.test=SchemaIT,SubjectIT,FlashcardIT' verify` passed 6 Surefire and 7 Failsafe checks for the existing architecture, validation, schema, subject and flashcard features. The original proposed routes and sample receipt are superseded.

- Final handoff checks resolved 271 internal links across 32 Markdown files. The focused `ArchitectureTest` run passed all 4 checks again.

## Outstanding Iteration 1 issues

- Repeat the NVD dependency audit with usable data. See [acceptance criteria](docs/roadmap.md#open-iteration-1-acceptance-work). Run full verification on the intended integrated revision after any repair.

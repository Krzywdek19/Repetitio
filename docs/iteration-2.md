# Iteration 2 — Learning and spaced repetition

**Decision requested · Proposed backend scope · No implementation yet**

The owner must accept or amend this plan before any application code, schema, dependencies or tests change. The [project status](../PROJECT_STATUS.md) distinguishes the committed Iteration 1 baseline from work still staged locally. Account access, private subjects, notes and flashcards already exist. Learning is a proposed fifth business feature.

## Approval checklist

| Decision | Recommendation | Consequence |
| --- | --- | --- |
| Study set | One owned subject is one set. | No separate deck CRUD, shared cards or overlapping membership. [ADR 0006](adr/0006-learning-boundary.md) |
| Rating and scheduling | Four grades, SM-2 by default, optional FSRS-6 with configurable target, daily scheduling. | An incorrect answer returns no earlier than the next day. No same-session repetition. [Worked examples](specifications/scheduling.md) |
| Switching | Keep two versioned states, one active due date and the complete observation history. | Switching takes effect on the next answer. Unfinished sessions with old settings are superseded. [ADR 0007](adr/0007-scheduling-strategies.md) |
| Sessions | Snapshot up to 50 cards for up to 24 hours, due before new, grade once per item. | Overlapping sessions are allowed. A stale next item requires a fresh session. [Session specification](specifications/learning.md#queue-and-session-lifecycle) |
| Consistency | PostgreSQL transaction, short write lock per subject and unique review address. | Safe response replay. Within one subject, writes serialize. [ADR 0008](adr/0008-review-consistency.md) |
| Retention | Remove progress when a card is deleted. Keep historical IDs, grades and timestamps without card text until subject deletion. | Lifetime review counts include deleted cards. Deleting the subject erases its learning history. |
| Baseline | Address the staged OpenAPI failure as a separately authorized Iteration 1 repair before integrating generated API documentation. | Keep that work separate from learning commits. Existing staged files remain untouched by the proposal. |

[Ten proposed operations](specifications/learning.md#proposed-http-contract) cover discovery, settings, queue, sessions, reviews, history and statistics. The [roadmap](roadmap.md) tracks the later algorithm comparison interface. No frontend, RAG, generated material, model training, reminders or background workers are included.

## Proposed domain

- **Study set** is a view of one subject and its cards. The owner is derived through `subjects.user_id`. A learner has one schedule per card because a card belongs to one private subject. Sharing would require a new learner dimension and migration.
- **Learning settings** select a registered strategy revision and allowed inputs. Their optimistic version is independent of `Subject.version`, so renaming a subject leaves scheduling untouched.
- **Study session** fixes a bounded ordered list of observations to collect. A **session item** remembers which version of a live card and of its progress the learner may grade. The [session rules](specifications/learning.md#queue-and-session-lifecycle) define active, completed and invalidated states.
- **Card progress** owns the last observation time, next due time and monotonic review count. Missing progress means new, represented by expected version zero. The first accepted review creates version one.
- **Algorithm state** is a typed value per strategy revision. SM-2 keeps streak, ease hundredths and interval. FSRS stores difficulty and stability. Retention is an input to interval selection. It is not a third memory variable.
- **Review** is an immutable observation and response receipt. A review links a session item, grade and server time to the decision made under the effective settings. Statistics are derived queries.

```mermaid
erDiagram
    SUBJECTS ||--o| LEARNING_SETTINGS : configures
    SUBJECTS ||--o{ STUDY_SESSIONS : scopes
    STUDY_SESSIONS ||--|{ STUDY_SESSION_ITEMS : contains
    FLASHCARDS o|--o{ STUDY_SESSION_ITEMS : supplies
    STUDY_SESSION_ITEMS ||--o| LEARNING_REVIEWS : records
    FLASHCARDS ||--o| CARD_PROGRESS : schedules
    CARD_PROGRESS ||--|{ SCHEDULER_STATES : maintains
```

## Proposed boundaries

Place `learning` under `pl.exceptionhandled.repetitio`. Retain the [current dependency direction](architecture.md#dependency-rules). The names below describe responsibilities rather than a requirement for an interface per class.

| Boundary | Responsibility |
| --- | --- |
| `learning.domain` | Ratings, state transitions and pure scheduling strategies. Typed inputs and output values. No clock reads, Spring, JPA, JSON or HTTP. |
| `learning.application` | Resolve a registered strategy and validate settings, enforce ownership and session rules, coordinate transactions and capture one instant from the injected UTC `Clock` after obtaining the required locks. |
| `learning.adapter.in.web` | Convert verified identity and explicit request DTOs to use cases. Map domain errors through the existing problem handlers. Keep the existing bearer-only resource policy. |
| `learning.application.port.out` | Express owned queue reads, persistence and locking requirements, historical queries and aggregate counts. No Spring Data types in signatures. |
| `learning.adapter.out.persistence` | Implement ports through PostgreSQL, JPA and parameterized SQL for joins, batched reads and locking. Validate state shape and revision during serialization and reload. |
| Other modules | Consume `SubjectAccess.requireOwned` and a small new `flashcard.application.port.in` contract for scoped card content, version reads and a transactional lock for grading. No import of a foreign entity, repository or service. No reverse dependency. |

A pure strategy computes a state transition. The service chooses the active result and coordinates persistence. Keeping these responsibilities separate allows testing the math without a server and testing transaction behavior without conflating it with a particular formula. A single conditional inside a controller would mix these decisions. A plugin loader or remote scheduler adds no value for two built-in strategies.

The queue adapter needs a narrow read-only join of `subjects` and `flashcards` with progress to find unreviewed and due IDs in SQL. Scope the query by authenticated user and subject. Use separate ordered, limited branches for due and new cards. Fetch at most the requested limit, avoid loading an entire collection and never issue one content query per queued item. This shared-schema dependency requires SQL review beyond ArchUnit. Other modules never write learning tables directly.

## Proposed Liquibase changes

Use new ordered SQL changesets after [003](../src/main/resources/db/changelog/db.changelog-master.yaml). The numbers below assume the existing master remains unchanged. Confirm the next available identifiers at implementation. All IDs are UUIDs, timestamps are UTC `TIMESTAMPTZ` and optimistic versions are nonnegative `BIGINT` values. No existing card requires a progress backfill.

| Change | Proposed tables and constraints |
| --- | --- |
| 004 · Settings | `learning_settings` with `subject_id` as PK and FK to subjects. Store algorithm ID, implementation version, nullable retention and settings version. Constrain allowed combinations and retention precision. Missing rows use read-only defaults. |
| 005 · Progress | `card_progress` keyed by `(subject_id, flashcard_id)`. Reference existing `flashcards(id, subject_id)` in matching column order. Store review count, optimistic version, last review, next due and the revision that chose it. Require a positive count and due after last review. Index `(subject_id, due_at, flashcard_id)`. |
| 005 · Projections | `scheduler_states` references progress, with one row per card, algorithm ID and implementation version. Store a separate schema version, source progress version and checked JSONB object. Require consistent progress versions before applying another observation. Validate finite typed values at the boundary. |
| 006 · Sessions | `study_sessions` keyed by `(subject_id, session_id)`, FK to subjects, normalized opening request, effective settings snapshot, creation time, expiry and optional completion time. `study_session_items` references this composite key. Require unique position and unique captured card ID within a session. Store kind and expected versions. |
| 006 · Card reference | Keep an immutable captured ID and a nullable live ID constrained to match while present. Enforce `(live_flashcard_id, subject_id)` against the existing composite flashcard key. On deletion clear only the live ID using [PostgreSQL's column-specific SET NULL](https://www.postgresql.org/docs/17/ddl-constraints.html#DDL-CONSTRAINTS-FK). Never accept an item for grading without a current owned card. Index the live FK. |
| 007 · Receipts | `learning_reviews` with review UUID, unique item FK `(subject_id, session_id, captured_flashcard_id)`, rating, observed time, applied policy snapshot, interval, due date and resulting progress version. Require a valid grade, positive bounded interval and a unique progress version per subject and card. Index subject history and per-card history by descending time and review ID. |

Cascade from the subject through settings and sessions to items and receipts. Cascade from a deleted card through its progress to algorithm states. Preserve item identity for replay while its subject exists. Validate the mixed cascade and nulling paths against PostgreSQL. Consider the index `flashcards(subject_id, created_at, id)` for the new-card ordering and check query plans with a populated fixture. Never change previously applied migrations. Test upgrades from an Iteration 1 database as well as an empty database. After writes begin, prefer a forward correction over dropping review data.

## One accepted answer

1. Derive the user from the JWT, check the owned subject, lock the settings row and resolve the owned session and item. Follow the [lock and replay protocol](adr/0008-review-consistency.md). Identical retries return the stored result before checking current eligibility.
2. Lock the target card and progress, capture server time at database precision and verify the snapshot, turn, settings and expiry. Reject a stale observation. Never trust a client-supplied time, owner, interval or computed state.
3. Compute both transitions from the same observation. Save progress and both states, insert one receipt and mark completion if appropriate in one transaction. Return success only after commit. A unique conflict must not partially persist state.
4. Calculate history and statistics from committed rows under an owner-scoped consistent read. A failed operation has no statistical effect. Test failure after progress is written and before receipt insertion.

**Example across a switch.** On January 1 at 10:00 UTC a learner rates a new card GOOD under SM-2. It is due January 2 at 10:00. Switching to FSRS at noon keeps that due date. On January 2 the scheduler uses the stored FSRS projection and the actual one-day delay. The original SM-2 receipt still shows the one-day interval. Switching never creates a synthetic review.

## Implementation stages after approval

Each row describes a reviewable unit or a small series of atomic commits. Pair each behavior with tests. Recheck the index before staging. Update affected documents, backlog and project status after every verified step. Keep proposals marked until corresponding behavior exists.

| Stage | Deliverable | Verification before the next stage |
| --- | --- | --- |
| L0 | Agree on the baseline and decisions above. Isolate remaining Iteration 1 work. | Record the chosen revision, existing failures and ownership of the OpenAPI fix. Never include unrelated staged changes. |
| L1 | Introduce the learning domain, shared rating scale and SM-2 strategy. | Exact first grades, streaks, lapse, floors, rounding and bounds. Extend the ArchUnit cycle selection and both feature lists for `learning`. |
| L2 | Add FSRS-6, versioned registry and immutable descriptors. | Pinned reference vectors, deterministic replay, edge inputs, duplicate keys and unsupported versions. Check absence of infrastructure dependencies in scheduling math. |
| L3 | Introduce settings migration, catalogue and settings API. | Empty and upgraded databases, invalid values, default reads, cross-account isolation and concurrent updates. Update `SchemaIT` counts per changeset. |
| L4 | Add progress and state storage, flashcard read contract and queue. | Round-trip both formats, owner filtering, due boundary, ordering, limits, stale versions and real query plans. |
| L5 | Add session migration, snapshot creation, resume and completion. | Empty set, duplicate session UUID, conflicting retry, deterministic expiry, bounded reads, edits and deletion. |
| L6 | Add review storage and transactional grading. | Duplicate responses, two-session races, first-write contention, rollback, replay after switch, changed target, stale grades and deletion integrity. |
| L7 | Add paginated history and aggregate statistics. | Count each receipt once, verify UTC midnight, no-history rate, mixed algorithms, deleted cards and private filters. |
| L8 | Complete the API and release checks. | Check generated schemas if Springdoc is integrated. Exercise both algorithms through HTTP, switching and negative paths. Run the full Maven lifecycle, inspect skips, validate migrations and update documentation. |

Use [the existing testing strategy](testing-strategy.md). Run fixed-clock unit tests without a container. Use coordinated requests and fresh transactions for concurrency assertions with real PostgreSQL and Redis. Check 401, 404, 409 and validation responses with two accounts. No new runtime dependency is assumed. The numerical reference is a test oracle only.

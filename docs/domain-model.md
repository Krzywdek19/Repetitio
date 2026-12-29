# Domain model

## Implemented model

See the [learning model](#learning-model) for the session, attempt and projection invariants.

An account is the owner. A subject is the ownership boundary for learning materials. A note is a structured document. A flashcard is an independent question and answer. A source link records provenance. A refresh session groups the successive credentials issued by one login.

```mermaid
erDiagram
    USERS ||--o{ SUBJECTS : owns
    SUBJECTS ||--o{ NOTES : contains
    SUBJECTS ||--|{ DECKS : organizes
    DECKS ||--o{ FLASHCARDS : contains
    NOTES ||--o{ FLASHCARD_SOURCES : referenced_by
    FLASHCARDS ||--o{ FLASHCARD_SOURCES : cites
    USERS ||--o{ REFRESH_SESSIONS : starts
    REFRESH_SESSIONS ||--o{ REFRESH_TOKENS : groups
```

## Identity and storage

| Domain term | PostgreSQL representation | Invariant |
| --- | --- | --- |
| `Account` | `users` | UUID primary key. Email is normalized and unique. Only a password hash is persisted. |
| `Subject` | `subjects.user_id → users.id` | Exactly one owner. Names need not be unique. |
| `Note` and `NoteContent` | `notes.subject_id → subjects.id` | One subject, a title, a JSONB object and derived `search_text`. The [note contract](specifications/notes.md) defines the document grammar. |
| `Deck` | `decks.subject_id → subjects.id` | One default per subject and any number of additional decks. |
| `Flashcard` | `(deck_id, subject_id) → decks(id, subject_id)` | Immutable membership. The card stores its own text independently of every source. |
| Source link | `flashcard_sources` | Primary key `(flashcard_id, note_id)`. Both composite foreign keys include the same `subject_id`. |
| `RefreshSession` | `refresh_sessions.user_id → users.id` | Immutable expiry later than creation. A non-null `revoked_at` ends refresh access. |
| Refresh credential | `refresh_tokens.session_id → refresh_sessions.id` | The digest is the primary key. `consumed_at` distinguishes used credentials from unused ones. See [security](security.md). |

Business IDs are UUIDs. The link table and refresh digest use the keys shown above. Time is represented by Java `Instant` and PostgreSQL `TIMESTAMPTZ`. Accounts, notes, subjects and cards have creation and update timestamps. Decks, subjects, notes and flashcards start at version zero. The [HTTP conventions](specifications/README.md) define how clients submit versions.

## Changes and their consequences

| Action | Result |
| --- | --- |
| Edit a note within its subject | Replace the document and derived text. Preserve existing source links and card wording. |
| Move a note to another owned subject | Delete its source links and change its subject in one transaction. Cards stay in the original subject. |
| Delete a note | Cascade to links for this note. Cards and their other sources survive. |
| Replace a card's sources | Validate every member of the new set. The previous set is replaced, including when the new set is empty. |
| Edit a card | Preserve progress and accepted history. An incremented version invalidates old offers. |
| Delete a flashcard | Remove sources and the active projection. Retain the card UUID and versions in historical items and receipts without content. |
| Delete a deck | Only empty non-default decks without history. Any unfinished sessions on a deleted deck disappear. |
| Delete a subject | Block when any deck has accepted reviews or planning history. Otherwise cascade to decks, sessions, notes, cards and links. Other subjects survive. |
| Delete a user row | Review evidence blocks cascading deletion. Otherwise the database cascades to owned subjects and refresh sessions, then their children. There is no account deletion endpoint. |

Unlinking caused by a note move or deletion changes junction rows without updating the card row or its version. A card version therefore cannot establish that all previously observed source IDs still exist. The server rechecks submitted sources on every card write.

## Where the rules live

- [001 — Accounts](../backend/src/main/resources/db/changelog/changes/001-accounts.sql) enforces lowercase, trimmed, unique email. [Credentials](../backend/src/main/java/pl/exceptionhandled/repetitio/auth/domain/Credentials.java) normalizes input in Java.
- [002 — Learning materials](../backend/src/main/resources/db/changelog/changes/002-learning-materials.sql) defines non-null relationships, nonnegative versions, composite keys, cascades and indexes for owner and subject lookups. The [source decision](adr/0002-source-integrity.md) explains why application and database checks coexist.
- [003 — Refresh history](../backend/src/main/resources/db/changelog/changes/003-refresh-sessions.sql) indexes account and expiry lookups on sessions and session lookup on token rows. Rotation behavior is covered by [ADR 0003](adr/0003-session-lifecycle.md).

## Learning model

User → Subject → Deck → Flashcard. One user owns the subject. Each subject can organize multiple independent decks. Each deck belongs to one subject and each flashcard to exactly one deck. Notes remain in their subject. A source must still belong to the card's subject. Shared cards, overlapping membership and transferable progress are separate future decisions.

```mermaid
erDiagram
    USERS ||--o{ SUBJECTS : owns
    SUBJECTS ||--o{ DECKS : organizes
    DECKS ||--o{ FLASHCARDS : contains
    DECKS ||--o{ STUDY_SESSIONS : scopes
    STUDY_SESSIONS ||--o{ SESSION_ITEMS : offers
    SESSION_ITEMS ||--o| ACCEPTED_ATTEMPTS : records
    DECKS ||--o| LEARNING_SETTINGS : overrides
    FLASHCARDS ||--o| LEARNING_PROGRESS : accumulates
```

A deck owns its algorithm choice, learning settings, progress, history, sessions, and statistics. One card can recur in several queue items. A study session is independent of authentication sessions. Each accepted attempt is an immutable observation. Per-card progress tracks current scheduling results. Each algorithm projection tracks its own memory variables and consumed sequence. See [attempt identity](adr/0008-review-consistency.md) and [versioning](adr/0007-scheduling-strategies.md).

An optional active target date and daily time preference belong to the deck. A historical goal period records the target, revisions, zone and cutoff. A planning decision preserves both the baseline and effective schedule. [Planning](specifications/planning.md) uses one immutable deck history (010), nullable evidence on accepted attempts (011) and session selection context (012). Neither an expired target nor a pause deletes these records.

## Transition from subject-owned cards

[004](../backend/src/main/resources/db/changelog/changes/004-decks.sql) runs under a write lock in one PostgreSQL transaction. Schedule a maintenance window and take a backup first. It creates a default deck even for empty subjects, backfills only deck_id and makes the column mandatory. Composite keys enforce deck membership and keep source links within the same subject. Card IDs, content, timestamps, optimistic versions and note links survive. Triggers provision future defaults and handle old inserts that omit deck_id. A failed migration rolls back atomically. Reconcile card and link counts by subject before resuming writes. Large installations should rehearse the lock and WAL cost first.

- [005](../backend/src/main/resources/db/changelog/changes/005-learning-settings.sql) stores overrides. Absence means version zero with SM-2. A change increments only the selected deck's settings version.
- [006](../backend/src/main/resources/db/changelog/changes/006-study-sessions.sql) stores the session snapshot, queue and live card progress. Absence of progress means unseen. One shared sequence versions both JSONB states atomically. SM-2 also has a daily anchor distinct from the last actual answer. No practice-only daily increment is inferred.
- [007](../backend/src/main/resources/db/changelog/changes/007-accepted-reviews.sql) binds attempts and retry keys uniquely within a deck. Item and review references agree on session, deck, attempt and card. A failed attempt can have at most one successor. Evidence references stable IDs independently of live content. The history foreign key blocks deletion of a reviewed deck, including through its parent.
- [008](../backend/src/main/resources/db/changelog/changes/008-learning-integrity.sql) requires an accepted review at each live checkpoint and mutual links between a failed attempt and its practice item. It validates memory types and bounds and blocks UPDATE and DELETE on accepted reviews. Existing inconsistent rows cause the migration to fail. Investigate the original evidence before repairing them.

Transfers, shared cards and ownership changes have no API. Editing a card preserves its identity even when the learner changes the meaning. To start over with unrelated content, create another card.

## Planning deployment

010 creates the immutable history chain. Even a settings-only revision protects the parent deck and subject from deletion. 011 adds nullable timing and a partial index. 012 stores a bounded JSON selection once per planned session and a nullable preference reference per accepted review. Old reviews remain unmeasured with no inferred goal. The trigger reads the latest revision through the primary key. Revoke modification rights on history when separating existing roles. Verify the runtime can read and insert history and cannot update or delete it.

Schedule a backup and write maintenance window. ALTER TABLE, foreign key validation, checks and ordinary index builds can block writers and scan existing history. New evidence and revisions grow with accepted attempts and explicit edits. Preview reads add no rows. Measure WAL, lock time and retention needs on representative copies. Restore backups only through an approved recovery procedure.

Migration 013 validates planned revision and slot counts, blocks selection rewrites and protects the first start timestamp. The application inserts the selection with the session. Stop older writers before migrating because their two-step selection update will be rejected. Allow a validation scan of study_sessions. Completion and normal item consumption remain supported.

# Domain model

## Implemented model

The existing schema is described first. The [planned model](#planned-learning-model) has no migration yet.

An account is the owner. A subject is the ownership boundary for learning materials. A note is a structured document. A flashcard is an independent question and answer. A source link records provenance. A refresh session groups the successive credentials issued by one login.

```mermaid
erDiagram
    USERS ||--o{ SUBJECTS : owns
    SUBJECTS ||--o{ NOTES : contains
    SUBJECTS ||--o{ FLASHCARDS : contains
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
| `Flashcard` | `flashcards.subject_id → subjects.id` | One subject. The card stores its own text independently of every source. |
| Source link | `flashcard_sources` | Primary key `(flashcard_id, note_id)`. Both composite foreign keys include the same `subject_id`. |
| `RefreshSession` | `refresh_sessions.user_id → users.id` | Immutable expiry later than creation. A non-null `revoked_at` ends refresh access. |
| Refresh credential | `refresh_tokens.session_id → refresh_sessions.id` | The digest is the primary key. `consumed_at` distinguishes used credentials from unused ones. See [security](security.md). |

Business IDs are UUIDs. The link table and refresh digest use the keys shown above. Time is represented by Java `Instant` and PostgreSQL `TIMESTAMPTZ`. Accounts and editable resources have creation and update timestamps. Subjects, notes and flashcards start at version zero. The [HTTP conventions](specifications/README.md) define how clients submit versions.

## Changes and their consequences

| Action | Result |
| --- | --- |
| Edit a note within its subject | Replace the document and derived text. Preserve existing source links and card wording. |
| Move a note to another owned subject | Delete its source links and change its subject in one transaction. Cards stay in the original subject. |
| Delete a note | Cascade to links for this note. Cards and their other sources survive. |
| Replace a card's sources | Validate every member of the new set. The previous set is replaced, including when the new set is empty. |
| Delete a flashcard | Cascade to that card's links. Notes survive. |
| Delete a subject | Cascade to its notes, cards and their links. Other subjects survive. |
| Delete a user row | Database cascades to owned subjects and refresh sessions, then their children. There is no account deletion endpoint. |

Unlinking caused by a note move or deletion changes junction rows without updating the card row or its version. A card version therefore cannot establish that all previously observed source IDs still exist. The server rechecks submitted sources on every card write.

## Where the rules live

- [001 — Accounts](../src/main/resources/db/changelog/changes/001-accounts.sql) enforces lowercase, trimmed, unique email. [Credentials](../src/main/java/pl/exceptionhandled/repetitio/auth/domain/Credentials.java) normalizes input in Java.
- [002 — Learning materials](../src/main/resources/db/changelog/changes/002-learning-materials.sql) defines non-null relationships, nonnegative versions, composite keys, cascades and indexes for owner and subject lookups. The [source decision](adr/0002-source-integrity.md) explains why application and database checks coexist.
- [003 — Refresh history](../src/main/resources/db/changelog/changes/003-refresh-sessions.sql) indexes account and expiry lookups on sessions and session lookup on token rows. Rotation behavior is covered by [ADR 0003](adr/0003-session-lifecycle.md).

## Planned learning model

**Approved hierarchy, pending implementation.** User → Subject → Deck → Flashcard. One user owns the subject. Each subject can organize multiple independent decks. Each deck belongs to one subject and each flashcard to exactly one deck. Notes remain in their subject. A source must still belong to the card's subject. Shared cards, overlapping membership and transferable progress are separate future decisions.

```mermaid
erDiagram
    USERS ||--o{ SUBJECTS : owns
    SUBJECTS ||--o{ DECKS : organizes
    DECKS ||--o{ FLASHCARDS : contains
    DECKS ||--o{ STUDY_SESSIONS : scopes
    STUDY_SESSIONS ||--o{ SESSION_ITEMS : offers
    SESSION_ITEMS ||--o| ACCEPTED_ATTEMPTS : records
    DECKS ||--o{ GOAL_PERIODS : retains
```

A deck owns its algorithm choice, learning settings, progress, history, sessions, statistics and workload preferences. One card can recur in several queue items. A study session is independent of authentication sessions. Each accepted attempt is an immutable observation. Per-card progress tracks current scheduling results. Each algorithm projection tracks its own memory variables and consumed sequence. See [attempt identity](adr/0008-review-consistency.md) and [versioning](adr/0007-scheduling-strategies.md).

Later, an optional active target date and daily time preference belong to the deck. A historical goal period records the target, revisions, zone and outcome evidence. A planning decision preserves both the baseline and effective schedule. Neither an expired target nor a pause deletes these records.

## Transition from subject-owned cards

**Proposed migration only.** The current [learning-material schema](../src/main/resources/db/changelog/changes/002-learning-materials.sql) ties cards and sources to subjects. Preserve these relationships during a staged rollout.

1. Add decks owned through the subject and a nullable card membership. Create one default deck per populated subject, using a unique subject-scoped default marker so retries reuse it. Decide how empty subjects should acquire their first deck.
2. Keep legacy creates consistent during backfill by resolving the default deck or by scheduling a write pause. Backfill in bounded batches by existing subject, leaving card UUIDs, content, timestamps, optimistic versions, note IDs and source rows intact.
3. Reconcile card and link counts by owner and subject. Check for null memberships, duplicate defaults, cross-subject assignments and source mismatches. Rehearse interrupted upgrades and old-client writes. Existing cards have no recorded reviews and start unseen.
4. Enforce one non-null deck per card and a composite deck/subject reference. Retain the card/subject key used by source links until a separately verified redesign. Cut over clients only after a compatibility decision. Keep a forward repair path that preserves newly written study records.

## Lifecycle constraints for future work

| Event | Consequence and open decision |
| --- | --- |
| Card edit | Reject stale offers. Preserve accepted history. Decide whether substantial edits warrant a separately recorded memory reset. |
| Card removal | Stop offering the card. Protect prior attempts from accidental cascades. Decide between archival and a minimal historical identifier under a retention policy. |
| Deck or subject removal | Stop study access for affected decks, including concurrent sessions. Existing subject deletion cascades to cards today. Before rollout define archival, privacy erasure and retention rules for learning records and goals. Do not silently extend current cascades. |
| Ownership change | No transfer workflow exists. Deny implicit transfer of private learning data. Recheck authorization on every read, write and receipt replay. Decide historical attribution before permitting transfer. |
| Card movement | No cross-deck progress policy is approved. Block implicit moves. Any future move must handle pending offers, card versions, ownership, historical attribution and same-subject source integrity transactionally. |

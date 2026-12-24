# Domain model

This page describes the implemented schema. The separate [proposed learning model](iteration-2.md#proposed-domain) includes a study session distinct from an authentication session. Its [planned changesets](iteration-2.md#proposed-liquibase-changes) have not been applied.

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

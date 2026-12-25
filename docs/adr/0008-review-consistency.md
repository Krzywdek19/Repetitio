# ADR 0008 — Controlled relearning and durable attempts

**Status** · Implemented in Iteration 2

## Context and revision

The draft at `6ea695e` used session and card as the unique review address. It blocked legitimate retries of forgotten material. A lost HTTP response and a second learning attempt have different meanings.

## Decision and rationale

Keep five identities distinct. The session identifies a run in one deck. The card identifies content. The session item identifies one queue occurrence. The attempt identifies one actual answer opportunity. The request retry key identifies repeated delivery of the same command. An accepted AGAIN within session bounds queues a later item for the same card with a new attempt. Preserve every accepted attempt. Follow the [queue constraints](../specifications/learning.md#queue-and-session-lifecycle).

PostgreSQL is authoritative. Check ownership before replaying a receipt. A duplicate cannot advance either projection, the queue, progress or statistics twice. A new attempt must pass current eligibility and version checks. A conflicting reuse fails. A JVM lock or a transient cache alone cannot coordinate first writes and durable replay.

## Transaction

1. Verify the authenticated deck and session. Serialize short learning writes on a stable deck row, including when a card has no progress. The deck lock serializes all session and item updates. Read the session and item under it, then lock the live card and existing progress. Recheck ownership under lock. Independent decks must not share a subject-wide write lock.
2. Resolve retry key and attempt before time or version rejection. Require a matching canonical command and owned scope. Return the committed receipt for identical delivery even after the queue moved. Reject conflicting bindings. Enforce unique attempt and retry bindings in the database.
3. For an unseen attempt verify open session, offered item, not-before time, card, settings and expected progress versions. Two sessions may offer the same card. The first accepted write advances progress, making the competing observation stale even if the scheduler state stayed unchanged.
4. Assign server time and sequence once. Append the attempt, apply both projection rules, update due information and progress, consume the item, enqueue any successor and save the receipt atomically. Derive counts from accepted records or update aggregates in the same transaction. Return success only after commit.

## Consequences

A failure rolls back the queue and all learning writes. Exercise concurrent duplicates, competing keys, independent decks, settings races, deletion, clock boundaries and failure before commit in PostgreSQL. Bound lock waits. A settings change supersedes unfinished sessions by version comparison. A deck row lock reduces write parallelism within that deck, but avoids a separate lock record for unseen cards. Migration 008 adds mutual foreign keys for practice links and a review reference for live checkpoints. The database refuses to rewrite or delete an accepted observation. A future erasure workflow must address these constraints explicitly. See [storage and retention](../domain-model.md#transition-from-subject-owned-cards).

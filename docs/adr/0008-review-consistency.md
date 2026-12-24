# ADR 0008 — One durable result per study item

**Status** · Proposed for Iteration 2, awaiting owner approval

## Context

A learner can retry a request after a timeout, use two devices or change settings during study. A card may be new, so there may be no progress row to lock. A retry must not advance memory or inflate statistics twice.

## Decision proposed

Use PostgreSQL as the authority for study state and receipts. Limit a session to a fixed ordered snapshot of unique cards. Accept one rating per session item. The owned subject, client session UUID and card UUID identify the review. The normalized rating is the entire command payload. Enforce uniqueness in the database.

Serialize learning writes within one subject by locking its settings row. Create the default row safely on the first write using an insert that tolerates a unique conflict. Validate ownership before materializing it. Lock settings, then session, then the live card, then progress in that order. Recheck ownership and versions inside the transaction. Acquire the live card lock via the flashcard contract. Keep locks short and use bounded timeouts.

Check for an existing result after verifying access and acquiring the subject lock, before checking expiry, completion or a stale version. Return the original receipt for the same rating. Reject a different rating for the same item. A different session that captured an older progress version must reload. The settings lock also covers the first-ever rating. No JVM lock or Redis key can arbitrate this transaction.

Write one review, both algorithm projections and the new progress in a single transaction. Derive session completion and statistics from accepted records. If any step fails, roll back everything. A retry after rollback can execute normally. Do not retry blindly on lock timeout.

## Alternatives and consequences

An optimistic update alone cannot protect an absent row or reconstruct a response lost after commit. A separate temporary idempotency cache risks disagreement with PostgreSQL. The chosen design keeps receipts as long as their subject exists and allows concurrency across subjects. It serializes writes within a subject, a deliberate trade-off for a private single-owner set. Revisit this choice if sharing or measured contention changes the workload.

This contract assumes a card appears once in a session. In-session retries for relearning would need an attempt or item identifier. Test races against settings changes, deletion and card edits on real PostgreSQL, including lost responses and rollback.

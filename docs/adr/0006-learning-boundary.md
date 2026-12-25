# ADR 0006 — Independent decks within subjects

**Status** · Accepted direction, pending implementation in Iteration 2

## Context and revision

The draft at `6ea695e` treated a subject as the study set to avoid a membership migration. That would give Vocabulary and Grammar in one subject the same settings. The approved product requires independent learning.

## Decision and rationale

Use User → Subject → Deck → Flashcard. A subject organizes multiple decks. Each card belongs to exactly one deck. Derive access through its subject owner. Scope scheduling selection, settings, workload preferences, optional goal, progress, sessions, reviews and statistics to the deck. A change in one deck must never change another's schedule or invalidate its sessions.

Keep authoring separate from study. A study session can span authentication refreshes. Use explicit ownership and card contracts and a one-way [dependency graph](../architecture.md#learning-boundaries). Durable learning data belongs in PostgreSQL.

## Consequences

Overlapping membership, sharing and transfer of progress need separate decisions. The [transition proposal](../domain-model.md#transition-from-subject-owned-cards) preserves card IDs and the same-subject rule in [ADR 0002](0002-source-integrity.md). Moving or deleting content requires an explicit history policy before release.

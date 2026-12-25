# ADR 0006 — Independent decks within subjects

**Status** · Implemented in Iteration 2

## Context and revision

The draft at `6ea695e` treated a subject as the study set to avoid a membership migration. That would give Vocabulary and Grammar in one subject the same settings. The approved product requires independent learning.

## Decision and rationale

Use User → Subject → Deck → Flashcard. A subject organizes multiple decks. Each card belongs to exactly one deck. Derive access through its subject owner. Scope scheduling selection, settings, workload preferences, optional goal, progress, sessions, reviews and statistics to the deck. A change in one deck must never change another's schedule or invalidate its sessions.

The flashcard feature owns deck authoring because it already coordinates membership, source validation and legacy writes. A separate deck feature would split these invariants across two modules. A study session can span authentication refreshes. Use explicit ownership and card contracts and a one-way [dependency graph](../architecture.md#learning-boundaries). Durable learning data belongs in PostgreSQL.

## Consequences

Overlapping membership, sharing and transfer of progress need separate decisions. The [membership migration](../domain-model.md#transition-from-subject-owned-cards) preserves card IDs and the same-subject rule in [ADR 0002](0002-source-integrity.md). Membership is fixed. Keep one default deck even when empty to preserve legacy creates. Keep history without card content. Block parent deletion if it would erase observations. This deliberately restricts cleanup until a separate erasure policy exists.

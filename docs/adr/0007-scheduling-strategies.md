# ADR 0007 — Hybrid scheduling strategies

**Status** · Implemented in Iteration 2

## Context and revision

The first draft at `6ea695e` advanced two states to avoid guesses when switching. Keep that benefit without making the cost of each review grow with every future strategy. Ease cannot be converted exactly into stability and difficulty.

## Decision and rationale

Resolve pure strategies by family and immutable implementation revision. The same authoritative descriptors drive selection, catalogue metadata and parameter validation. Keep [mathematics](../specifications/scheduling.md) independent of frameworks, transport, serialization, storage, infrastructure and clock reads.

Maintain SM-2 and FSRS projections in parallel from the same ordered accepted attempts, including relearning observations. Each strategy applies its own explicit eligibility and transition rules. Only the selected revision sets the baseline. Record every accepted attempt even when a projection has no justified long-term update. Keep [planning](0009-deadline-planning.md) outside both strategies.

Switching preserves progress, history and assigned dates. The new selection governs subsequent eligible reviews. No bulk rescheduling follows a switch unless a separate approved planning policy requires it. Record the revision and parameters actually applied to each decision.

## Consequences and versioning

Store typed states in two checked JSONB columns on the same progress row. This keeps both projections at the same sequence without a join. PostgreSQL enforces required keys and revisions. The adapter restores validated records. A future revision needs an explicit compatibility migration. See [eligibility and anchors](../specifications/scheduling.md#short-steps-and-long-intervals).

Distinguish five independent values.

| Value | Meaning |
| --- | --- |
| Algorithm ID | Stable family such as SM2 or FSRS |
| Implementation version | Immutable transition behavior and numerical conventions |
| Parameters | Reproducible configuration including weights or a resolvable immutable reference and applicable target retention |
| State schema version | How a stored payload becomes typed state |
| Persistence version | Concurrency check for a particular mutable row |

Keep complete observations in a stable per-card order with actual timestamps, grades, attempt type and relevant context. A future strategy may replay this log rather than run continuously. Proposed rollout takes a sequence checkpoint, replays in order, catches up concurrent commits and verifies the final sequence before activation. Prevent selection for a deck until state is ready or a safe, documented initialization exists. Reject incompatible formats without resetting state.

Replay reconstructs a projection from observed behavior. It cannot tell us what answers would have occurred on different dates. Missing inputs or changed eligibility rules can prevent faithful reconstruction. Require reference tests and explicit migration decisions. Parallel state costs extra writes but keeps routine switching bounded.

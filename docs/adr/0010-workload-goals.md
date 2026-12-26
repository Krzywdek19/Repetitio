# ADR 0010 — Adaptive workload and historical learning goals

**Status** · Accepted product direction for Iteration 3. See [ADR 0012](0012-adaptive-learning.md) for estimation and storage.

## Context

A fixed daily quota ignores actual speed and missed days. Treating a deadline as a pass condition would confuse elapsed time with demonstrated knowledge.

## Decision and rationale

An optional daily time preference belongs to a deck. It guides workload and never blocks additional study. Replan from observed pace and outstanding work, retain overdue obligations and explain feasibility risks. Keep historical goals and revisions for comparisons between periods.

When a deadline passes, default to long-term learning. Support explicit pause or a subsequent target. None of these actions removes content, history, projections, memory or statistics. Goal attainment requires separate evidence. See [lifecycle and time semantics](../specifications/planning.md#goals-and-time).

## Consequences

Replanning needs reliable timing observations and honest uncertainty. A later global budget may coordinate capacity across decks. It must not merge their progress. That optimization is deferred.

# ADR 0007 — Versioned scheduling strategies and preserved progress

**Status** · Proposed for Iteration 2, awaiting owner approval

## Context

SM-2 counts successful repetitions and changes an ease factor. FSRS models stability and difficulty using actual elapsed time. The two states have different meanings. There is no exact conversion from a single ease factor to a memory model.

## Decision proposed

Use a pure Strategy per algorithm revision, with one shared [rating and time contract](../specifications/scheduling.md). Resolve strategies through an immutable registry keyed by algorithm ID and implementation version. Reject duplicate registrations at startup. The catalogue and settings validator read the same descriptors. Keep mathematical code free of Spring, HTTP, JSON, repositories and system time.

Advance both supported algorithm states on each accepted answer using the same actual observations. Only the selected strategy determines the live due date. The other state is a projection of the learner's real answers at their real times. It cannot predict how the learner would have answered on different dates.

Changing algorithm or retention increments the subject settings version. Preserve review history, counts, both states and every already assigned due date. Apply the new selection at the next accepted review. Invalidate unfinished sessions using the older settings. An identical settings update changes nothing. Replaying a committed review still returns its original result.

## Alternatives and costs

- Resetting progress is cheap but loses learning continuity. Guessing a conversion would silently invent memory data.
- Replaying all history during a switch makes the request grow with the number of reviews. Lazy replay moves that cost to the first review of each card.
- Two projections cost an additional calculation and state write per answer. A failed projection rolls back the review. In return, switching requires no scan or recalculation of a subject's cards.

## Version policy

Keep algorithm family, immutable implementation revision (including weights and rounding), payload schema revision and optimistic row version separate. Record the selected revision, effective settings and resulting interval on every review. Unknown formats must fail safely without rewriting history or resetting progress.

A new revision needs reference vectors and a tested migration or ordered replay from recorded ratings and times. Prepare and verify missing projections before making a revision selectable. Keep previous versions readable while referenced. A third algorithm requires an explicit cost and backfill decision before joining the active projection set.

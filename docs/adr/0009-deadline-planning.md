# ADR 0009 — Separate deadline planning from memory scheduling

**Status** · Implemented in Iteration 3. Probability optimization remains open.

## Context

A learner preparing for a date may need different priorities from someone practicing indefinitely. Putting deadline adjustments into each memory equation would make states and experiments difficult to compare.

## Decision and rationale

An observation updates the memory model and baseline schedule. A separate domain policy consumes that baseline and learning constraints to produce effective priorities and dates. Without a target use long-term learning. With a target aim to maximize expected recall at the target within realistic capacity. Never edit SM-2 or FSRS equations to achieve this.

Preserve the baseline, the effective decision and the reason for an override. Feed actual accepted timestamps back into the next memory transition. A plan change alone never counts as a review. Recalculation does not imply permission to rewrite already assigned dates on an algorithm switch.

## Consequences

An effective plan can change without rewriting memory. A priority-only policy is easier to explain than optimizing every future slot. Compare alternatives and specify data requirements in the [planning research notes](../specifications/planning.md). [ADR 0012](0012-adaptive-learning.md) adopts heuristic selection and reserves recall estimates for FSRS.

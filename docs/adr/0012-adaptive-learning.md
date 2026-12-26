# ADR 0012 — Adaptive learning

**Implemented in Iteration 3**. Refines ADRs 0009–0011. Numerical defaults are experimental.

1. Adaptive hybrid. Balance the remaining queues by their changing workload and local days left. Keep debt visible even after spending the soft preference. Fixed shares waste capacity as queues change.
2. Hybrid measurement. Learning binds optional client milliseconds to an accepted attempt. Server timestamps can disqualify an implausible value but cannot establish attention.
3. Robust estimation. Planning uses bounded, recent samples per deck and attempt kind. A median guard limits isolated observations while new samples can shift the median. Compare with plain EWMA and a mean before claiming an advantage.
4. Deadline policy. Only advance selected future obligations. Use the existing FSRS implementation for selected FSRS decks and an explicit heuristic for SM-2. Keep effective dates separate from the next baseline returned on acceptance.
5. Rolling horizon. Derive a revision from committed inputs and calendar boundaries on demand. No cache invalidation messages can be lost. Only session execution needs a durable selection snapshot. Ordinary answers never run the optimizer.
6. Hybrid optimization. Generate candidates, rank deterministically, apply capacity and explain. Without causal benefit estimates a knapsack objective would encode false precision.
7. Historical goals. Append complete immutable deck revisions. A single head determines the active goal. Project overdue transitions on reads and materialize them under the deck lock on writes. Explicit pause survives succession. Manual sessions remain available.
8. Planning owns goals, estimates, feasibility and selection. It calls flashcard ownership and learning input/session ports. Learning owns evidence, memory, baseline and final acceptance. Neither domain knows the other. Avoid direct planning access to learning tables or a reverse module dependency.

## Delivery and risks

Verify in order against the [contract](../specifications/planning.md).

- 3.1 Exercise database constraints, stale revisions, simultaneous expiry, DST and downtime.
- 3.2 Extend review delivery and persistence together. Check replay binding and old nulls.
- 3.3 Test median, zero dispersion, outliers, drift and gaps without infrastructure.
- 3.4 Check starvation, deadlines, conservation of debt, unknown capacity and deterministic selection.
- 3.5 Connect committed inputs to planned sessions. Test rollback, staleness and restart reconstruction.
- 3.6 Separate tuning scenarios from validation. Publish counterexamples and scale measurements.
- 3.7 Verify owned HTTP resources, error handling, migration upgrade and query plans.
- 3.8 Run regression, isolated Compose smoke and documentation review. Human learning outcomes remain open.

# Iteration 2 — Learning Foundation

**Implemented backend.** See [project status](../PROJECT_STATUS.md) for verified revisions and outstanding operational checks.

## Decision map

| Approved direction | Governing record | Delivery |
| --- | --- | --- |
| Independent decks within a subject | [0006](adr/0006-learning-boundary.md) | 2 |
| Hybrid projections and history replay | [0007](adr/0007-scheduling-strategies.md) | 2 |
| Controlled relearning and atomic attempts | [0008](adr/0008-review-consistency.md) | 2 |
| Adaptive deadline planning | [0009](adr/0009-deadline-planning.md) | 3 |
| Adaptive workload and soft daily budget | [0010](adr/0010-workload-goals.md) | 3 |
| Historical goals, expiration and continuation | [0010](adr/0010-workload-goals.md) | 3 |
| Predictive evidence and evaluation | [0011](adr/0011-predictive-analytics.md) | 7 |

## Delivery sequence

| Stage | Implemented behavior and evidence |
| --- | --- |
| L0 | Generated API schemas and authorization metadata verified in OpenApiIT. |
| L1 | [Deck authoring](specifications/flashcards.md#decks) and [migration](domain-model.md#transition-from-subject-owned-cards) covered by SchemaIT and FlashcardIT. |
| L2–L3 | [SM-2 and FSRS-6](specifications/scheduling.md) with a versioned registry, deterministic fixtures and ArchUnit coverage. |
| L4 | Independent settings with optimistic checks. Both projections advance from the same observation stream. Switching preserves assigned dates. |
| L5–L6 | [Sessions and grading](specifications/learning.md) with stable offers, delayed practice, durable retries and atomic PostgreSQL writes. |
| L7 | [History and observed statistics](specifications/learning.md#history-and-statistics) scoped to owned decks. |
| L8 | [Test strategy](testing-strategy.md) and [verification ledger](../PROJECT_STATUS.md#learning-implementation-verification). |

## Operational limits

The default-deck backfill locks writes. Review throughput is serialized per deck. History and retry bindings are retained indefinitely. Counts are computed from the database, so large histories need measurement before introducing a cache. Ratings are self-reported. No active-time measurement, adaptive planning, workload optimization, forecasting, frontend or AI integration is included. See the [roadmap](roadmap.md).

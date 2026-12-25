# Iteration 2 — Learning Foundation

**Implementation in progress.** Only the [numerical models](specifications/scheduling.md) and Learning architecture checks are in place. The existing [domain model](domain-model.md) still has subject-owned cards and no learning tables. See [project status](../PROJECT_STATUS.md) for separate staged Iteration 1 work. The original proposal at `0ad6998` is historical.

## Decision map

| Approved direction | Governing record | Delivery |
| --- | --- | --- |
| Independent decks within a subject | [0006](adr/0006-learning-boundary.md) | 2 |
| Hybrid projections and history replay | [0007](adr/0007-scheduling-strategies.md) | 2 |
| Controlled relearning and atomic attempts | [0008](adr/0008-review-consistency.md) | 2 |
| Adaptive deadline planning | [0009](adr/0009-deadline-planning.md) | 3 |
| Adaptive workload and soft daily budget | [0010](adr/0010-workload-goals.md) | 3 |
| Historical goals, expiration and continuation | [0010](adr/0010-workload-goals.md) | 3 |
| Predictive evidence and evaluation | [0011](adr/0011-predictive-analytics.md) | 4 |

The [learning boundaries](architecture.md#learning-boundaries), [target model](domain-model.md#planned-learning-model) and [session contract](specifications/learning.md) describe one design. Approved decisions do not imply approval of specific routes, data types, scheduling constants or optimization formulas.

## Proposed persistence design

Use additive Liquibase changesets after the actual master at implementation time. The existing three changesets are immutable. No SQL or migrations are included here.

| Responsibility | Proposed durable evidence and constraints |
| --- | --- |
| Deck and membership | [Migration sequence](domain-model.md#transition-from-subject-owned-cards), deck-scoped ownership and same-subject constraints. |
| Settings and progress | One settings version per deck. One live progress row per deck and card, including last observation, baseline date, independent effective date when planned, monotonic version and accepted sequence. Index due reads by deck, date and card. |
| Strategy states | Typed state per deck, card, family and revision with last processed sequence. A checked JSONB payload with a schema version is a candidate. Keep searchable times and concurrency versions relational. No untyped JSON in the domain. |
| Sessions and items | Scoped session IDs, settings snapshot, expiry, queue order, eligibility time, current turn and expected versions. A successor references its originating attempt. Enforce at most one successor for that failure. Never make session plus card unique. |
| Accepted attempts | Immutable attempt identity and unique per-card sequence, session and item references, actual timestamp, rating, step kind, input context, effective versions and decision receipt. Enforce a unique retry binding and at most one accepted answer per offered item. Preserve enough inputs for reproducible replay. |
| Read models | Derive observed counters from committed records. Index chronological history per deck and card. Bound pages, queue reads and lock waits. Check plans using realistic volumes. |

Enforce composite deck and card references while material is live. History requires stable references or tombstones that survive permitted content deletion. Review every cascade before adding a foreign key. Never erase accepted observations as a side effect of a scheduler switch or session expiry.

## Delivery sequence

Each stage is a candidate group of small verified commits. Include migrations, tests and documentation with each relevant behavior. Follow [testing strategy](testing-strategy.md). Keep previously staged work separate.

| Stage | Planned change | Verification |
| --- | --- | --- |
| L0 | Agree on the integration baseline and resolve the deck authoring contract, compatibility window and retention constraints. | Separate the original OpenAPI failure from the committed baseline. Inspect existing writes and cascades. |
| L1 | Introduce decks and transition existing cards. | Empty and populated PostgreSQL upgrades, repeat-safe backfill, counts, unchanged IDs, ownership and source links. Update `SchemaIT` for legitimate changesets. |
| L2 | Add learning boundaries, normalized observations and SM-2. | Extend both ArchUnit feature lists and cycle selection. Check domain independence, reference vectors, rounding and lapses. |
| L3 | Introduce FSRS-6, versioned registry and descriptors. | Validate pinned fixtures and numeric bounds. Reject duplicate revisions and unsupported states. Resolve short-step semantics before release. |
| L4 | Add deck settings, catalogue and projections. | Independent settings, safe switching, parameter checks, replay ordering, missing state and concurrent activation. |
| L5 | Add queue, sessions and controlled practice. | Fixed-clock eligibility, no immediate loop, one-card wait, caps, overdue carry-forward, edits, expiry and ownership. |
| L6 | Store attempts and coordinate transactional grading. | Run [race and rollback checks](specifications/learning.md#acceptance-checks) against PostgreSQL. Verify identical receipts and atomic successor creation. |
| L7 | Add history and basic statistics. | Count accepted attempts once, separate unique cards, test empty histories and private filters with two users. |
| L8 | Verify integration and update the implemented documentation. | Test HTTP and generated schemas on the chosen baseline. Run full Maven verification, inspect skipped tests and exercise both schedulers across a switch. |

## Decisions still needed

The following options await owner confirmation. They are proposals and must not be treated as active API or data retention rules.

| Decision | Suggested resolution |
| --- | --- |
| Authoring and compatibility | Let the flashcard feature manage decks. Create a default deck per subject, including empty subjects. Route legacy creation there and keep subject-wide listing. |
| Deletion and edits | Keep content-free review evidence after card deletion. Require empty decks with no history for deletion and block subject deletion with history. Disallow transfers. Edits preserve progress and invalidate stale offers. |
| Scheduling | Adopt the [rating table and daily profile](specifications/scheduling.md). Default to SM-2. Keep practice in history without another SM-2 transition. Apply FSRS to practice using actual elapsed days, including zero. Default retention 0.90 with bounds 0.80–0.97. |
| Sessions and storage | Adopt [proposed routes](specifications/learning.md), checked JSONB states, 20 initial cards by default and 50 maximum, 24-hour expiry, 60-second minimum gap after failure, three attempts per card and 150 per session. Carry unfinished work forward. Supersede active sessions on settings changes and keep retry bindings for the life of the history. |

Later planning, analytics and the frontend belong to the [roadmap](roadmap.md).

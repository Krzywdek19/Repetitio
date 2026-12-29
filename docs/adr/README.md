# Architecture decision records

**Implemented** describes running code. **Accepted** describes approved product or architecture direction awaiting delivery. Proposed mechanisms and open research have no implementation mandate. The original drafts of 0006–0008 remain in Git at `6ea695e`. Their revision notes explain what changed.

| ID | Decision | Status |
| --- | --- | --- |
| [0001](0001-feature-boundaries.md) | Keep one deployable application with feature boundaries | Implemented |
| [0002](0002-source-integrity.md) | Enforce same-subject sources and detach them on note moves | Implemented |
| [0003](0003-session-lifecycle.md) | Separate access JWTs from single-use refresh credentials | Implemented |
| [0004](0004-note-storage.md) | Persist structured notes and derive searchable text | Implemented |
| [0005](0005-redis-security.md) | Share rate limits and access revocation through Redis | Implemented |
| [0006](0006-learning-boundary.md) | Independent decks and learning ownership | Implemented |
| [0007](0007-scheduling-strategies.md) | Versioned strategies, parallel projections and replay | Implemented |
| [0008](0008-review-consistency.md) | Controlled relearning and atomic attempts | Implemented |
| [0009](0009-deadline-planning.md) | Separate memory scheduling from deadline planning | Implemented |
| [0010](0010-workload-goals.md) | Adaptive workload and goal lifecycle | Implemented |
| [0011](0011-predictive-analytics.md) | Evidence and limits for learning predictions | Accepted |
| [0012](0012-adaptive-learning.md) | Adaptive learning and execution boundaries | Implemented |
| [0013](0013-monorepo.md) | Independent application roots | Accepted |
| [0014](0014-browser.md) | Feature-oriented browser client | Accepted |

## Recording a change

Use the next four-digit number and a short kebab-case name. Record status, context, decision, rationale, alternatives, consequences and links to the affected code, tests or specification. A proposed decision is not current behavior. Once a replacement is implemented, mark the old record **Superseded by** the new ID and link back. Keep the original reasoning intact. Maintain the [architecture overview](../architecture.md) as the current map.

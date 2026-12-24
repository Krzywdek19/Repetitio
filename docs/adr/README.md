# Architecture decision records

Records 0001–0005 describe decisions reconstructed from source and tests. Proposed records describe options for owner review. They do not authorize implementation.

| ID | Decision | Status |
| --- | --- | --- |
| [0001](0001-feature-boundaries.md) | Keep one deployable application with feature boundaries | Implemented |
| [0002](0002-source-integrity.md) | Enforce same-subject sources and detach them on note moves | Implemented |
| [0003](0003-session-lifecycle.md) | Separate access JWTs from single-use refresh credentials | Implemented |
| [0004](0004-note-storage.md) | Persist structured notes and derive searchable text | Implemented |
| [0005](0005-redis-security.md) | Share rate limits and access revocation through Redis | Implemented |
| [0006](0006-learning-boundary.md) | Use the owned subject as the study set and isolate learning from authoring | Proposed |
| [0007](0007-scheduling-strategies.md) | Advance two versioned strategies and preserve due dates on a switch | Proposed |
| [0008](0008-review-consistency.md) | Keep one transactional PostgreSQL receipt per study item | Proposed |

## Recording a change

Use the next four-digit number and a short kebab-case name. Record status, context, decision, rationale, alternatives, consequences and links to the affected code, tests or specification. A proposed decision is not current behavior. Once a replacement is implemented, mark the old record **Superseded by** the new ID and link back. Keep the original reasoning intact. Maintain the [architecture overview](../architecture.md) as the current map.

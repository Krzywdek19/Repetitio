# Architecture decision records

These records explain decisions visible in the implementation. They were written retrospectively from source and tests. Alternatives describe trade-offs, without implying a formal review took place.

| ID | Decision | Status |
| --- | --- | --- |
| [0001](0001-feature-boundaries.md) | Keep one deployable application with feature boundaries | Implemented |
| [0002](0002-source-integrity.md) | Enforce same-subject sources and detach them on note moves | Implemented |
| [0003](0003-session-lifecycle.md) | Separate access JWTs from single-use refresh credentials | Implemented |
| [0004](0004-note-storage.md) | Persist structured notes and derive searchable text | Implemented |
| [0005](0005-redis-security.md) | Share rate limits and access revocation through Redis | Implemented |

## Recording a change

Use the next four-digit number and a short kebab-case name. Record status, context, decision, rationale, alternatives, consequences and links to the affected code, tests or specification. A proposed decision is not current behavior. Once a replacement is implemented, mark the old record **Superseded by** the new ID and link back. Keep the original reasoning intact. Maintain the [architecture overview](../architecture.md) as the current map.

# Iteration 4 — Frontend MVP

[ADR 0013](adr/0013-monorepo.md) and [ADR 0014](adr/0014-browser.md) define the boundaries. See [status](../PROJECT_STATUS.md) for verified revisions. Implemented sequentially on feat/frontend-mvp.

| Step | Scope and exit check |
| --- | --- |
| 4.0 | Separate backend and frontend builds. Verify unchanged backend tree, Maven, isolated Compose, API, migration identities and links before UI work. |
| 4.1 | Configure React, strict TypeScript, Vite, SCSS, lint, formatting, CI and browser tests. Build a minimal entry point. |
| 4.2 | Add typed HTTP, errors, routing, shell and paging. Test retry boundaries. |
| 4.3 | Add cookie-backed login, registration, account and logout. Test refresh serialization and cache isolation. |
| 4.4 | Implement subject management and conflict handling. |
| 4.5 | Integrate constrained Tiptap documents, search and moves. Test round trips and unsaved edits. |
| 4.6 | Implement decks, cards and source selection. Check default deck and deletion restrictions. |
| 4.7 | Present catalogue, retention and switching consequences. Check parameter bounds. |
| 4.8 | Implement manual sessions, retry identity and optional timing. Test transitions and ambiguous failures. |
| 4.9 | Add goals, budget, history, plans and planned sessions. Test date semantics and revisions. |
| 4.10 | Add dashboard, queue, activity and scoped statistics. Check missing observations. |
| 4.11 | Exercise real backend workflows in Playwright. Check both builds, regression, docs and handoff. |

The backend retains all scheduling and planning decisions. OCR, RAG, predictions and final visual design remain outside this iteration.

## Integration boundaries

- [Notes](specifications/notes.md) store normalized JSON. Tiptap strips default list and code attributes on export. Editor extensions exclude links, media and raw HTML nodes. Route and unload guards protect unsaved drafts.
- The [algorithm comparison](specifications/scheduling.md) uses GOOD at introduction and GOOD two days later. The SM-2 intervals are 1 and 6 days. The FSRS-6 intervals at 0.90 are 2 and 11 days.
- [Learning](specifications/learning.md) uses a server start acknowledgement and performance.now(). Sample every 500 ms, skip gaps over 1.5 s, background time and inactivity beyond 30 s. Include only eligible measurements when enabled for the grade. Retry identity survives within the page. A reload fetches current state and never fabricates a lost measurement.
- [Planning](specifications/planning.md) keeps local dates as strings and displays explicit zones. Budgets use seconds and pace uses server milliseconds. No global session discovery or aggregated cross-deck report exists.

# 0014 — Feature-oriented browser client

Accepted for [Iteration 4](../iteration-4.md).

The REST service already enforces ownership, scheduling, planning and concurrency. The browser coordinates interactions through React, strict TypeScript, Vite and React Router. Keep composition in app, feature workflows in features and reusable transport, controls and types in shared. Dependencies point from app to features to shared. Use native Fetch, TanStack Query for remote snapshots and local React state for drafts. Keep secrets out of persistent storage. Use the backend CSRF contract, serialized rotation and scoped cache invalidation.

Tiptap provides structured JSON editing. SCSS with BEM keeps presentation replaceable. ESLint, Prettier, Vitest, Testing Library and Playwright check implementation and real integration. A separate global client store would duplicate the query cache. Rendering arbitrary HTML would bypass the note grammar. The tradeoff is explicit normalization and typed API maintenance against [v1](../specifications/README.md).

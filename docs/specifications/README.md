# REST specifications

The following specifications describe the implemented v1 controllers. They share the request conventions and errors below. The [local walkthrough](walkthrough.md) combines the operations into one session.

| Feature | Use this specification for |
| --- | --- |
| [Accounts and sessions](authentication.md) | CSRF bootstrap, registration, login, account details, refresh and logout |
| [Subjects](subjects.md) | Organizing and deleting collections of materials |
| [Notes](notes.md) | Document grammar, search, editing and moves |
| [Flashcards](flashcards.md) | Manual authoring and source replacement |
| [Learning](learning.md) | Deck settings, algorithm catalogue, queue, sessions, reviews and statistics |
| [Planning](planning.md#http-contract) | Goals, time preferences, revision cursor, workload and planned sessions |

## Requests and responses

- Paths in the tables include the full `/api/v1` prefix. A path `{id}` is a UUID of the resource immediately preceding it. Use the indicated subject, deck or session as the parent.
- Send JSON bodies as `application/json`. A dash in the body column means no body is required. The request size cap is 256 KiB. UUIDs are strings, timestamps are UTC instants and versions are nonnegative integers.
- All material operations require `Authorization: Bearer <accessToken>`. Ownership comes from the verified JWT. Sending an owner ID cannot grant access. [Authentication](authentication.md) defines the separate rules for cookies and CSRF.
- For authoring, PUT replaces the editable fields. Include the most recently read `version`. Missing or negative versions fail validation. A stale version returns 409. Reload and resolve conflicting edits before another write. DELETE takes no version and returns 204 with no body on success.
- A successful creation returns 201 and a representation. GET and ordinary PUT return 200. Study completion returns 204. Grading distinguishes 201 from replay 200. Examples show representative values. List items have the same shape as the individual GET response.

## Pagination

Collection GETs and note search accept `page` (zero-based, default 0, maximum 10000) and `size` (default 20, range 1–100). The default order is ascending ID. Review history uses chronological ordering and queue previews use a separate limit. There is no client-selectable sort. An empty page is valid. `totalElements` counts all matching owned rows, independently of the requested page.

```json
{"items":[],"page":0,"size":20,"totalElements":0}
```

## Errors

[ApiErrors](../../backend/src/main/java/pl/exceptionhandled/repetitio/shared/adapter/in/web/ApiErrors.java) maps MVC and domain failures. [SecurityProblems](../../backend/src/main/java/pl/exceptionhandled/repetitio/shared/adapter/in/web/SecurityProblems.java) writes problem responses from filters. Use the HTTP status for control flow. A representative `application/problem+json` response follows.

```json
{"type":"about:blank","title":"Not Found","status":404,"detail":"Resource not found.","instance":"/api/v1/notes/33333333-3333-4333-8333-333333333333"}
```

| Status | Meaning |
| --- | --- |
| 400 | Malformed input, invalid fields or pagination, unsupported note structure |
| 401 | Missing or invalid authentication, expired/revoked access token, invalid credentials or unusable refresh cookie |
| 403 | Access denied, including a missing or invalid CSRF token on an authentication POST |
| 404 | Absent or inaccessible private resource, parent, destination or source |
| 409 | Duplicate email, stale update or conflicting database constraint |
| 413 | Request exceeds the body limit |
| 429 | Authentication budget exhausted. Observe `Retry-After` in seconds. |
| 500 | Unexpected internal error with a generic client message |
| 503 | Required security store unavailable, password capacity exhausted or mapped data access outage including lock timeout |

## Maintaining a specification

Keep one file per feature. Document purpose, implemented status, actors, routes, inputs, success examples, feature-specific errors, side effects, acceptance cases and links to source and tests. Link to these shared conventions rather than repeating them. Label proposed behavior explicitly and link it from the [roadmap](../roadmap.md) until implemented. Record the reasoning for lasting choices in an [ADR](../adr/README.md).

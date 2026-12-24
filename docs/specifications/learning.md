# Study sessions and reviews

**Proposed · Backend only · Awaiting approval.** None of these routes is available today. The [delivery plan](../iteration-2.md) describes the model and verification steps. [Scheduling](scheduling.md) defines grades and interval calculation.

## Scope

A learner studies all flashcards of one owned subject, the proposed definition of a study set in [ADR 0006](../adr/0006-learning-boundary.md). A subject without cards has zero counts and an empty queue. Existing cards require no initialization job. A study session can span authentication refreshes. Every operation requires a currently valid bearer JWT.

## Proposed HTTP contract

The catalogue lives at `/api/v1/learning/algorithms`. In the table, `S` denotes `/api/v1/subjects/{subjectId}/learning`. Subject, session and card IDs are UUIDs. The client generates a fresh random session UUID per intended session and retains it across retries. The server supplies time, identity, calculated values and implementation revisions.

| Method | Path | Input | Success |
| --- | --- | --- | --- |
| GET | `/api/v1/learning/algorithms` | None | 200, catalogue of selectable descriptors and grading scale |
| GET | `S/settings` | None | 200, effective settings and version, even before first use |
| PUT | `S/settings` | Selection, target if applicable, expected version | 200, effective settings |
| GET | `S/queue` | Optional `kind` (ALL, DUE or NEW) and `limit` | 200, eligible card summaries as of the query |
| PUT | `S/sessions/{sessionId}` | Expected settings version and optional limit | 201, opening receipt or 200 on identical retry |
| GET | `S/sessions/{sessionId}` | None | 200, status, counts and next item if active |
| PUT | `S/sessions/{sessionId}/reviews/{cardId}` | One rating | 201, stored receipt or 200 on identical retry |
| PUT | `S/sessions/{sessionId}/completion` | No body | 204, close the session early or confirm completion |
| GET | `S/reviews` | Optional `flashcardId` and standard `page`, `size` | 200, page of historical receipts, newest first |
| GET | `S/statistics` | None | 200, current card counts and review totals |

The receipt resources use client-chosen PUT addresses for idempotent creation. Their requests have no mutable version field. The version supplied at session opening and versions captured in session items protect writes. These creation and ordering rules are specific to learning. Follow the [common API conventions](README.md) for all other responses, errors and page bounds.

## Algorithm catalogue and settings

Catalogue descriptors provide a stable ID, implementation version, display name, summary, advantages, limitations, typical use and editable parameter metadata with units, default, precision and bounds. Include the four ratings in order with their meanings. Descriptive content must be suitable for the [future choice screen](../roadmap.md#future-interface). Keep the underlying weights server-controlled.

The catalogue returns `defaultAlgorithm`, `ratings[]` with `id` and `meaning`, and `algorithms[]`. Each algorithm provides `id`, `implementationVersion`, `name`, `summary`, `advantages[]`, `limitations[]`, `recommendedFor` and `parameters[]`. Each numeric parameter defines `key`, `unit`, `defaultValue`, `min`, `max` and `step`. Return an empty parameter list for an algorithm with no editable options.

- Default `SM2`, implementation `sm2-1`. No editable parameters. A missing settings row reads as default version 0 without a write.
- Alternative `FSRS`, implementation `fsrs6-1`. Return `desiredRetention` as a fraction. Accept 0.80–0.97 inclusive in steps of 0.01, with 0.90 as the suggested default. Require it for FSRS and reject it for SM2. The domain validates decimal precision before converting to the algorithm's numerical type.
- GET and successful PUT return `algorithm`, `implementationVersion`, optional `desiredRetention` and `version`. PUT accepts only the settings and the expected version. A stale version returns 409, including after a lost response. Re-read before considering another write. A matching version with unchanged values is a no-op.

Example request to select FSRS on an untouched subject

```json
{"algorithm":"FSRS","desiredRetention":0.90,"version":0}
```

Effective settings after the update

```json
{"algorithm":"FSRS","implementationVersion":"fsrs6-1","desiredRetention":0.90,"version":1}
```

A change supersedes unfinished sessions. Preserve the existing due date until the next accepted review, including when switching back. [ADR 0007](../adr/0007-scheduling-strategies.md) explains how both memory states stay current.

## Queue and session lifecycle

1. Use one server instant per operation. A live card without progress is `NEW`. Reviewed cards are `DUE` when `dueAt <= now` and otherwise `SCHEDULED`. Sort due cards by `dueAt` then UUID, followed by new cards by `createdAt` then UUID. Upcoming cards do not enter the queue.
2. Queue preview defaults to `ALL`. Return `asOf` and `items` with `flashcardId`, `kind` and nullable `dueAt`. Apply the filter before limiting. Preview and session limits default to 20 with range 1–50. Preview never reserves a card.
3. Session creation uses the same ALL ordering in a fresh bounded snapshot. Record IDs, positions, eligibility kind and observed card and progress versions. An empty snapshot returns 409 without creating a session. A successful response contains `sessionId`, `startedAt`, `expiresAt`, `itemCount` and the effective settings. Reusing the ID with a different normalized request returns 409.
4. GET returns that metadata plus `status`, `reviewedCount` and `next`. The next item is the first ungraded position with `flashcardId`, `kind`, `question` and `answer`. Self-assessment lets a future client hide the answer locally. Every non-active session returns `next: null`. Reading never mutates progress.
5. The final accepted review completes the session automatically. Early completion leaves remaining cards eligible elsewhere. A completed session stays `COMPLETED`. Otherwise it is `EXPIRED` at 24 hours, `SUPERSEDED` if settings changed, `STALE` if the next card disappeared or its content or progress version changed, and `ACTIVE` otherwise. Apply this precedence on read and write. The elapsed limit is proposed to bound the useful lifetime of a snapshot.
6. Only the next card of an active session may receive a new grade. A stale or expired session requires a fresh session. Completion of a non-active, non-completed session returns 409. Never invalidate accepted reviews. Sessions may overlap across devices. A card appears at most once per session.

Example opening request

```json
{"settingsVersion":1,"limit":20}
```

## Submit a grade

Example request for the next new card

```json
{"rating":"GOOD"}
```

Example receipt under the FSRS settings above

```json
{
  "reviewId":"88888888-8888-4888-8888-888888888888",
  "sessionId":"77777777-7777-4777-8777-777777777777",
  "flashcardId":"44444444-4444-4444-8444-444444444444",
  "rating":"GOOD","kind":"NEW","reviewedAt":"2026-01-01T10:00:00Z",
  "algorithm":"FSRS","implementationVersion":"fsrs6-1",
  "settingsVersion":1,"desiredRetention":0.90,
  "intervalDays":2,"dueAt":"2026-01-03T10:00:00Z","progressVersion":1
}
```

Return the same receipt on a duplicate, even if a later review changed progress or the session has ended. A conflicting grade at the same address returns 409. Verify access before looking up a receipt. The [write protocol](../adr/0008-review-consistency.md) prevents double scheduling and double counting.

## History and statistics

History uses the existing page envelope and sorts by `reviewedAt DESC, reviewId DESC`. Treat the optional card ID as a filter inside the owned subject. No matching receipts means an empty page. Never return deleted card text. A card edit preserves progress. Deleting a card removes its current schedule and preserves its past receipts until the subject is deleted. This retention policy requires approval.

Statistics return `asOf`, `totalCards`, `newCards`, `dueCards`, `scheduledCards`, `totalReviews`, `reviewsTodayUtc`, `ratingCounts` and `recallRate`. Compute the three disjoint card buckets over live cards. Count each accepted receipt once, including first attempts and deleted cards, across every algorithm. Today starts at 00:00 UTC. Observed recall is `(HARD + GOOD + EASY) / totalReviews` rounded to four decimal places, half up. Use null when no answers exist. With three successes in four answers the rate is 0.75. This statistic is self-reported and distinct from predicted retention.

## Errors and acceptance cases

- 400 for malformed UUIDs, bad enum values, invalid limits, settings, versions or attempts to submit server-owned scheduling fields. 401 for missing or invalid authentication.
- 404 for absent or inaccessible subjects, sessions and review targets outside the owned snapshot. Return 409 for a known snapshot item that became stale, a wrong turn or conflicts described above. Use safe problem responses for unavailable services and lock timeouts. Never report a grade as accepted after rollback.
- Starting with two new cards, the first accepted answer moves exactly one card into the scheduled bucket. At its due instant it takes priority over new material.
- Switching subject A while B has an active session affects only A. Retrying A's accepted answer returns its historical receipt. A new answer from A's superseded session fails.
- Two clients opening the same snapshot with different session IDs may see the same card. Exactly one version can win. The loser must not add history, advance either projection or change statistics.

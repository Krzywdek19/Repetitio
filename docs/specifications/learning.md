# Deck study sessions and review attempts

**Implemented • Iterations 2–3.** See [delivery sequence](../iteration-2.md) and [planning contracts](planning.md#http-contract).

## Scope

User → Subject → Deck → Flashcard. Every request needs a valid bearer JWT. Resolve deck ownership through its subject and check every session, item, attempt and card against that deck. Never accept a client-supplied user, memory state, interval or authoritative review time. Two decks under the same subject have independent queues, settings, workloads and histories. Authentication refresh does not create a new study session.

## HTTP contract

D denotes `/api/v1/decks/{deckId}/learning`. The client generates a session UUID before opening a run. The server issues item and attempt IDs. Use [common API conventions](README.md) for problem responses and page bounds. See [deck authoring](flashcards.md#decks).

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/api/v1/learning/algorithms` | Discover strategies, rating semantics and parameter descriptors. |
| GET | `D/settings` | Read versioned deck settings, selected revision and available choices with disabled reasons. |
| PUT | `D/settings` | Validate a selection, parameters and expected settings version. |
| GET | `D/queue` | Preview a bounded list of new or due cards without reservations. |
| PUT | `D/sessions/{sessionId}` | Open a bounded study session using settings version and initial card limit. |
| GET | `D/sessions/{sessionId}` | Resume, inspect counts, next eligible offer and waiting time. |
| PUT | `D/sessions/{sessionId}/items/{itemId}/attempts/{attemptId}` | Accept a rating for a server-issued opportunity with an Idempotency-Key header. |
| PUT | `D/sessions/{sessionId}/completion` | Finish early without discarding history or unresolved work. |
| GET | `D/reviews` | Page accepted attempts, optionally filtered by card or session. |
| GET | `D/statistics` | Report observed activity and progress in the deck. |

## Algorithm catalogue and settings

Publish the same versioned descriptors used by the Strategy registry and settings validator. Each exposes stable ID, implementation revision, display name, summary, advantages, limits, recommended uses, rating interpretation and editable parameter metadata with type, unit, bounds, precision and defaults. Keep coefficients controlled by version. A catalogue entry can be visible but unavailable to a deck until its required state is ready. Derive availability on the server.

Example selection after three previous changes

```json
{"algorithm":"FSRS","implementationVersion":"fsrs6-1","parameters":{"desiredRetention":0.9},"version":3}
```

A stale settings version conflicts. An unchanged request at the current version is a no-op. Update only that deck. Preserve assigned dates, counters, projections and receipts across switches as defined in [ADR 0007](../adr/0007-scheduling-strategies.md). SM2 `sm2-1` with empty parameters is version zero for each new deck. FSRS `fsrs6-1` accepts desiredRetention from 0.80 through 0.97 with at most two decimal places. Omitting the key selects 0.90. Both strategies are available to every deck because they share the same observation stream. The catalogue returns `algorithms` and `ratings`. Settings include `available` and `disabledReasons`.

## Queue and session lifecycle

- A live card without an accepted introduction is NEW. DUE includes effective dates at or before the captured server instant. Other introduced cards are scheduled. Initially the effective date follows the baseline. Session practice also has its own eligibility time.
- Initial order is oldest due first, then unseen cards by creation time, with UUID tie-breakers. Capture an ordered, bounded initial selection and expected content, progress and settings versions. A queue preview never mutates the session. Repeating an opening request returns its receipt. A different request at the same address conflicts.
- An offer contains `sessionId`, `itemId`, `flashcardId`, `attemptId`, presentation type, content and expected versions. Re-reading the current offer returns the same IDs. A session item is one presentation, so a card may occur multiple times.
- An accepted AGAIN consumes the offer and queues a fresh relearning item while within policy limits. The successor goes to the tail behind existing items and must wait at least 60 seconds. If nothing is ready, return a waiting state with `nextEligibleAt` rather than immediately recycling the card.
- HARD, GOOD and EASY count as recall. Consume that attempt without requeuing it as a failure. Use the [rating mapping and short-step rules](scheduling.md#short-steps-and-long-intervals) for memory effects. Never translate a practice delay into a fabricated elapsed day.
- Policy `daily-1` sets the practice delay to 60 seconds and caps all presentations at three per card and 150 per session. On a cap, expiry or early finish, preserve unsuccessful work for subsequent study. Distinguish exhausted, paused, waiting and completed work from demonstrated mastery. Unanswered initial cards remain new or due. Failed cards retain their baseline due date across sessions.
- A new grade for an expired, superseded or stale offer fails. Check changed content and progress on submission. A card cannot be graded from another deck. A deleted card can no longer be offered. Lock and recheck before applying the transition.

Open with `{"settingsVersion":0,"limit":20}`. Queue and opening limits default to 20 and accept 1–50. The 200 response contains sessionId, limit, initialCount, settingsVersion, openedAt and expiresAt (24 hours later). GET returns this opening, total, accepted, status, offer and nextEligibleAt. Only ACTIVE exposes an offer. WAITING has a wake-up instant. FINISHED means no outstanding items. EXHAUSTED records a failed attempt that could not be requeued. STALE, EXPIRED and SUPERSEDED require a new session. Completion returns 204 and is idempotent. A stale card at the head invalidates the run. Open another to refresh the selection.

## Submit a grade

Illustrative identity trace for one card C in session S. Retry keys are scoped to authenticated caller, deck and operation. Bind each to the full resource path and normalized payload. The paths already identify the card through the validated item.

| Delivery | Item | Attempt | Retry key | Body rating | Expected result |
| --- | --- | --- | --- | --- | --- |
| First submission | I1 | A1 | K1 | AGAIN | One receipt, enqueue I2 once |
| Lost response, same request | I1 | A1 | K1 | AGAIN | Return the original receipt, no queue change |
| Changed request | I1 | A1 | K1 | GOOD | Conflict |
| Duplicate under another key | I1 | A1 | K2 | AGAIN | 409 for a changed binding, no second application |
| Later eligible practice | I2 | A2 | K3 | GOOD | A second accepted observation for C |
| Delayed retry after practice | I1 | A1 | K1 | AGAIN | Original A1 result, no third observation |

Example body with header `Idempotency-Key: 1183d4aa-a1c8-41cd-a66e-a63594aaabb1`

```json
{"rating":"AGAIN"}
```

Responses are 201 on acceptance, 200 on matching replay, 400 on malformed input, 401 on missing authentication, 404 for inaccessible private resources, 409 for conflicting keys, a stale turn or premature submission and 503 for temporary storage failure. Supply exactly one Idempotency-Key header containing a hyphenated UUID. Ambiguous headers, fractional versions and fractional session limits are rejected with 400. The UUID retry key remains bound for the lifetime of the review. The response carries immutable receipt fields including identities, sequence, rating, actual time, policy and algorithm versions, baseline and effective dates (equal at acceptance, with subsequent effective recommendations available through planning) and resulting progress version. The progress version equals the per-card sequence. The receipt includes both strategy revisions, FSRS retention, the SM-2 eligibility flag and a nullable successorId. Use a fresh GET for the current queue. See [ADR 0008](../adr/0008-review-consistency.md) for atomicity and concurrent sessions.

## History and statistics

GET `D/reviews` accepts page, size, flashcardId and sessionId. Results contain receipts in descending order of actual review time and sequence, then ascending attempt UUID. A resource filter outside the deck returns 404. Two valid filters with no common attempts return an empty page. Accepted attempts survive card removal without the question or answer. Keys are never exposed. A removed card remains filterable when its history belongs to that deck.

GET `D/statistics` uses a single PostgreSQL snapshot. The ALL_TIME window includes accepted attempts only. Live counts are unseen, introduced, due (inclusive at asOf) and scheduled (introduced minus due). uniqueCardsReviewed includes deleted cards with evidence. activeDays counts distinct UTC dates. activeSeconds is null because elapsed wall time does not measure active study.

The all, firstAttempts (NEW or DUE) and practice groups each report attempts, counts by rating and recallFraction. The numerator is HARD + GOOD + EASY. The denominator is all attempts in that group. Empty groups have a null fraction. One failed introduction followed by one successful practice gives 0/1 first recall, 1/1 practice and 1/2 overall. These are observations, separate from [predictions](planning.md#analytics-and-validation).

## Acceptance checks

Test an incorrect answer followed by a legitimate second attempt on the same card. Two decks in one owned subject must not affect each other. Cross-account IDs and mixed deck/session paths must fail without disclosure. Race two sessions against absent progress and verify only the first matching version succeeds. Race duplicate AGAIN submissions and assert one successor. Roll back after writing projections and check that no attempt, queue update or statistic survives. Test the single-card waiting case, repeated failures up to the cap, retries after completion and a settings switch during review.

## Optional active time

PUT D/sessions/{sessionId}/attempts/{attemptId}/start for the currently offered attempt. The first server instant wins while active. Begin client measurement after acknowledgement. Count only foreground interaction with a monotonic timer, excluding suspension and idle periods. Submit optional signed 64-bit JSON integer activeMillis with the grade. Missing and null are equivalent. Strings, overflow and fractions are malformed. Changing even an implausible value on replay conflicts.

Hybrid-1 records raw client milliseconds and server elapsed milliseconds separately. Only 250..300000 ms within elapsed time is PLAUSIBLE. Missing values are MISSING. Otherwise valid samples without a usable start are UNVERIFIED. Out-of-range values are IMPLAUSIBLE. All three still allow grading and have null active time. Server elapsed is an upper bound, never proof of attention. Historical receipts have null timing. The legacy statistics field stays null to avoid implying complete coverage.

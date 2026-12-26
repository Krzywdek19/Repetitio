# Planning, goals and evidence

**Accepted for Iteration 3**. Implemented backend with experimental policies. See [ADR 0009](../adr/0009-deadline-planning.md), [ADR 0010](../adr/0010-workload-goals.md) and [ADR 0011](../adr/0011-predictive-analytics.md).

## Goals and time

A deck with `targetDate == null` follows long-term learning. A non-null target date on the active goal enables deadline-aware planning. Pausing is an independent scheduling state. It suppresses automatic scheduling without erasing progress or the backlog. Manual learning remains available through ordinary sessions.

| Event | Required outcome |
| --- | --- |
| Create | Associate an active target and post-deadline preference with the deck. Preserve the start of the learning period. |
| Modify | Record a revision with its effective time and previous values. Recalculate affected recommendations. |
| Reach deadline | End the period once, even after downtime. Default to long-term learning. Alternatively pause or activate a specified subsequent target. Do not invent a date when none is provided. |
| Replace | Close the old period and link its distinct successor. Preserve prior targets and the observations used to evaluate them. |
| Cancel | End the target without erasing it. Resume long-term planning unless paused. |
| Assess outcome | Record evidence separately. A reached deadline says nothing by itself about mastery. Criteria for achievement are unresolved. |

**Time contract.** Store an inclusive local target date and an explicit IANA zone with the goal revision. The deadline is the first valid instant of the following local date in that zone. A review exactly at this exclusive boundary belongs to the following period. For example, March 29, 2026 in Europe/Warsaw ends at March 29, 22:00 UTC. Use calendar boundaries across daylight saving changes, never add a fixed 24 hours to local midnight. Persist the resolved cutoff in UTC and use an injected clock. A device zone change cannot move an existing goal. A deliberate zone edit creates a revision. Use the same zone for budget days and consistency, including an explicit deck zone when no target exists. Default deck zone UTC avoids device-dependent behavior. Accept named IANA regions and UTC. Reject fully skipped target dates, past dates and targets over 366 calendar days away to bound forecasts. A skipped following midnight resolves forward. A zone edit revises the current target and successor together. Never backdate a command. Expiry wins at equality, then compare the effective deck version with the request. Reject stale replacements. One optional explicitly dated successor starts at the old cutoff and defaults to CONTINUE. Pause survives activation because an exam date alone cannot express consent to resume.

Use a per-deck append-only chain of snapshots with consecutive versions and server-issued period IDs. Each edit captures the full state, including a scheduled successor. A replacement has a new ID. Each ended period remains identifiable via the previous snapshot. GET projects elapsed boundaries without writes. A settle command or the next successful edit persists the same transitions in order at their resolved instants, even after downtime. Only one deck writer can settle a given version. No background job is required.

## Delivery model

Estimate seconds per attempt with a bounded median/MAD guarded EWMA and explicit fallbacks. Count known tasks once. Compare workload with remaining local-day budgets, report shortfall separately and expose uncertainty for sparse evidence and unknown repeat attempts. Choose tasks deterministically by queue pressure, then urgency and weakness. Preserve original session limits. An already opened session represents a manual commitment, including across pause and deadline changes. Existing stale checks still apply. New planned sessions use fresh input. See [ADR 0012](../adr/0012-adaptive-learning.md) for staging and tradeoffs.

Expiration must be idempotent under simultaneous requests. Preserve flashcards, historical goals, attempts, statistics, memory and all projections in every transition. Store enough context to reconstruct which goal and policy applied at review time.

## Adaptive workload

The optional daily deck budget is a preference. Show work exceeding it and allow extra study. Missing a budget does not imply zero available time. Estimate active seconds for introductions and subsequent attempts separately. Define idle handling, interruption, trust in client measurements, outlier treatment and a minimum sample requirement. Report missing evidence rather than treating missing durations as zero.

A candidate workload estimate multiplies the number of tasks of each type by the corresponding observed mean active time and sums the results. For 10 introductions averaging 40 seconds and 20 reviews averaging 15 seconds the estimate is 700 seconds. Against ten available minutes that is 100 seconds over the preference. This illustrative calculation omits future repeat attempts. Evaluate rolling means against robust or recency-weighted estimates before choosing one.

Replan on a missed day, a material pace change, a goal or budget edit, or new review evidence. Carry all overdue work forward. Reassess remaining effort and capacity, reprioritize weak or overdue cards and adjust the rate of new introductions. Explain infeasibility with assumptions and options such as increasing time, narrowing material or extending the date. Never guarantee readiness.

A later global coordinator could distribute a shared budget across decks by urgency and preferences, keeping commitments and conflicts visible. It must not couple memory states. No cross-deck optimization is in the initial scope.

## Planning research

Maximize expected recall at the target date subject to realistic available study opportunities. Inputs include remaining local days, unseen and introduced counts, progress, difficulty, baseline obligations, prior performance, missed days, measured pace, time preference and any validated retention estimate. A plan returns effective dates, priorities, suggested new material, expected workload and reasons. Keep baseline dates and actual timestamps distinct. For example, if the baseline is Friday and the target Thursday, a candidate policy could recommend Wednesday practice. Until the learner actually answers, the memory state remains unchanged.

Compare a transparent due-first policy with paced introductions against ranking by estimated recall benefit per minute and rolling-horizon optimization. A benefit model requires evidence for both outcomes of a future review. Without calibrated probabilities, present heuristic priorities as such. Open questions include weighting unseen cards, protecting overdue items from starvation, uncertainty in future availability, the cost of repetitions and when a plan can override a baseline. No objective formula, change threshold or override policy has been approved.

## Analytics and validation

| Evidence class | Intended measures | Interpretation |
| --- | --- | --- |
| Observed | Accepted attempts by grade, active time with coverage, unseen and introduced cards, overdue backlog, days studied, per-card outcomes and deck progress | Show the observation window, zone and denominator. Separate first answers and relearning. |
| Estimated now | Current retention, pace, weak areas and remaining effort | Identify sources, model revision, sample size, uncertainty and unavailable inputs. |
| Forecast | Retention at a chosen date, daily workload, preparation at the target and plan feasibility | State future study assumptions. Explain recommended workload adjustments and uncertainty. |

FSRS supplies a curve for estimated recall. SM-2 has no native equivalent. An estimator alongside SM-2, including one based on an FSRS projection, must be independently specified, attributed and validated before display. Report unavailable estimates explicitly. No arbitrary readiness percentage, exam success probability or algorithm ranking follows from these metrics.

1. Simulate synthetic learners and missed days to test invariants, sensitivity and failure cases. Simulation cannot prove real learner benefit.
2. Use chronological held-out histories. Predict before observing the answer. Measure probability calibration and Brier score or log loss for recall, and absolute errors and interval coverage for time estimates. Define the outcome and population before fitting. Check sparse decks, missing reviews and repeated attempts separately.
3. Validate prospectively against independent recall probes and recorded effort. Monitor calibration drift and subgroup errors. Historical observations reflect the serving policy. Comparing outcomes of alternative schedules requires a justified controlled study or equivalent causal design.

## HTTP contract

All paths below are relative to /api/v1/decks/{deckId}/planning. Use [shared conventions](README.md) with the owner's bearer token. No endpoint accepts user identity. Unknown or foreign decks and mismatched current goal IDs return 404. Invalid inputs return 400, stale versions and incompatible session retries return 409. Successful reads and PUTs return 200. No GET records business events.

| Path | Operation |
|---|---|
| GET /settings | Effective preferences and goal. Start at version 0, UTC, no budget or goal and unpaused. |
| PUT /settings | Replace zone, optional dailySeconds (1–86400, omitted or null removes it) and paused. |
| PUT /goal | Versioned CREATE, EDIT, REPLACE or CANCEL. Supply the active goalId except for CREATE. CANCEL takes no dates or policy. Other operations replace the target and after policy (default CONTINUE). Only NEXT_GOAL takes nextDate. |
| PUT /settlement | Persist elapsed boundaries once. No body. |
| GET /revisions | Committed history newest first. Pass size 1–100 (default 20), then before equal to the last version received. The cursor is exclusive. |
| GET /plan | Facts, pace estimates, conditional forecast, reasons, up to 50 initial tasks and 50 pending practice references. Only decks through 50000 live cards support planning. |
| PUT /sessions/{sessionId} | Send the plan revision with a new UUID. Follow the [learning protocol](learning.md) for resume, timing, grading and completion. |

Example sequence with dates relative to March 2026. PUT settings then goal, using the returned version for each next command. Use the actual returned digest from GET plan to open a session.

```json
{"version":0,"zone":"Europe/Warsaw","dailySeconds":900,"paused":false}
```

```json
{"version":1,"action":"CREATE","date":"2026-04-15","after":"NEXT_GOAL","nextDate":"2026-06-01"}
```

```json
{"revision":"0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"}
```

Use the ordinary learning session PUT for manual study, including while paused. If a preference write loses its response, reload settings and compare history before retrying. Reusing the old version cannot append a duplicate. See [synthetic validation](../simulations.md).


## Pace estimation

Pace.estimate (pace-1, experimental) consumes at most the latest 64 PLAUSIBLE observations per deck and kind in ascending server order, with attempt ID as tie-break. Ignore samples older than 30 elapsed days. Absence falls back to 40/15/10 seconds for NEW/DUE/PRACTICE. These explicit priors assume reading new material takes longer. Below five samples mark the estimate sparse.

Initialize E to the prior in milliseconds. Each observation x in [250,300000] updates E to E + 0.30 × (clamped x − E). Round once at output. With fewer than three preceding observations clamp at twice the prior. Otherwise use the previous five raw values or all available if fewer. Center m is the sorted middle (mean of the middle two for even sizes). MAD is the median of absolute differences from m. Clamp to m ± max(m/4, 4 × MAD). The quarter-center floor handles zero dispersion and allows small changes. Raw observations still enter the window so a sustained shift moves its center after three samples. Bounded integers and finite alpha in (0,1] avoid overflow and nonfinite output.

PaceTest checks a first 5 s review moving 15 to 12 s. After identical 10 s practice samples a 300 s spike contributes 12.5 s, moving the estimate to 10.75 s. These are point estimates with coverage metadata. They give no confidence interval. Selection and timing bias remain open.

## Adaptive selection

Planner.plan (hybrid-1) considers the remaining local day without a goal and through the exclusive cutoff with one. Generate one task per unseen card and one per assigned baseline before the horizon. Count future obligations separately. Only during the target date and two preceding local dates add cards due at or beyond cutoff if last reviewed before this window and weakness ≥ 0.5. Effective date for these is the start of the window. Example for Jan 10, a weak card last seen Jan 5 due Jan 14 becomes eligible Jan 8. After answering it the real baseline applies. Eligibility disappears on cancellation or expiry. No baseline write occurs during planning.

Sort due by oldest instant, then descending weakness and UUID. Append early reviews by weakness then UUID. Unseen ties use UUID. Start with review unless the last non-practice answer was a review. Give the other queue the next position. Then compare pressure divided by one plus slots already allocated to that queue. Pressure in milliseconds is review count times review cost, or introductions needed times new cost. Needed is all unseen in long-term mode or unseen divided by remaining calendar days rounded up. Ties favor review. For 10 unseen over five days at 40 s versus six reviews at 15 s, pressures are 80 and 90 s. After one each, review wins 45 to 40. This heuristic values larger outstanding effort and does not claim optimal recall.

Reserve estimated time for live practice first. Stop at the next task that exceeds today's remaining preference or at the session cap. Permit one task even on an exhausted budget. Pause suppresses selection. Work in ms sums count × pace by type (including known practice). Capacity equals unspent measured daily preference floored at zero plus full future daily preferences. Shortfall is positive excess or zero. With 40 s new and 15 s review against one second, shortage is 54 s (PlannerTest). Lack of budget, sparse relevant samples, partial time today or pause prevents a feasibility claim. Otherwise flag excess as infeasible and above 80% utilization as at risk to expose a narrow margin. This margin is experimental. Assume a single pass, constant pace and no additional failures, cycles or material. Shift the budget, extend the date or add sessions manually if necessary. No prediction of learning outcomes follows.

## Rolling horizon and execution

PlanService reads the owned deck at repeatable read. LearningEvidence reads live versions, progress, open unconsumed practice with matching content and progress, today's totals and three index-limited sample windows. A committed change invalidates the logical input immediately. Reconstruct the revision on demand with SHA-256 over deterministic deck, calendar date, policy, preferences, algorithm version, estimates, daily observations, pending practice and ordered card IDs, versions, sequences and due eligibility. There is no process-local cache or job to recover. Rollback restores the same representation. Unchanged input does not append history. Date changes re-evaluate debt, the rolling window and capacity. Under the deck write lock a new planned opening recomputes and compares the revision. Reject mismatches, empty selections and reuse as a manual opening with 409. Identical retries return the saved receipt. Card changes racing a read still face the ordinary offer and acceptance checks.

For SM-2 score ease e in hundredths by clamping (250 − e)/60 to [0,1]. At 220 the result is 0.5. For FSRS call Fsrs6.retrievability with complete elapsed days through the horizon. Use the larger of difficulty normalized from [1,10] to [0,1] and recall deficit multiplied by five capped at one. Thus 0.90 recall gives approximately 0.5. These thresholds label hard or at-risk material for selection only. No SM-2 probability or readiness metric exists.

Migration 012 attaches the opening decision to study_sessions. Each new review captures the last committed planning_history version under the same deck lock, even for manual sessions. Replay that checkpoint's expirations through reviewed_at to identify the actual period. A planned slot remains an explicit study choice across later preference changes, including pause. A changed algorithm, stale card, stale progress, completion or timeout still blocks new acceptance. Resume pending practice in its own session. Practice is never copied into another session. Some sessions may have a stale earlier item, so resume still checks the head.

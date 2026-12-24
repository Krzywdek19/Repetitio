# Scheduling contract and worked examples

**Proposed · Iteration 2 · Awaiting approval.** This is a mathematical specification for two deterministic daily schedulers. No scheduling code or dependency has been added. See [ADR 0007](../adr/0007-scheduling-strategies.md) for algorithm selection and migration.

## Inputs and outputs

An observation is a self-rating at a server-assigned UTC instant. A strategy receives its typed previous state or an explicit first observation, the rating, elapsed whole days and validated settings. It returns a new typed state and a positive interval. It never reads a clock or persists a change. The application adds the selected interval to the accepted instant.

| API rating | Learner's judgment | SM-2 quality q | FSRS grade G | Counts as recall |
| --- | --- | ---: | ---: | --- |
| `AGAIN` | Could not recall the answer | 2 | 1 | No |
| `HARD` | Correct with serious difficulty | 3 | 2 | Yes |
| `GOOD` | Correct with normal effort | 4 | 3 | Yes |
| `EASY` | Immediate, confident recall | 5 | 4 | Yes |

Record the original enum, never an implementation's ordinal. This is a deliberate four-button adaptation. It collapses SM-2's three failure grades into one. Difficulty in recalling a correct answer differs from forgetting it.

Use elapsed periods of 86,400 seconds measured from the preceding accepted review. Round elapsed days down. Preserve the time of day in UTC. Clamp output intervals to 1–36,500 days. No random jitter, sub-day learning steps or automatic same-session repeats. Thus even `AGAIN` consumes the session item. These policies are part of revision 1. Reject non-finite results, backwards time and unsupported state versions without writing a review.

## SM-2 · revision 1

Use the [original SuperMemo SM-2 description](https://super-memory.org/english/ol/sm2.htm) as the reference for the ease scale and interval progression. Persist consecutive successes `n`, algorithm interval `I` in days and ease `EF`. Start at `n = 0`, `I = 0`, `EF = 2.50`.

- On success, use the **previous** ease to compute the interval. Use 1 day for the first success, 6 for the second and `ceil(I × EF)` thereafter. Increment the streak and update ease using `max(1.30, EF + 0.10 − (5 − q) × (0.08 + (5 − q) × 0.02))`. Store ease as integer hundredths to avoid ceiling errors.
- On `AGAIN`, clear the streak, keep the learned ease and schedule 1 day. The next success starts the progression again. The original same-day remedial loop is excluded by the daily product policy.

**Example.** Three `GOOD` ratings yield 1, 6 and 15 days. Ease remains 2.50 because the increment for quality 4 is zero. A subsequent `HARD` yields `ceil(15 × 2.50) = 38` days, then reduces ease to 2.36. An `AGAIN` instead yields 1 day. A late review uses the prior SM-2 interval, without an extra lateness bonus.

SM-2 is the proposed default because its progression is easy to explain. Its interval depends on streak and ease. It has no adjustable target probability of recall.

## FSRS-6 · revision 1

Pin the [py-fsrs v6.3.4 scheduler](https://github.com/open-spaced-repetition/py-fsrs/blob/v6.3.4/fsrs/scheduler.py) as a numerical reference. Use its 21 default coefficients, with learning steps, relearning steps and fuzzing disabled. No Python runtime is proposed. Freeze the coefficients and reference fixtures with the implementation revision. This specifies FSRS-6 explicitly so a new upstream major version cannot silently change schedules.

Persist difficulty `D` in [1, 10] and stability `S` in days, with minimum 0.001. Retrievability `R` is computed when needed. It estimates the probability of successful recall after elapsed time `t`. Stability is the delay at which this curve predicts 90% recall.

For the pinned decay `d = −0.1542`, define `F = 0.90^(1/d) − 1`. The curve and its inverse are

- `R(t) = (1 + F × t / S)^d`
- `I(r) = S × (r^(1/d) − 1) / F` for target retention `r`.

On the first grade, use the grade-specific initial stability and the reference initial difficulty. On later reviews compute retrievability from the previous stability and actual delay. Use the reference recall or forgetting branch for stability, with the old difficulty and stability. Update difficulty using the reference damping and mean reversion. Preserve the reference short-term branch for zero elapsed days in numerical tests. Apply the inverse to the **updated** stability, round to nearest day with ties to even, then apply the interval bounds. Store full precision, rounding only for presentation and interval selection.

**Example.** On a new card `GOOD` gives `S = 2.3065` and `D ≈ 2.118104`. At a 0.90 target, the unrounded interval equals stability, so the card is due in 2 days. At 0.95 it is about 0.929 days, rounded to 1 day. At the two-day review, the previous curve gives `R ≈ 0.909493`. Another `GOOD` gives `S ≈ 10.964332` and an 11-day interval at 0.90.

A higher target generally means shorter delays and more reviews. This estimate is distinct from observed recall in statistics. The proposal uses fixed population parameters, without personal model training or any generative AI.

## Deterministic acceptance vectors

- Assert every first grade, repeated successes, lapse and recovery, ease floor, interval ceiling, very late answers, rounding ties and invalid inputs. Use exact integers for ratings, streaks and intervals.
- For FSRS compare stability and difficulty against fixed fixtures from the pinned release at each step. Use a documented relative or absolute tolerance of `1e-8` on unrounded values, with exact day outputs. The displayed approximations above are explanatory. Test both outcomes and `R(S) = 0.90`.
- Replay a mixed sequence with the same timestamps. Both strategies must reproduce their respective states even if only one supplied each live due date. Never train or fetch coefficients during tests.
- With a fixed clock, a card due at `2026-01-03T10:00:00Z` is excluded one microsecond before and included exactly at that instant. Verify that changing the host time zone leaves the outcome unchanged.

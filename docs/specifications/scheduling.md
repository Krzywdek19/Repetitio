# Scheduling contract and worked examples

**Implemented domain rules.** [ADR 0007](../adr/0007-scheduling-strategies.md) defines parallel projections. The [registry](../../backend/src/main/java/pl/exceptionhandled/repetitio/learning/domain/Schedulers.java) resolves SM2 `sm2-1` and FSRS `fsrs6-1`. Policy `daily-1` governs observation eligibility and intervals. State schema 1 stores both projections at the same sequence.

## Inputs and outputs

Each strategy consumes the same accepted observations in sequence. Supply the rating, attempt identity and kind, actual UTC instant, prior typed state and last applicable observation time, plus versioned parameters. A strategy returns its next typed state and candidate interval for an eligible observation. An ineligible observation advances the processed sequence without manufacturing a long-term transition. Only the selected result determines the baseline. A [planner](planning.md) may separately prioritize work. Neither scheduled date substitutes for the real observation time.

| API rating | Learner's judgment | SM-2 quality q | FSRS grade G | Counts as recall |
| --- | --- | ---: | ---: | --- |
| `AGAIN` | Could not recall the answer | 2 | 1 | No |
| `HARD` | Correct with serious difficulty | 3 | 2 | Yes |
| `GOOD` | Correct with normal effort | 4 | 3 | Yes |
| `EASY` | Immediate, confident recall | 5 | 4 | Yes |

| Strategy | Input to an eligible transition | Typed state returned | Candidate baseline |
| --- | --- | --- | --- |
| SM-2 | Quality q, prior streak, ease and interval | Updated streak, ease and interval | Integer days from actual review time |
| FSRS-6 | Grade G, actual elapsed days, prior D and S, pinned weights and target retention | Updated D and S | Invert the updated recall curve for the target |

Record the original enum, never an implementation's ordinal. This is a deliberate four-button adaptation. It collapses SM-2's three failure grades into one. Difficulty in recalling a correct answer differs from forgetting it.

## Short steps and long intervals

[Session policy](learning.md#queue-and-session-lifecycle) decides when to show a forgotten card again. Its waiting time is separate from the baseline interval. Store every accepted attempt and its timestamp. Never count an HTTP retry as an observation. Practice advances the shared sequence and the FSRS model. SM-2 keeps its state and prior daily anchor during practice. FSRS uses zero days for any elapsed duration shorter than a full day, even across midnight. An initial offer always advances both models.

The daily profile uses complete 86,400-second periods since the previous applicable actual review and a baseline range of 1–36,500 days. No jitter. This range does not constrain the session queue. Reject invalid parameters, non-finite results, backwards time and incompatible state safely. Use stable sequence numbers to break timestamp ties.

## SM-2 profile

Use the [original SuperMemo SM-2 description](https://super-memory.org/english/ol/sm2.htm) as the reference for the ease scale and interval progression. Persist consecutive successes `n`, algorithm interval `I` in days and ease `EF`. Start at `n = 0`, `I = 0`, `EF = 2.50`.

- On success, use the **previous** ease to compute the interval. Use 1 day for the first success, 6 for the second and `ceil(I × EF)` thereafter. Increment the streak and update ease using `max(1.30, EF + 0.10 − (5 − q) × (0.08 + (5 − q) × 0.02))`. Store ease as integer hundredths to avoid ceiling errors.
- On `AGAIN`, clear the streak, keep the learned ease and schedule 1 day. The next success starts the progression again. This daily example leaves separate session practice to the short-step policy.

**Example.** Three `GOOD` ratings yield 1, 6 and 15 days. Ease remains 2.50 because the increment for quality 4 is zero. A subsequent `HARD` yields `ceil(15 × 2.50) = 38` days, then reduces ease to 2.36. An `AGAIN` instead yields 1 day. A late review uses the prior SM-2 interval, without an extra lateness bonus.

SM-2 is the default because its progression is easy to explain. Its interval depends on streak and ease. It has no adjustable target probability of recall.

## FSRS-6 profile

Pin the [py-fsrs v6.3.4 scheduler](https://github.com/open-spaced-repetition/py-fsrs/blob/v6.3.4/fsrs/scheduler.py) as a numerical reference. For the long-interval reference fixtures use its 21 default coefficients with library learning steps, relearning steps and fuzzing disabled. Repetitio controls its own session queue. No Python runtime is required. Freeze the coefficients and reference fixtures with the implementation revision. This specifies FSRS-6 explicitly so a new upstream major version cannot silently change schedules.

Persist difficulty `D` in [1, 10] and stability `S` in days, with minimum 0.001. Retrievability `R` is computed when needed. It estimates the probability of successful recall after elapsed time `t`. Stability is the delay at which this curve predicts 90% recall.

For the pinned decay `d = −0.1542`, define `F = 0.90^(1/d) − 1`. The curve and its inverse are

- `R(t) = (1 + F × t / S)^d`
- `I(r) = S × (r^(1/d) − 1) / F` for target retention `r`.

For an eligible first grade G, use `S = max(0.001, w[G−1])` and `D = clamp(w4 − exp(w5 × (G−1)) + 1, 1, 10)`. Indices start at zero. In the [pinned transition equations](https://github.com/open-spaced-repetition/py-fsrs/blob/v6.3.4/fsrs/scheduler.py#L638-L736), w6–7 control difficulty change and reversion, w8–10 recall growth, w11–14 lapse response, w15–16 hard and easy modifiers, w17–19 short-term response and w20 the magnitude of decay.

For clarity, the reference zero-day factor is `exp(w17 × (G − 3 + w18)) × S^(−w19)`. Multiply stability by that factor, flooring the factor at one for successful grades and clamping resulting stability to its minimum. Apply this branch to all subsequent observations with zero elapsed days.

For positive elapsed days, the reference uses the following stability candidates with old D, S and R.

- Successful recall uses `S × [1 + exp(w8) × (11 − D) × S^(−w9) × expm1((1 − R) × w10) × H × E]`. H is w15 only for HARD and E is w16 only for EASY. Otherwise each is one.
- Forgetting uses the smaller of `w11 × D^(−w12) × ((S + 1)^w13 − 1) × exp((1 − R) × w14)` and `S / exp(w17 × w18)`. Apply the stability floor.
- For either subsequent branch, including the short-term case, damp the change to `D* = D − w6 × (G − 3) × (10 − D) / 9`. Blend `w7 × D0(4) + (1 − w7) × D*` and clamp to [1, 10]. Use the **unclamped** initial easy difficulty for D0(4).

Use stable `log1p` and `expm1` forms near zero and check rounding against the pinned fixtures. Require positive finite stability and a target strictly between zero and one. Apply the inverse to the **updated** stability, round to nearest day with ties to even, then apply the interval bounds. Store full precision, rounding only for presentation and interval selection.

**Example.** On a new card `GOOD` gives `S = 2.3065` and `D ≈ 2.118104`. At a 0.90 target, the unrounded interval equals stability, so the card is due in 2 days. At 0.95 it is about 0.929 days, rounded to 1 day. At the two-day review, the previous curve gives `R ≈ 0.909493`. Another `GOOD` gives `S ≈ 10.964332` and an 11-day interval at 0.90.

A higher target generally means shorter delays and more reviews. This estimate is distinct from observed recall in statistics. The implementation uses fixed population parameters, without personal model training or any generative AI.

## Reference verification

The final review ran the Java registry against the published Python package `fsrs==6.3.4`, with learning steps, relearning steps and fuzzing disabled. Across all 18 two-decimal retention settings, 32 sequences of 64 observations each gave 36,864 identical integer intervals. Maximum absolute difficulty error was below 7e-15. Maximum stability error divided by max(1, reference stability) was below 1e-14.

For reproduction, use one java.util.Random seeded with 1701. Iterate targets from 80 through 97 percent and reset the card for each zero-based sequence index i. Use first grade 1 + (i mod 4). For every subsequent step draw a uniform index into elapsed seconds [0, 60, 86399, 86400, 86401, 172800, 604800, 7776000, 31536000], then grade 1 + nextInt(4). Start at 2026-03-28T23:59:30Z. Pass identical actual instants and grades to both models. Check unrounded memory values and exact days from the observation instant. The comparison covers the FSRS model independently from the application queue.

## Deterministic acceptance vectors

[Sm2Test](../../backend/src/test/java/pl/exceptionhandled/repetitio/learning/domain/Sm2Test.java) covers all six native grades, prior ease, lapse and restart, integer ceilings and invalid input.

[Fsrs6Test](../../backend/src/test/java/pl/exceptionhandled/repetitio/learning/domain/Fsrs6Test.java) uses fixed values computed independently from the direct power equations of py-fsrs v6.3.4. It checks all first grades and a sequence starting with grade 3, then delayed grades 3, 2, 4 and 1, all four zero-day grades and a late recall. These fixtures test the numerical model independently of product policy. Remaining acceptance criteria follow.

- Assert every first grade, repeated successes, lapse and recovery, ease floor, interval ceiling, very late answers, rounding ties and invalid inputs. Use exact integers for ratings, streaks and intervals.
- For FSRS compare stability and difficulty against fixed fixtures from the pinned release at each step. Use a documented relative or absolute tolerance of `1e-8` on unrounded values, with exact day outputs. The displayed approximations above are explanatory. Test both outcomes and `R(S) = 0.90`.
- Replay a mixed sequence with identical timestamps, sequence order, eligibility rules and parameters. Both strategies must reproduce their respective states even if only one supplied each live due date. Never train or fetch coefficients during tests.
- With a fixed clock, a card due at `2026-01-03T10:00:00Z` is excluded one microsecond before and included exactly at that instant. Verify that changing the host time zone leaves the outcome unchanged.

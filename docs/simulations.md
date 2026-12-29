# Synthetic validation of hybrid-2 and pace-1

From `backend/` run `sh ./mvnw -o -B -Dtest=SimulationTest test` with JDK 21. Pure Java, no services. These are experimental engineering checks. They measure neither educational benefit nor exam success.

## Estimator selection

120 predictions precede observations, initially 15000 ms, uniform integer noise ±3000 ms, 220000 ms spike at zero-based index 9 and every 23 steps thereafter. Training seed 103 doubles the latent duration after 60 observations. Validation seed 3187 drops it to 8000 ms. Compare with arithmetic mean over at most the latest 64 observations and plain EWMA initialized at 15000 ms. Error equals predicted minus latent milliseconds. MAE averages absolute errors, median takes their midpoint, RMSE takes the square root of the mean squared errors. For errors −3 and 4 these give 3.5, 3.5 and approximately 3.54 ms. No empty series. The [estimator](specifications/planning.md#pace-estimation) uses window 5 and alpha 0.30 for the lowest training MAE. Compared with window 9, training MAE falls from 1258 to 1099 ms and held-out MAE from 977 to 907 ms. Other objectives differ, including smaller median error for a slower update. The chosen prior and minimum coverage are assumptions.

| Seed | Window | Alpha | Mean MAE | EWMA MAE | Guarded MAE | Median absolute | RMSE |
|---|---|---|---|---|---|---|---|
| 103 | 5 | 0.15 | 6196 | 7442 | 1227 | 523 | 2726 |
| 103 | 5 | 0.30 | 6196 | 8140 | 1099 | 688 | 2165 |
| 103 | 5 | 0.50 | 6196 | 8921 | 1173 | 892 | 2005 |
| 103 | 9 | 0.15 | 6196 | 7442 | 1346 | 503 | 3017 |
| 103 | 9 | 0.30 | 6196 | 8140 | 1258 | 699 | 2553 |
| 103 | 9 | 0.50 | 6196 | 8921 | 1348 | 903 | 2448 |
| 103 | 15 | 0.15 | 6196 | 7442 | 1325 | 518 | 2941 |
| 103 | 15 | 0.30 | 6196 | 8140 | 1233 | 698 | 2424 |
| 103 | 15 | 0.50 | 6196 | 8921 | 1321 | 900 | 2271 |
| 3187 | 5 | 0.15 | 11096 | 9183 | 959 | 700 | 1499 |
| 3187 | 5 | 0.30 | 11096 | 9228 | 907 | 689 | 1330 |
| 3187 | 5 | 0.50 | 11096 | 9413 | 1039 | 880 | 1400 |
| 3187 | 9 | 0.15 | 11096 | 9183 | 1030 | 740 | 1579 |
| 3187 | 9 | 0.30 | 11096 | 9228 | 977 | 730 | 1419 |
| 3187 | 9 | 0.50 | 11096 | 9413 | 1108 | 895 | 1504 |
| 3187 | 15 | 0.15 | 11096 | 9183 | 996 | 746 | 1545 |
| 3187 | 15 | 0.30 | 11096 | 9228 | 943 | 743 | 1374 |
| 3187 | 15 | 0.50 | 11096 | 9413 | 1080 | 880 | 1447 |

## Policy comparison

Seed 8723 starts Jan 1 2026 at 10 UTC. Run each trajectory twice with exact equality. One daily batch for 14 days (short uses three), 240 s per day, 100 cards initially half due, uniform age 0–7 days, seeded uniform weakness. Compare oldest-first, a 60% review cap with spillover to new, and the production selector. Each may exceed budget for a first task. Synthetic successful answers set six days and weakness 0.2. Failures in the failures scenario have a 50% chance and set one day and weakness 1. This proxy omits within-session practice and real memory transitions. Times start at 40/15 s with ±3 s noise. Drift is one second per day, step is +20 after day five. Missing and invalid samples do not enter the estimator. See SimulationTest.run for exact overrides. The early scenario uses ten weak cards due after cutoff. Only hybrid selects them. Use a separate deterministic draw keyed by day and card for time noise and failure so that policy ordering cannot change the random outcome for the same card and day. Count ending debt before the exclusive midnight cutoff. These paired results supersede the sequence-dependent results at 4fad3ef.

Columns show introductions, reviews, ending debt, maximum observed age in days, remaining debt plus unseen, actual and available seconds, summed daily excess seconds, summed absolute prediction error in seconds, number of changed selections including initial, total repeated IDs across adjacent selections and input cards processed. Overlap includes the effect of completed work. Fixed and hybrid reduce starvation of new cards in debt, at the cost of more debt. In regular study due-first leaves zero reviews pending against 32 for hybrid. No general superiority follows.

| Scenario | Strategy | New | Reviews | Debt | Age | Left | Used | Budget | Excess | Error | Changes | Repeat | Inputs |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| regular | DUE_FIRST | 24 | 146 | 0 | 7 | 26 | 3173 | 3360 | 3 | 302 | 14 | 0 | 1400 |
| regular | FIXED | 29 | 122 | 14 | 8 | 35 | 3038 | 3360 | 0 | 281 | 14 | 0 | 1400 |
| regular | HYBRID | 42 | 98 | 32 | 8 | 40 | 3150 | 3360 | 15 | 276 | 14 | 0 | 1400 |
| faster | DUE_FIRST | 50 | 149 | 0 | 7 | 0 | 2835 | 3360 | 0 | 405 | 14 | 0 | 1400 |
| faster | FIXED | 50 | 143 | 0 | 8 | 0 | 2795 | 3360 | 0 | 375 | 14 | 0 | 1400 |
| faster | HYBRID | 50 | 136 | 0 | 8 | 0 | 2683 | 3360 | 0 | 375 | 14 | 0 | 1400 |
| slower | DUE_FIRST | 13 | 127 | 9 | 7 | 46 | 3297 | 3360 | 57 | 288 | 14 | 0 | 1400 |
| slower | FIXED | 27 | 94 | 34 | 8 | 57 | 3218 | 3360 | 36 | 276 | 14 | 0 | 1400 |
| slower | HYBRID | 34 | 85 | 40 | 8 | 56 | 3321 | 3360 | 46 | 251 | 14 | 0 | 1400 |
| missed | DUE_FIRST | 7 | 120 | 0 | 8 | 43 | 2112 | 3360 | 44 | 219 | 12 | 33 | 1400 |
| missed | FIXED | 18 | 83 | 23 | 9 | 55 | 1975 | 3360 | 0 | 168 | 9 | 57 | 1400 |
| missed | HYBRID | 27 | 59 | 43 | 10 | 66 | 2007 | 3360 | 3 | 155 | 12 | 46 | 1400 |
| debt | DUE_FIRST | 0 | 216 | 410 | 17 | 910 | 3252 | 3360 | 22 | 367 | 14 | 0 | 14000 |
| debt | FIXED | 28 | 123 | 464 | 19 | 936 | 2989 | 3360 | 0 | 264 | 14 | 0 | 14000 |
| debt | HYBRID | 40 | 102 | 488 | 19 | 948 | 3158 | 3360 | 8 | 267 | 14 | 0 | 14000 |
| new | DUE_FIRST | 50 | 71 | 0 | 7 | 940 | 3097 | 3360 | 22 | 220 | 14 | 0 | 14000 |
| new | FIXED | 51 | 66 | 5 | 7 | 944 | 3070 | 3360 | 30 | 222 | 14 | 0 | 14000 |
| new | HYBRID | 70 | 14 | 44 | 10 | 964 | 3022 | 3360 | 0 | 150 | 14 | 0 | 14000 |
| short | DUE_FIRST | 0 | 46 | 4 | 7 | 54 | 710 | 720 | 0 | 78 | 3 | 0 | 300 |
| short | FIXED | 6 | 27 | 23 | 8 | 67 | 667 | 720 | 0 | 50 | 3 | 0 | 300 |
| short | HYBRID | 14 | 10 | 40 | 9 | 76 | 708 | 720 | 6 | 52 | 3 | 0 | 300 |
| longTerm | DUE_FIRST | 24 | 146 | 0 | 7 | 26 | 3173 | 3360 | 3 | 302 | 14 | 0 | 1400 |
| longTerm | FIXED | 29 | 122 | 14 | 8 | 35 | 3038 | 3360 | 0 | 281 | 14 | 0 | 1400 |
| longTerm | HYBRID | 50 | 83 | 26 | 13 | 26 | 3255 | 3360 | 34 | 252 | 14 | 0 | 1400 |
| edit | DUE_FIRST | 24 | 146 | 0 | 7 | 26 | 3173 | 3360 | 3 | 302 | 14 | 0 | 1400 |
| edit | FIXED | 29 | 122 | 14 | 8 | 35 | 3038 | 3360 | 0 | 281 | 14 | 0 | 1400 |
| edit | HYBRID | 45 | 98 | 32 | 8 | 37 | 3240 | 3360 | 20 | 261 | 14 | 0 | 1400 |
| budget | DUE_FIRST | 50 | 172 | 0 | 7 | 0 | 4588 | 6600 | 1 | 392 | 14 | 0 | 1400 |
| budget | FIXED | 50 | 164 | 0 | 8 | 0 | 4472 | 6600 | 0 | 379 | 14 | 0 | 1400 |
| budget | HYBRID | 50 | 169 | 0 | 8 | 0 | 4512 | 6600 | 14 | 362 | 14 | 0 | 1400 |
| added | DUE_FIRST | 24 | 146 | 0 | 7 | 106 | 3173 | 3360 | 3 | 302 | 14 | 0 | 2120 |
| added | FIXED | 29 | 122 | 14 | 8 | 115 | 3038 | 3360 | 0 | 281 | 14 | 0 | 2120 |
| added | HYBRID | 54 | 63 | 61 | 8 | 137 | 3118 | 3360 | 14 | 213 | 14 | 0 | 2120 |
| tiny | DUE_FIRST | 0 | 14 | 44 | 19 | 94 | 232 | 70 | 162 | 21 | 14 | 0 | 1400 |
| tiny | FIXED | 0 | 14 | 44 | 19 | 94 | 232 | 70 | 162 | 21 | 14 | 0 | 1400 |
| tiny | HYBRID | 7 | 7 | 51 | 20 | 94 | 384 | 70 | 314 | 22 | 14 | 0 | 1400 |
| missing | DUE_FIRST | 26 | 149 | 0 | 7 | 24 | 3284 | 3360 | 40 | 303 | 14 | 0 | 1400 |
| missing | FIXED | 30 | 122 | 14 | 8 | 34 | 3061 | 3360 | 0 | 277 | 14 | 0 | 1400 |
| missing | HYBRID | 43 | 101 | 30 | 8 | 37 | 3248 | 3360 | 24 | 253 | 14 | 0 | 1400 |
| invalid | DUE_FIRST | 26 | 149 | 0 | 7 | 24 | 3284 | 3360 | 40 | 303 | 14 | 0 | 1400 |
| invalid | FIXED | 30 | 122 | 14 | 8 | 34 | 3061 | 3360 | 0 | 277 | 14 | 0 | 1400 |
| invalid | HYBRID | 43 | 101 | 30 | 8 | 37 | 3248 | 3360 | 24 | 253 | 14 | 0 | 1400 |
| outlier | DUE_FIRST | 24 | 146 | 0 | 7 | 26 | 3425 | 3360 | 234 | 554 | 14 | 0 | 1400 |
| outlier | FIXED | 29 | 122 | 14 | 8 | 35 | 3295 | 3360 | 213 | 530 | 14 | 0 | 1400 |
| outlier | HYBRID | 42 | 98 | 32 | 8 | 40 | 3407 | 3360 | 255 | 529 | 14 | 0 | 1400 |
| shift | DUE_FIRST | 16 | 107 | 30 | 7 | 64 | 3559 | 3360 | 405 | 569 | 14 | 0 | 1400 |
| shift | FIXED | 22 | 82 | 42 | 8 | 70 | 3139 | 3360 | 180 | 388 | 14 | 0 | 1400 |
| shift | HYBRID | 28 | 81 | 44 | 8 | 66 | 3439 | 3360 | 206 | 410 | 14 | 0 | 1400 |
| failures | DUE_FIRST | 3 | 200 | 2 | 7 | 49 | 3172 | 3360 | 2 | 344 | 14 | 56 | 1400 |
| failures | FIXED | 28 | 124 | 40 | 8 | 62 | 3020 | 3360 | 0 | 264 | 14 | 0 | 1400 |
| failures | HYBRID | 38 | 113 | 50 | 8 | 62 | 3256 | 3360 | 37 | 273 | 14 | 0 | 1400 |
| pause | DUE_FIRST | 18 | 104 | 0 | 7 | 32 | 2293 | 3360 | 17 | 224 | 11 | 0 | 1400 |
| pause | FIXED | 20 | 90 | 3 | 10 | 33 | 2191 | 3360 | 0 | 198 | 11 | 0 | 1400 |
| pause | HYBRID | 32 | 68 | 27 | 10 | 45 | 2306 | 3360 | 23 | 193 | 11 | 0 | 1400 |
| large | DUE_FIRST | 0 | 215 | 4908 | 20 | 9908 | 3234 | 3360 | 18 | 389 | 14 | 0 | 140000 |
| large | FIXED | 28 | 125 | 4962 | 20 | 9934 | 3031 | 3360 | 2 | 295 | 14 | 0 | 140000 |
| large | HYBRID | 40 | 107 | 4986 | 20 | 9946 | 3205 | 3360 | 29 | 284 | 14 | 0 | 140000 |
| early | DUE_FIRST | 0 | 0 | 0 | 0 | 0 | 0 | 3360 | 0 | 0 | 0 | 0 | 140 |
| early | FIXED | 0 | 0 | 0 | 0 | 0 | 0 | 3360 | 0 | 0 | 0 | 0 | 140 |
| early | HYBRID | 0 | 10 | 0 | 0 | 0 | 145 | 3360 | 0 | 15 | 2 | 0 | 140 |

## Cost

Seed 2718, single local un-warmed selection for 100, 1000, 10000 and 50000 random due cards took 0.16, 0.53, 4.64 and 28.64 ms respectively. Sorting costs O(n log n) time and O(n) space. This excludes SQL, hashing, serialization and contention. No latency guarantee. Validate representative real histories prospectively before tuning for learner outcomes.

The simulator supplies synthetic weakness directly. PlannerTest separately verifies both production scoring functions at the inclusive threshold.

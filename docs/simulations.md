# Synthetic validation of hybrid-1 and pace-1

Run `./mvnw -o -B -Dtest=SimulationTest test` with JDK 21. Pure Java, no services. These are experimental engineering checks. They measure neither educational benefit nor exam success.

## Estimator selection

120 predictions precede observations, initially 15000 ms, uniform integer noise ±3000 ms, 220000 ms spike at zero-based index 9 and every 23 steps thereafter. Training seed 103 doubles the latent duration after 60 observations. Validation seed 3187 drops it to 8000 ms. Compare with cumulative arithmetic mean and plain EWMA initialized at 15000 ms. Error equals predicted minus latent milliseconds. MAE averages absolute errors, median takes their midpoint, RMSE takes the square root of the mean squared errors. For errors −3 and 4 these give 3.5, 3.5 and approximately 3.54 ms. No empty series. The [estimator](specifications/planning.md#pace-estimation) uses window 5 and alpha 0.30 for the lowest training MAE. Compared with window 9, training MAE falls from 1258 to 1099 ms and held-out MAE from 977 to 907 ms. Other objectives differ, including smaller median error for a slower update. The chosen prior and minimum coverage are assumptions.

| Seed | Window | Alpha | Mean MAE | EWMA MAE | Guarded MAE | Median absolute | RMSE |
|---|---|---|---|---|---|---|---|
| 103 | 5 | 0.15 | 5425 | 7442 | 1227 | 523 | 2726 |
| 103 | 5 | 0.30 | 5425 | 8140 | 1099 | 688 | 2165 |
| 103 | 5 | 0.50 | 5425 | 8921 | 1173 | 892 | 2005 |
| 103 | 9 | 0.15 | 5425 | 7442 | 1346 | 503 | 3017 |
| 103 | 9 | 0.30 | 5425 | 8140 | 1258 | 699 | 2553 |
| 103 | 9 | 0.50 | 5425 | 8921 | 1348 | 903 | 2448 |
| 103 | 15 | 0.15 | 5425 | 7442 | 1325 | 518 | 2941 |
| 103 | 15 | 0.30 | 5425 | 8140 | 1233 | 698 | 2424 |
| 103 | 15 | 0.50 | 5425 | 8921 | 1321 | 900 | 2271 |
| 3187 | 5 | 0.15 | 11655 | 9183 | 959 | 700 | 1499 |
| 3187 | 5 | 0.30 | 11655 | 9228 | 907 | 689 | 1330 |
| 3187 | 5 | 0.50 | 11655 | 9413 | 1039 | 880 | 1400 |
| 3187 | 9 | 0.15 | 11655 | 9183 | 1030 | 740 | 1579 |
| 3187 | 9 | 0.30 | 11655 | 9228 | 977 | 730 | 1419 |
| 3187 | 9 | 0.50 | 11655 | 9413 | 1108 | 895 | 1504 |
| 3187 | 15 | 0.15 | 11655 | 9183 | 996 | 746 | 1545 |
| 3187 | 15 | 0.30 | 11655 | 9228 | 943 | 743 | 1374 |
| 3187 | 15 | 0.50 | 11655 | 9413 | 1080 | 880 | 1447 |

## Policy comparison

Seed 8723 starts Jan 1 2026 at 10 UTC. Run each trajectory twice with exact equality. One daily batch for 14 days (short uses three), 240 s per day, 100 cards initially half due, uniform age 0–7 days, seeded uniform weakness. Compare oldest-first, a 60% review cap with spillover to new, and the production selector. Each may exceed budget for a first task. Synthetic successful answers set six days and weakness 0.2. Failures in the failures scenario have a 50% chance and set one day and weakness 1. This proxy omits within-session practice and real memory transitions. Times start at 40/15 s with ±3 s noise. Drift is one second per day, step is +20 after day five. Missing and invalid samples do not enter the estimator. See SimulationTest.run for exact overrides. Randomness is reproducible, different selections consume different draws.

Columns show introductions, reviews, ending debt, maximum observed age in days, remaining debt plus unseen, actual and available seconds, summed daily excess seconds, summed absolute prediction error in seconds, number of changed selections including initial, total repeated IDs across adjacent selections and input cards processed. Overlap includes the effect of completed work. Fixed and hybrid reduce starvation of new cards in debt, at the cost of more debt. In regular study due-first leaves only two reviews pending against 34 for hybrid. No general superiority follows.

| Scenario | Strategy | New | Reviews | Debt | Age | Left | Used | Budget | Excess | Error | Changes | Repeat | Inputs |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| regular | DUE_FIRST | 26 | 148 | 2 | 7 | 26 | 3239 | 3360 | 29 | 298 | 14 | 0 | 1400 |
| regular | FIXED | 30 | 124 | 12 | 8 | 32 | 3027 | 3360 | 0 | 291 | 14 | 0 | 1400 |
| regular | HYBRID | 44 | 99 | 34 | 8 | 40 | 3216 | 3360 | 15 | 253 | 14 | 0 | 1400 |
| faster | DUE_FIRST | 50 | 154 | 0 | 7 | 0 | 2862 | 3360 | 0 | 426 | 14 | 0 | 1400 |
| faster | FIXED | 50 | 145 | 0 | 8 | 0 | 2764 | 3360 | 0 | 388 | 14 | 0 | 1400 |
| faster | HYBRID | 50 | 138 | 0 | 8 | 0 | 2686 | 3360 | 0 | 380 | 14 | 0 | 1400 |
| slower | DUE_FIRST | 15 | 131 | 9 | 7 | 44 | 3396 | 3360 | 126 | 311 | 14 | 0 | 1400 |
| slower | FIXED | 29 | 96 | 35 | 8 | 56 | 3302 | 3360 | 40 | 255 | 14 | 0 | 1400 |
| slower | HYBRID | 34 | 84 | 41 | 8 | 57 | 3276 | 3360 | 42 | 243 | 14 | 0 | 1400 |
| missed | DUE_FIRST | 8 | 122 | 0 | 8 | 42 | 2122 | 3360 | 23 | 229 | 12 | 34 | 1400 |
| missed | FIXED | 18 | 83 | 24 | 9 | 56 | 1942 | 3360 | 0 | 177 | 9 | 55 | 1400 |
| missed | HYBRID | 27 | 61 | 43 | 10 | 66 | 1966 | 3360 | 0 | 169 | 12 | 46 | 1400 |
| debt | DUE_FIRST | 0 | 217 | 407 | 17 | 907 | 3234 | 3360 | 51 | 403 | 14 | 0 | 14000 |
| debt | FIXED | 28 | 127 | 461 | 19 | 933 | 3008 | 3360 | 2 | 293 | 14 | 0 | 14000 |
| debt | HYBRID | 40 | 103 | 489 | 19 | 949 | 3140 | 3360 | 13 | 253 | 14 | 0 | 14000 |
| new | DUE_FIRST | 51 | 73 | 0 | 7 | 939 | 3151 | 3360 | 11 | 252 | 14 | 0 | 14000 |
| new | FIXED | 51 | 66 | 5 | 7 | 944 | 3042 | 3360 | 6 | 230 | 14 | 0 | 14000 |
| new | HYBRID | 70 | 14 | 44 | 10 | 964 | 3024 | 3360 | 0 | 156 | 14 | 0 | 14000 |
| short | DUE_FIRST | 0 | 50 | 0 | 7 | 50 | 729 | 720 | 18 | 98 | 3 | 0 | 300 |
| short | FIXED | 6 | 28 | 22 | 8 | 66 | 639 | 720 | 0 | 62 | 3 | 0 | 300 |
| short | HYBRID | 13 | 10 | 40 | 9 | 77 | 666 | 720 | 1 | 47 | 3 | 0 | 300 |
| longTerm | DUE_FIRST | 26 | 148 | 2 | 7 | 26 | 3239 | 3360 | 29 | 298 | 14 | 0 | 1400 |
| longTerm | FIXED | 30 | 124 | 12 | 8 | 32 | 3027 | 3360 | 0 | 291 | 14 | 0 | 1400 |
| longTerm | HYBRID | 50 | 84 | 26 | 13 | 26 | 3231 | 3360 | 35 | 233 | 14 | 0 | 1400 |
| edit | DUE_FIRST | 26 | 148 | 2 | 7 | 26 | 3239 | 3360 | 29 | 298 | 14 | 0 | 1400 |
| edit | FIXED | 30 | 124 | 12 | 8 | 32 | 3027 | 3360 | 0 | 291 | 14 | 0 | 1400 |
| edit | HYBRID | 44 | 94 | 35 | 9 | 41 | 3137 | 3360 | 6 | 246 | 14 | 0 | 1400 |
| budget | DUE_FIRST | 50 | 177 | 0 | 7 | 0 | 4625 | 6600 | 29 | 416 | 14 | 0 | 1400 |
| budget | FIXED | 50 | 166 | 0 | 8 | 0 | 4466 | 6600 | 13 | 367 | 14 | 0 | 1400 |
| budget | HYBRID | 50 | 168 | 0 | 8 | 0 | 4492 | 6600 | 0 | 392 | 14 | 0 | 1400 |
| added | DUE_FIRST | 26 | 148 | 2 | 7 | 106 | 3239 | 3360 | 29 | 298 | 14 | 0 | 2120 |
| added | FIXED | 30 | 124 | 12 | 8 | 112 | 3027 | 3360 | 0 | 291 | 14 | 0 | 2120 |
| added | HYBRID | 55 | 63 | 62 | 8 | 137 | 3120 | 3360 | 4 | 222 | 14 | 0 | 2120 |
| tiny | DUE_FIRST | 0 | 14 | 44 | 19 | 94 | 213 | 70 | 143 | 28 | 14 | 0 | 1400 |
| tiny | FIXED | 0 | 14 | 44 | 19 | 94 | 213 | 70 | 143 | 28 | 14 | 0 | 1400 |
| tiny | HYBRID | 7 | 7 | 51 | 20 | 94 | 388 | 70 | 318 | 25 | 14 | 0 | 1400 |
| missing | DUE_FIRST | 26 | 149 | 0 | 7 | 24 | 3251 | 3360 | 26 | 300 | 14 | 0 | 1400 |
| missing | FIXED | 30 | 122 | 14 | 8 | 34 | 2998 | 3360 | 0 | 260 | 14 | 0 | 1400 |
| missing | HYBRID | 43 | 101 | 30 | 8 | 37 | 3206 | 3360 | 8 | 241 | 14 | 0 | 1400 |
| invalid | DUE_FIRST | 26 | 149 | 0 | 7 | 24 | 3251 | 3360 | 26 | 300 | 14 | 0 | 1400 |
| invalid | FIXED | 30 | 122 | 14 | 8 | 34 | 2998 | 3360 | 0 | 260 | 14 | 0 | 1400 |
| invalid | HYBRID | 43 | 101 | 30 | 8 | 37 | 3206 | 3360 | 8 | 241 | 14 | 0 | 1400 |
| outlier | DUE_FIRST | 26 | 148 | 1 | 7 | 25 | 3472 | 3360 | 259 | 541 | 14 | 0 | 1400 |
| outlier | FIXED | 30 | 124 | 12 | 8 | 32 | 3283 | 3360 | 246 | 547 | 14 | 0 | 1400 |
| outlier | HYBRID | 43 | 96 | 33 | 8 | 40 | 3358 | 3360 | 224 | 488 | 14 | 0 | 1400 |
| shift | DUE_FIRST | 18 | 108 | 32 | 7 | 64 | 3593 | 3360 | 460 | 642 | 14 | 0 | 1400 |
| shift | FIXED | 23 | 85 | 43 | 8 | 70 | 3185 | 3360 | 226 | 443 | 14 | 0 | 1400 |
| shift | HYBRID | 28 | 81 | 44 | 8 | 66 | 3407 | 3360 | 189 | 405 | 14 | 0 | 1400 |
| failures | DUE_FIRST | 4 | 210 | 0 | 7 | 46 | 3271 | 3360 | 38 | 395 | 14 | 65 | 1400 |
| failures | FIXED | 28 | 131 | 42 | 8 | 64 | 3053 | 3360 | 0 | 301 | 14 | 0 | 1400 |
| failures | HYBRID | 36 | 118 | 55 | 8 | 69 | 3178 | 3360 | 7 | 295 | 14 | 0 | 1400 |
| pause | DUE_FIRST | 18 | 106 | 0 | 7 | 32 | 2284 | 3360 | 23 | 222 | 11 | 0 | 1400 |
| pause | FIXED | 20 | 92 | 4 | 10 | 34 | 2151 | 3360 | 0 | 196 | 11 | 0 | 1400 |
| pause | HYBRID | 32 | 67 | 28 | 10 | 46 | 2263 | 3360 | 0 | 177 | 11 | 0 | 1400 |
| large | DUE_FIRST | 0 | 218 | 4906 | 20 | 9906 | 3241 | 3360 | 41 | 405 | 14 | 0 | 140000 |
| large | FIXED | 28 | 128 | 4960 | 20 | 9932 | 3034 | 3360 | 13 | 300 | 14 | 0 | 140000 |
| large | HYBRID | 39 | 109 | 4986 | 20 | 9947 | 3190 | 3360 | 21 | 279 | 14 | 0 | 140000 |

## Cost

Seed 2718, single local un-warmed selection for 100, 1000, 10000 and 50000 random due cards took 0.17, 0.50, 4.73 and 27.43 ms respectively. Sorting costs O(n log n) time and O(n) space. This excludes SQL, hashing, serialization and contention. No latency guarantee. Validate representative real histories prospectively before tuning for learner outcomes.

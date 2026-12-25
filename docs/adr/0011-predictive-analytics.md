# ADR 0011 — Separate evidence from predictions

**Status** · Accepted evidence requirements. Predictive models remain research for Iteration 4.

## Context

An observed answer, an estimate of current recall and a prediction under a hypothetical plan answer different questions. A single readiness score would conceal missing evidence and model assumptions.

## Decision and rationale

Separate descriptive facts, current estimates and conditional forecasts in domain results and public contracts. State the time horizon, population, model revision, data coverage, assumptions, uncertainty and reasons a result may be unavailable. Never present predicted recall as examination pass probability.

FSRS supplies a retention model. SM-2 supplies intervals without native probabilities. Any companion estimator needs an explicit specification and validation. Identify the actual model even if a different strategy sets due dates. Historical replay alone cannot demonstrate that another policy would have improved recall.

## Consequences

Allow missing estimates and provide explanations. Validate against held-out and prospective observations before presenting model-based guidance. The [evaluation plan](../specifications/planning.md#analytics-and-validation) defines the evidence needed. No readiness formula or comparative performance claim is approved.

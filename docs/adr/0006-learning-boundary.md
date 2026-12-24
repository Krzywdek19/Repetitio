# ADR 0006 — Study one subject at a time

**Status** · Proposed for Iteration 2, awaiting owner approval

## Context

A learner needs independent schedules for sets of flashcards. In the [existing model](../domain-model.md), every card belongs to exactly one subject. The subject has one owner. There is no separate deck, sharing model or membership API.

## Decision proposed

Treat all flashcards of an owned subject as one study set. Use its existing UUID. Keep authoring in `flashcard` and introduce `learning` for settings, study sessions, scheduling, reviews and statistics. A study session is independent of an authentication session. Logging in on another device must not start a new schedule.

Use `SubjectAccess.requireOwned` and a narrow inbound contract from `flashcard` for bounded reads of current questions, answers and versions in the owned subject. Keep the module graph acyclic. Use a reviewed, read-only SQL join to discover eligible IDs from the existing tables. Keep scheduling writes inside `learning`. The [existing architecture](../architecture.md#contracts-between-features) already distinguishes Java contracts from SQL dependencies.

## Rationale and alternatives

This choice works for all existing cards without assigning them to synthetic decks. A separate deck is appropriate if a subject needs several independently configured subsets, overlapping membership or cross-subject study. It would require membership management and an explicit choice of whether progress follows a card or a membership. Resolve that product decision before creating the first learning migration.

## Consequences

Each subject gets its own settings. Changing one subject cannot change another. All cards in a subject share the selected policy. Studying an arbitrary subset as a persistent second deck remains outside this proposal. Card edits preserve progress but cannot silently change the material being graded. A subject deletion removes its learning data. The planned history stores IDs and ratings without copies of the question or answer.

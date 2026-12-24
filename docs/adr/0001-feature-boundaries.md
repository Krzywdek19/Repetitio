# ADR 0001 — One application with feature boundaries

**Status** · Implemented

## Context

A note move can affect flashcard links. Creating a flashcard must check both its subject and source notes. These operations need consistent access to the same data while the project remains small.

## Decision and rationale

Use one Spring Boot application and one PostgreSQL schema. Group code by business feature. Let web adapters call their own application services. Cross-feature operations use narrow inbound contracts such as `SubjectAccess` and `NoteAccess`. Persistence, token signing, hashing and Redis implement outbound ports.

This keeps related changes in one transaction where needed. A separate service per feature would add remote failure cases to local consistency checks. A single shared repository layer would make ownership rules harder to locate and reuse safely.

## Consequences

The application deploys as a unit. Java boundaries need automated checks. The shared schema still allows SQL coupling, so changes to a shared table require reviewing each writer. [ArchitectureTest](../../src/test/java/pl/exceptionhandled/repetitio/ArchitectureTest.java) checks imports and cycles. The [package map](../architecture.md) identifies the actual consumers.

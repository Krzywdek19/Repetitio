# ADR 0001 — One application with feature boundaries

**Status** · Implemented

## Context

A note move can affect flashcard links. Creating a flashcard must check both its subject and source notes. These operations need consistent access to the same data while the project remains small.

## Decision and rationale

Use a modular monolith with one Spring Boot application and one PostgreSQL schema. Organize packages by business feature and apply Ports & Adapters inside each feature. Narrow inbound contracts keep the calling module independent of how another module stores its data. Outbound ports let the application describe infrastructure needs in its own terms.

This keeps related changes in one transaction where needed. A separate service per feature would add remote failure cases to local consistency checks. A single shared repository layer would make ownership rules harder to locate and reuse safely.

## Consequences

The application deploys as a unit. The compiler alone cannot enforce the intended module boundaries. [ArchUnit](../testing-strategy.md#architecture-checks) checks selected dependencies and cycles. Review shared SQL separately. The [current contract map](../architecture.md#contracts-between-features) identifies the actual consumers.

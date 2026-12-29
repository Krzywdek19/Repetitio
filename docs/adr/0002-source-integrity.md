# ADR 0002 — Keep source notes in the card's subject

**Status** · Implemented

## Context

A source note can be moved or deleted while another request links it to a flashcard. A successful ownership check alone cannot guarantee that the relationship is still valid when the transaction commits.

## Decision and rationale

Store the subject once per link and reference each parent by its ID paired with that subject. The application validates every source against the authenticated owner and the card's subject. PostgreSQL rejects mismatched pairs even if the data changes after validation.

Moving a note detaches its links before updating its subject in the same transaction. This preserves manually written cards and lets the user reorganize notes. Moving cards implicitly would also affect their other sources. Blocking every linked move would require users to unlink cards individually.

## Consequences

The schema needs two extra unique parent keys. A concurrent change can surface as a conflict. Removing a link through a note operation does not edit the card's text or increment its version. See the [domain effects](../domain-model.md), [schema](../../backend/src/main/resources/db/changelog/changes/002-learning-materials.sql), [NoteService](../../backend/src/main/java/pl/exceptionhandled/repetitio/note/application/service/NoteService.java) and [FlashcardIT](../../backend/src/test/java/pl/exceptionhandled/repetitio/FlashcardIT.java).

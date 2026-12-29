# ADR 0004 — Store JSONB and derive text for search

**Status** · Implemented

## Context

Notes need formatting compatible with an editor and predictable text search. Searching the serialized JSON could match structural values such as `paragraph` or `bold`.

## Decision and rationale

[NoteContent](../../backend/src/main/java/pl/exceptionhandled/repetitio/note/domain/NoteContent.java) accepts a bounded subset of document nodes and marks. During validation it copies the tree into immutable collections and appends every text node followed by a space. The persistence adapter writes the JSONB document and derived text together.

[NoteRepository](../../backend/src/main/java/pl/exceptionhandled/repetitio/note/adapter/out/persistence/NoteRepository.java) uses bound inputs with PostgreSQL `strpos(lower(...), lower(...))` on the title and extracted text. This gives literal matching, including `%` and `_`, with no external index or language-specific stemming.

## Consequences

Structural labels cannot produce matches by themselves. A space inserted between adjacent text nodes may affect phrase matching. Search may scan the owner's notes. Changing extraction rules requires considering existing `search_text` values. See the [document grammar](../specifications/notes.md) and [NoteIT](../../backend/src/test/java/pl/exceptionhandled/repetitio/NoteIT.java).

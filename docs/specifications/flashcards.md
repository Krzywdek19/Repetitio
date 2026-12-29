# Flashcards

**Implemented** · An owner writes both sides of a card and can associate notes from its subject. See [shared conventions](README.md) for authentication, pagination and errors.

| Method | Path | Input | Success |
| --- | --- | --- | --- |
| POST | `/api/v1/subjects/{id}/flashcards` | Create body | 201, flashcard |
| GET | `/api/v1/subjects/{id}/flashcards` | `page`, `size` | 200, page of flashcards in the subject |
| GET | `/api/v1/flashcards/{id}` | — | 200, flashcard |
| PUT | `/api/v1/flashcards/{id}` | Edit and replace sources | 200, updated flashcard |
| DELETE | `/api/v1/flashcards/{id}` | — | 204 |

## Decks

Each subject has one permanent default deck. Legacy subject creation of cards writes to it. Subject listing includes every deck. A card response adds `deckId`. Membership is immutable.

| Method | Path | Input | Success |
| --- | --- | --- | --- |
| POST | `/api/v1/subjects/{id}/decks` | `{"name":"Cells"}` | 201, deck |
| GET | `/api/v1/subjects/{id}/decks` | page, size | 200, deck page |
| GET | `/api/v1/decks/{id}` | — | 200, deck |
| PUT | `/api/v1/decks/{id}` | `{"name":"Cell biology","version":0}` | 200, updated deck |
| DELETE | `/api/v1/decks/{id}` | Empty non-default deck only | 204 |
| POST | `/api/v1/decks/{id}/flashcards` | Same create body | 201, flashcard |
| GET | `/api/v1/decks/{id}/flashcards` | page, size | 200, deck cards |

Supply version as a JSON integer for deck and card updates. Fractional values are rejected before the version check. Deck responses have id, subjectId, name (1–120 nonblank characters), defaultDeck and version. Foreign IDs return 404. Stale versions and protected deletes return 409.

## Examples

Both text fields must be nonblank. The maximum is 4000 characters for `question` and 8000 for `answer`. Supply `sourceNoteIds` on creation and update. It represents a set of up to 50 distinct, non-null note UUIDs. Use `[]` for a standalone card. The order has no meaning.

```json
{"question":"Which organelles produce most cellular ATP?","answer":"Mitochondria","sourceNoteIds":["33333333-3333-4333-8333-333333333333"]}
```

The response includes the owning subject and the complete source set.

```json
{
  "id":"44444444-4444-4444-8444-444444444444",
  "subjectId":"22222222-2222-4222-8222-222222222222",
  "question":"Which organelles produce most cellular ATP?",
  "answer":"Mitochondria",
  "sourceNoteIds":["33333333-3333-4333-8333-333333333333"],
  "createdAt":"2026-01-01T10:00:00Z",
  "updatedAt":"2026-01-01T10:00:00Z",
  "version":0
}
```

The following PUT removes every source while preserving the wording. The card stays in its original subject.

```json
{"question":"Which organelles produce most cellular ATP?","answer":"Mitochondria","sourceNoteIds":[],"version":0}
```

## Acceptance cases

- A foreign note or even an owned note in another subject causes 404. No partial source replacement should remain.
- Updating just the source set through PUT advances the version. An old version returns 409.
- A note edit never rewrites an answer. Removing the card leaves its notes intact. See [source integrity](../adr/0002-source-integrity.md).

[FlashcardController](../../backend/src/main/java/pl/exceptionhandled/repetitio/flashcard/adapter/in/web/FlashcardController.java) defines the request and response fields. [FlashcardIT](../../backend/src/test/java/pl/exceptionhandled/repetitio/FlashcardIT.java) exercises source validation and deletion.

# Notes

**Implemented** · The owner can write structured notes, search across owned subjects and move a note by editing its destination. [Shared conventions](README.md) apply to all requests.

| Method | Path | Input | Success |
| --- | --- | --- | --- |
| POST | `/api/v1/subjects/{id}/notes` | Create body | 201, note |
| GET | `/api/v1/subjects/{id}/notes` | `page`, `size` | 200, page of notes in the subject |
| GET | `/api/v1/notes/{id}` | — | 200, note |
| GET | `/api/v1/notes` | Required `query`, optional `page` and `size` | 200, page of matches across owned subjects |
| PUT | `/api/v1/notes/{id}` | Edit or move body | 200, updated note |
| DELETE | `/api/v1/notes/{id}` | — | 204 |

## Examples

The title is nonblank with a maximum length of 200. Content is a required JSON object.

```json
{"title":"Respiration","content":{"type":"doc","content":[{"type":"paragraph","content":[{"type":"text","text":"Mitochondria"}]}]}}
```

A note response contains the document but omits derived search text.

```json
{
  "id":"33333333-3333-4333-8333-333333333333",
  "subjectId":"22222222-2222-4222-8222-222222222222",
  "title":"Respiration",
  "content":{"type":"doc","content":[{"type":"paragraph","content":[{"type":"text","text":"Mitochondria"}]}]},
  "createdAt":"2026-01-01T10:00:00Z",
  "updatedAt":"2026-01-01T10:00:00Z",
  "version":0
}
```

PUT requires the full document, current version and destination subject even for a title-only edit. The following example moves the note to a different owned subject.

```json
{"subjectId":"55555555-5555-4555-8555-555555555555","title":"Cell respiration","content":{"type":"doc","content":[{"type":"paragraph","content":[{"type":"text","text":"Mitochondria"}]}]},"version":0}
```

## Document grammar

[NoteContent](../../backend/src/main/java/pl/exceptionhandled/repetitio/note/domain/NoteContent.java) implements a Tiptap-compatible subset. The root must be `doc`. If present, `content` is an array of child objects.

| Parent | Allowed children |
| --- | --- |
| `doc`, `blockquote`, `listItem` | `paragraph`, `heading`, `bulletList`, `orderedList`, `blockquote`, `codeBlock`, `horizontalRule` |
| `bulletList`, `orderedList` | `listItem` |
| `paragraph`, `heading` | `text`, `hardBreak` |
| `codeBlock` | `text` |
| `horizontalRule`, `hardBreak`, `text` | No child nodes |

Only headings accept attributes. They require `attrs` with a single integral `level` from 1 through 6. A text node requires a nonempty `text` string. Its optional `marks` array accepts up to five objects containing only `type`, chosen from `bold`, `italic`, `strike`, `underline` and `code`. Link marks, arbitrary attributes, HTML nodes and extra fields are rejected. Text can contain literal markup characters.

Depth starts at zero and cannot exceed 20. The whole tree may contain at most 2000 nodes including the root and 100000 Java string units of text. The [HTTP body cap](README.md#requests-and-responses) also applies.

## Acceptance cases

- Search uses a stripped, nonblank query of at most 200 characters. `?query=mito` matches the example's text. Searches are case-insensitive literal substrings of title or extracted text. SQL syntax and wildcard characters have no special meaning. See [ADR 0004](../adr/0004-note-storage.md).
- An inaccessible parent, note or destination produces 404. Search omits other accounts' notes. A stale version returns 409.
- A move detaches the old source links. Editing in place preserves them. Deletion leaves cards intact. See [domain effects](../domain-model.md#changes-and-their-consequences).

[NoteController](../../backend/src/main/java/pl/exceptionhandled/repetitio/note/adapter/in/web/NoteController.java), [NoteContentTest](../../backend/src/test/java/pl/exceptionhandled/repetitio/note/NoteContentTest.java) and [NoteIT](../../backend/src/test/java/pl/exceptionhandled/repetitio/NoteIT.java) are the implementation and test entry points.

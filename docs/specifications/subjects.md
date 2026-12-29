# Subjects

**Implemented** · A subject groups one account's notes and flashcards. All operations require the owner’s bearer token. See [shared conventions](README.md) for pagination, errors and the version contract.

| Method | Path | Input | Success |
| --- | --- | --- | --- |
| POST | `/api/v1/subjects` | Create body | 201, subject |
| GET | `/api/v1/subjects` | `page`, `size` | 200, page of owned subjects |
| GET | `/api/v1/subjects/{id}` | — | 200, subject |
| PUT | `/api/v1/subjects/{id}` | Rename body | 200, updated subject |
| DELETE | `/api/v1/subjects/{id}` | — | 204 |

## Examples

Create with a nonblank `name` of at most 120 characters. Leading and trailing whitespace is stripped after validation.

```json
{"name":"Biology"}
```

A representative creation response follows.

```json
{"id":"22222222-2222-4222-8222-222222222222","name":"Biology","createdAt":"2026-01-01T10:00:00Z","updatedAt":"2026-01-01T10:00:00Z","version":0}
```

To rename this subject, send its current version.

```json
{"name":"Cell biology","version":0}
```

## Acceptance cases

- Another account sees no entry in its list. Direct reads, renames and deletions by that account return 404.
- Repeating the rename with the old version returns 409. A missing version returns 400.
- Accepted reviews or any planning history block subject deletion with 409. Otherwise deletion removes the subject's material according to the [cascade rules](../domain-model.md#changes-and-their-consequences).

[SubjectController](../../backend/src/main/java/pl/exceptionhandled/repetitio/subject/adapter/in/web/SubjectController.java) defines the DTOs. [SubjectIT](../../backend/src/test/java/pl/exceptionhandled/repetitio/SubjectIT.java) and [ConcurrencyIT](../../backend/src/test/java/pl/exceptionhandled/repetitio/ConcurrencyIT.java) cover isolation and concurrent renames.

# Product scope

Repetitio is a private workspace for a learner's study materials. The current product is a REST backend. Each account owns its subjects and, through them, its notes and manually authored flashcards.

## What a learner can do today

| Goal | Observable result | Contract |
| --- | --- | --- |
| Access a private workspace | Register, sign in, renew a session, inspect the current account and sign out. | [Accounts and sessions](specifications/authentication.md) |
| Organize a course | Create a subject, rename it and browse only one's own subjects. | [Subjects](specifications/subjects.md) |
| Capture and find material | Write a structured note, find it by title or text and move it to another owned subject. | [Notes](specifications/notes.md) |
| Turn material into questions | Write a question and answer, optionally linking several notes in the same subject. | [Flashcards](specifications/flashcards.md) |
| Study a deck | Choose an algorithm, review due and new cards, retry missed cards and inspect history and statistics. | [Study sessions](specifications/learning.md) |
| Plan a study period | Set a soft time budget, choose a local deadline, inspect workload and open the recommended session. | [Planning](specifications/planning.md) |

## Example workflow

A learner creates *Biology*, writes a note about cell respiration, then makes two flashcards from that note. Both cards retain their own wording when the learner corrects the note. Moving the note to *Biochemistry* leaves the cards in *Biology* and removes their links to the moved note. Deleting *Biology* removes those cards if the subject has neither accepted reviews nor planning history. The moved note survives in *Biochemistry*.

A second account cannot discover the first account's material through lists or search, or attach it to another card. The [domain model](domain-model.md) defines how these rules apply to every relationship.

## Scope boundary

The server stores materials for learning. It does not provide a browser editor, shared workspaces or automatic card generation. A Tiptap-compatible payload describes the wire format only. See the [roadmap](roadmap.md) for the distinction between pending verification and possible extensions.

## Approved direction for future delivery

The frontend, document ingestion, AI assistance and predictive analytics follow in separate [planned iterations](roadmap.md#planned-delivery). These capabilities are absent from the current backend.

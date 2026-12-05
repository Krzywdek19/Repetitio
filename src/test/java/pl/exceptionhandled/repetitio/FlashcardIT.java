package pl.exceptionhandled.repetitio;

import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import pl.exceptionhandled.repetitio.auth.application.service.AccountService;
import pl.exceptionhandled.repetitio.auth.domain.Credentials;
import pl.exceptionhandled.repetitio.flashcard.application.service.FlashcardService;
import pl.exceptionhandled.repetitio.note.application.service.NoteService;
import pl.exceptionhandled.repetitio.shared.application.PageQuery;
import pl.exceptionhandled.repetitio.subject.application.service.SubjectService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class FlashcardIT {
    @Autowired private AccountService accounts;
    @Autowired private SubjectService subjects;
    @Autowired private NoteService notes;
    @Autowired private FlashcardService flashcards;

    @Test
    void shouldManageSourcesWithoutChangingCardWhenNoteChangesOrMoves() {
        UUID user = user();
        var subject = subjects.create(user, "Biology");
        var destination = subjects.create(user, "Other");
        var note = notes.create(user, new NoteService.Create(subject.id(), "Cell", NoteIT.content("Original")));
        var card = flashcards.create(user, new FlashcardService.Create(subject.id(), "Question", "Answer", Set.of(note.id())));
        assertThat(flashcards.list(user, subject.id(), new PageQuery(0, 20)).items().getFirst().sourceNoteIds())
                .containsExactly(note.id());
        var edited = notes.update(user, new NoteService.Update(note.id(), subject.id(), "Edited", NoteIT.content("Changed"), 0));
        assertThat(flashcards.get(card.id(), user).answer()).isEqualTo("Answer");
        notes.update(user, new NoteService.Update(note.id(), destination.id(), "Moved", edited.content(), edited.version()));
        assertThat(flashcards.get(card.id(), user).sourceNoteIds()).isEmpty();
        var updated = flashcards.update(user, new FlashcardService.Update(card.id(), "New", "New answer", Set.of(), 0));
        assertThat(updated.version()).isEqualTo(1);
        assertThatThrownBy(() -> flashcards.update(user,
                new FlashcardService.Update(card.id(), "Old", "Old", Set.of(), 0))).hasMessageContaining("changed");
        flashcards.delete(card.id(), user);
        assertThatThrownBy(() -> flashcards.get(card.id(), user)).hasMessage("Resource not found.");
    }

    @Test
    void shouldRejectCrossAccountAndCrossSubjectSources() {
        UUID owner = user();
        UUID other = user();
        var subject = subjects.create(owner, "Private");
        var otherSubject = subjects.create(other, "Other");
        var secondOwned = subjects.create(owner, "Second");
        var foreignNote = notes.create(other, new NoteService.Create(otherSubject.id(), "Foreign", NoteIT.content("Text")));
        var wrongSubjectNote = notes.create(owner, new NoteService.Create(secondOwned.id(), "Different", NoteIT.content("Text")));
        for (UUID noteId : Set.of(foreignNote.id(), wrongSubjectNote.id())) {
            assertThatThrownBy(() -> flashcards.create(owner,
                    new FlashcardService.Create(subject.id(), "Question", "Answer", Set.of(noteId))))
                    .hasMessage("Resource not found.");
        }
        var card = flashcards.create(owner, new FlashcardService.Create(subject.id(), "Question", "Answer", Set.of()));
        assertThatThrownBy(() -> flashcards.get(card.id(), other)).hasMessage("Resource not found.");
        assertThatThrownBy(() -> flashcards.delete(card.id(), other)).hasMessage("Resource not found.");
        assertThatThrownBy(() -> flashcards.list(other, subject.id(), new PageQuery(0, 20))).hasMessage("Resource not found.");
        assertThatThrownBy(() -> flashcards.update(other,
                new FlashcardService.Update(card.id(), "Stolen", "Stolen", Set.of(), 0))).hasMessage("Resource not found.");
    }

    @Test
    void shouldCascadeNoteLinksAndSubjectResourcesWithoutDeletingUnrelatedCards() {
        UUID user = user();
        var subject = subjects.create(user, "Delete");
        var note = notes.create(user, new NoteService.Create(subject.id(), "Note", NoteIT.content("Text")));
        var card = flashcards.create(user, new FlashcardService.Create(subject.id(), "Q", "A", Set.of(note.id())));
        notes.delete(note.id(), user);
        assertThat(flashcards.get(card.id(), user).sourceNoteIds()).isEmpty();
        subjects.delete(subject.id(), user);
        assertThatThrownBy(() -> flashcards.get(card.id(), user)).hasMessage("Resource not found.");
    }

    private UUID user() {
        return accounts.register(new Credentials(UUID.randomUUID() + "@example.test", "A long card password!"),
                UUID.randomUUID().toString()).id();
    }
}

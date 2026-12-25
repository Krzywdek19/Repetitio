package pl.exceptionhandled.repetitio.flashcard.application.service;

import pl.exceptionhandled.repetitio.flashcard.application.port.out.DeckStore;
import java.time.Clock;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.exceptionhandled.repetitio.flashcard.application.port.out.FlashcardStore;
import pl.exceptionhandled.repetitio.flashcard.domain.Flashcard;
import pl.exceptionhandled.repetitio.note.application.port.in.NoteAccess;
import pl.exceptionhandled.repetitio.shared.application.PageQuery;
import pl.exceptionhandled.repetitio.shared.application.PageResult;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;
import pl.exceptionhandled.repetitio.subject.application.port.in.SubjectAccess;

@Service
@Transactional(readOnly = true)
public class FlashcardService {
    private final FlashcardStore flashcards;
    private final SubjectAccess subjects;
    private final NoteAccess notes;
    private final DeckStore decks;
    private final Clock clock;

    public FlashcardService(FlashcardStore flashcards, SubjectAccess subjects, NoteAccess notes, Clock clock, DeckStore decks) {
        this.decks = decks;
        this.flashcards = flashcards;
        this.subjects = subjects;
        this.notes = notes;
        this.clock = clock;
    }

    @Transactional
    public Flashcard create(UUID userId, Create command) {
        subjects.requireOwned(command.subjectId(), userId);
        return create(userId, decks.defaultId(command.subjectId(), userId), command);
    }

    @Transactional
    public Flashcard createInDeck(UUID userId, UUID deckId, String question, String answer, Set<UUID> sources) {
        UUID subject = decks.owned(deckId, userId, false).subjectId();
        return create(userId, deckId, new Create(subject, question, answer, sources));
    }

    private Flashcard create(UUID userId, UUID deckId, Create command) {
        var now = clock.instant();
        var card = new Flashcard(UUID.randomUUID(), command.subjectId(), deckId, command.question(), command.answer(),
                command.sourceNoteIds(), now, now, 0);
        notes.requireSources(userId, card.subjectId(), card.sourceNoteIds());
        return flashcards.create(card);
    }

    public Flashcard get(UUID flashcardId, UUID userId) {
        return flashcards.findOwned(flashcardId, userId).orElseThrow(DomainException::notFound);
    }

    public PageResult<Flashcard> list(UUID userId, UUID subjectId, PageQuery page) {
        subjects.requireOwned(subjectId, userId);
        return flashcards.listOwned(userId, subjectId, null, page);
    }

    public PageResult<Flashcard> listDeck(UUID userId, UUID deckId, PageQuery page) {
        UUID subject = decks.owned(deckId, userId, false).subjectId();
        return flashcards.listOwned(userId, subject, deckId, page);
    }

    @Transactional
    public Flashcard update(UUID userId, Update command) {
        var card = get(command.flashcardId(), userId).update(command.question(), command.answer(),
                command.sourceNoteIds(), command.version(), clock.instant());
        notes.requireSources(userId, card.subjectId(), card.sourceNoteIds());
        return flashcards.update(card);
    }

    @Transactional
    public void delete(UUID flashcardId, UUID userId) {
        flashcards.delete(get(flashcardId, userId));
    }

    public record Create(UUID subjectId, String question, String answer, Set<UUID> sourceNoteIds) { }
    public record Update(UUID flashcardId, String question, String answer, Set<UUID> sourceNoteIds, long version) { }
}

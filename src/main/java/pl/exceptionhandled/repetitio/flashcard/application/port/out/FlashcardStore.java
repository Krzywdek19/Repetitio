package pl.exceptionhandled.repetitio.flashcard.application.port.out;

import java.util.Optional;
import java.util.UUID;
import pl.exceptionhandled.repetitio.flashcard.domain.Flashcard;
import pl.exceptionhandled.repetitio.shared.application.PageQuery;
import pl.exceptionhandled.repetitio.shared.application.PageResult;

public interface FlashcardStore {
    Flashcard create(Flashcard flashcard);
    Flashcard update(Flashcard flashcard);
    Optional<Flashcard> findOwned(UUID flashcardId, UUID userId);
    PageResult<Flashcard> listOwned(UUID userId, UUID subjectId, UUID deckId, PageQuery page);
    void delete(Flashcard flashcard);
}

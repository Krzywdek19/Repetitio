package pl.exceptionhandled.repetitio.flashcard.application.port.in;

import java.util.Optional;
import java.util.UUID;

public interface DeckAccess {
    void requireOwned(UUID deckId, UUID userId);
    void lockOwned(UUID deckId, UUID userId);

    record Content(String question, String answer) { }
    Optional<Content> content(UUID deckId, UUID userId, UUID cardId, long version, boolean lock);
}

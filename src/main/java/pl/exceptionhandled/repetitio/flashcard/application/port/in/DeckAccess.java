package pl.exceptionhandled.repetitio.flashcard.application.port.in;

import java.util.UUID;

public interface DeckAccess {
    void requireOwned(UUID deckId, UUID userId);
    void lockOwned(UUID deckId, UUID userId);
}

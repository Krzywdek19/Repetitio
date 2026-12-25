package pl.exceptionhandled.repetitio.flashcard.domain;

import java.util.UUID;
import pl.exceptionhandled.repetitio.shared.domain.Checks;

public record Deck(UUID id, UUID subjectId, String name, boolean defaultDeck, long version) {
    public Deck {
        name = Checks.text(name, 120, "Deck name");
    }

    public Deck rename(String newName, long expectedVersion) {
        Checks.version(version, expectedVersion);
        return new Deck(id, subjectId, newName, defaultDeck, Math.incrementExact(version));
    }
}

package pl.exceptionhandled.repetitio.flashcard.application.port.out;

import java.util.Optional;
import java.util.UUID;
import pl.exceptionhandled.repetitio.flashcard.application.port.in.DeckAccess.Content;
import pl.exceptionhandled.repetitio.flashcard.domain.Deck;
import pl.exceptionhandled.repetitio.shared.application.PageQuery;
import pl.exceptionhandled.repetitio.shared.application.PageResult;

public interface DeckStore {
    Deck owned(UUID id, UUID owner, boolean lock);
    UUID defaultId(UUID subject, UUID owner);
    PageResult<Deck> list(UUID subject, UUID owner, PageQuery page);
    void insert(Deck deck);
    void update(Deck deck);
    void delete(Deck deck);

    Optional<Content> content(
            UUID deckId, UUID userId, UUID cardId, long version, boolean lock);
}

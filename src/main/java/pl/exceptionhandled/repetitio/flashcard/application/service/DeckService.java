package pl.exceptionhandled.repetitio.flashcard.application.service;

import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.exceptionhandled.repetitio.flashcard.application.port.in.DeckAccess;
import pl.exceptionhandled.repetitio.flashcard.application.port.out.DeckStore;
import pl.exceptionhandled.repetitio.flashcard.domain.Deck;
import pl.exceptionhandled.repetitio.shared.application.PageQuery;
import pl.exceptionhandled.repetitio.shared.application.PageResult;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;
import pl.exceptionhandled.repetitio.subject.application.port.in.SubjectAccess;

@Service
@Transactional(readOnly = true)
public class DeckService implements DeckAccess {
    private final DeckStore decks;
    private final SubjectAccess subjects;

    public DeckService(DeckStore decks, SubjectAccess subjects) {
        this.decks = decks;
        this.subjects = subjects;
    }

    @Override public void requireOwned(UUID id, UUID user) {
        get(id, user);
    }

    @Override @Transactional
    public void lockOwned(UUID id, UUID user) {
        decks.owned(id, user, true);
    }

    public Deck get(UUID id, UUID user) {
        return decks.owned(id, user, false);
    }

    public PageResult<Deck> list(UUID subject, UUID user, PageQuery page) {
        subjects.requireOwned(subject, user);
        return decks.list(subject, user, page);
    }

    @Transactional
    public Deck create(UUID subject, UUID user, String name) {
        subjects.requireOwned(subject, user);
        var deck = new Deck(UUID.randomUUID(), subject, name, false, 0);
        decks.insert(deck);
        return deck;
    }

    @Transactional
    public Deck rename(UUID id, UUID user, String name, long version) {
        var deck = decks.owned(id, user, true).rename(name, version);
        decks.update(deck);
        return deck;
    }

    @Transactional
    public void delete(UUID id, UUID user) {
        Deck deck = decks.owned(id, user, true);
        if (deck.defaultDeck()) {
            throw DomainException.conflict();
        }
        decks.delete(deck);
    }

    @Override public Optional<Content> content(UUID deckId, UUID userId, UUID cardId, long version, boolean lock) {
        return decks.content(deckId, userId, cardId, version, lock);
    }
}

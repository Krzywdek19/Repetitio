package pl.exceptionhandled.repetitio.planning.application.service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.exceptionhandled.repetitio.flashcard.application.port.in.DeckAccess;
import pl.exceptionhandled.repetitio.planning.application.port.out.PreferenceStore;
import pl.exceptionhandled.repetitio.planning.domain.Preferences;
import pl.exceptionhandled.repetitio.shared.domain.Checks;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

@Service
public class GoalService {
    private final PreferenceStore store;
    private final DeckAccess decks;
    private final Clock clock;

    public GoalService(PreferenceStore store, DeckAccess decks, Clock clock) {
        this.store = store;
        this.decks = decks;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Preferences get(UUID user, UUID deck) {
        decks.requireOwned(deck, user);
        return store.latest(deck).current(clock.instant());
    }

    @Transactional(readOnly = true)
    public List<Preferences> history(UUID user, UUID deck, long before, int limit) {
        decks.requireOwned(deck, user);
        if (before < 1 || limit < 1 || limit > 100) {
            throw new DomainException(DomainException.Kind.INVALID, "Invalid history range.");
        }
        return store.history(deck, before, limit);
    }

    @Transactional
    public Preferences settle(UUID user, UUID deck) {
        decks.lockOwned(deck, user);
        return settleAt(deck, clock.instant());
    }

    private Preferences settleAt(UUID deck, Instant now) {
        Preferences current = store.latest(deck);
        for (var transition : current.expired(now)) {
            store.append(deck, transition);
            current = transition;
        }
        return current;
    }

    @Transactional
    public Preferences change(UUID user, UUID deck, long expected, Preferences.Change change) {
        decks.lockOwned(deck, user);
        Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
        var state = settleAt(deck, now);
        Checks.version(state.version(), expected);
        var result = state.change(change, now, UUID.randomUUID(), UUID.randomUUID());
        store.append(deck, result);
        return result;
    }
}

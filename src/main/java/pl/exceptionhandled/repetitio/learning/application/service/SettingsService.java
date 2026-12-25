package pl.exceptionhandled.repetitio.learning.application.service;

import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.exceptionhandled.repetitio.flashcard.application.port.in.DeckAccess;
import pl.exceptionhandled.repetitio.learning.application.port.out.SettingsStore;
import pl.exceptionhandled.repetitio.learning.domain.Schedulers.Settings;
import pl.exceptionhandled.repetitio.shared.domain.Checks;

@Service
public class SettingsService {
    private final DeckAccess decks;
    private final SettingsStore store;

    public SettingsService(DeckAccess decks, SettingsStore store) {
        this.decks = decks;
        this.store = store;
    }

    @Transactional(readOnly = true)
    public Settings get(UUID user, UUID deck) {
        decks.requireOwned(deck, user);
        return store.current(deck);
    }

    @Transactional
    public Settings change(UUID user, UUID deck, Settings requested) {
        decks.lockOwned(deck, user);
        Settings current = store.current(deck);
        Checks.version(current.version(), requested.version());
        if (current.equals(requested)) {
            return current;
        }
        var updated = new Settings(requested.algorithm(), requested.implementationVersion(),
                requested.parameters(), Math.incrementExact(current.version()));
        store.save(deck, updated);
        return updated;
    }
}

package pl.exceptionhandled.repetitio.learning.application.service;

import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import pl.exceptionhandled.repetitio.flashcard.application.port.in.DeckAccess;
import pl.exceptionhandled.repetitio.learning.application.port.in.LearningEvidence;
import pl.exceptionhandled.repetitio.learning.application.port.out.EvidenceStore;
import pl.exceptionhandled.repetitio.learning.application.port.out.SettingsStore;

@Service
public class EvidenceService implements LearningEvidence {
    private final DeckAccess decks;
    private final SettingsStore settings;
    private final EvidenceStore evidence;

    public EvidenceService(DeckAccess decks, SettingsStore settings, EvidenceStore evidence) {
        this.decks = decks;
        this.settings = settings;
        this.evidence = evidence;
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Snapshot read(UUID user, UUID deck, Instant now, Instant dayStart, Instant horizon) {
        decks.requireOwned(deck, user);
        return evidence.read(deck, now, dayStart, horizon, settings.current(deck));
    }
}

package pl.exceptionhandled.repetitio.learning.application.service;

import java.time.Clock;
import java.util.function.Function;
import pl.exceptionhandled.repetitio.learning.application.port.in.SelectedStudy;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import pl.exceptionhandled.repetitio.flashcard.application.port.in.DeckAccess;
import pl.exceptionhandled.repetitio.learning.application.port.out.SettingsStore;
import pl.exceptionhandled.repetitio.learning.application.port.out.StudyStore;
import pl.exceptionhandled.repetitio.learning.domain.Study;
import pl.exceptionhandled.repetitio.learning.domain.Study.Candidate;
import pl.exceptionhandled.repetitio.learning.domain.Study.Item;
import pl.exceptionhandled.repetitio.learning.domain.Study.Opening;
import pl.exceptionhandled.repetitio.learning.domain.Study.Run;
import pl.exceptionhandled.repetitio.learning.domain.Study.Session;
import pl.exceptionhandled.repetitio.learning.domain.Study.Status;
import pl.exceptionhandled.repetitio.shared.domain.Checks;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

@Service
public class StudyService implements SelectedStudy {
    private final DeckAccess decks;
    private final StudyStore store;
    private final SettingsStore settings;
    private final Clock clock;

    public StudyService(DeckAccess decks, StudyStore store, SettingsStore settings, Clock clock) {
        this.decks = decks;
        this.store = store;
        this.settings = settings;
        this.clock = clock;
    }

    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }

    @Transactional(readOnly = true)
    public List<Candidate> queue(UUID user, UUID deck, int limit) {
        Study.validateLimit(limit);
        decks.requireOwned(deck, user);
        return store.queue(user, deck, now(), limit);
    }

    @Transactional
    public Opening open(UUID user, Run run, long version, int limit) {
        Study.validateLimit(limit);
        decks.lockOwned(run.deckId(), user);
        var existing = store.find(run);
        if (existing.isPresent()) {
            var receipt = existing.get().opening();
            Checks.version(receipt.settingsVersion(), version);
            if (receipt.limit() != limit || store.revision(run) != null) { throw DomainException.conflict(); }
            return receipt;
        }
        var config = settings.current(run.deckId());
        Checks.version(config.version(), version);
        Instant now = now();
        var cards = store.queue(user, run.deckId(), now, limit);
        return persist(run, limit, config, now, cards, null);
    }

    @Override
    @Transactional
    public Receipt openSelected(UUID user, UUID deck, UUID session, String revision, Function<Instant, Selection> select) {
        var run = new Run(deck, session);
        decks.lockOwned(deck, user);
        var existing = store.find(run);
        if (existing.isPresent()) {
            if (!revision.equals(store.revision(run))) throw DomainException.conflict();
            var opening = existing.get().opening();
            return new Receipt(session, revision, opening.openedAt(), opening.initialCount());
        }
        Instant now = now();
        var selection = select.apply(now);
        var config = settings.current(deck);
        if (!revision.equals(selection.revision()) || config.version() != selection.settingsVersion()
                || selection.slots().isEmpty()) throw DomainException.conflict();
        Study.validateLimit(selection.slots().size());
        var cards = selection.slots().stream().map(slot -> new Candidate(slot.cardId(), slot.version(),
                slot.sequence(), slot.sequence() == 0 ? Study.Kind.NEW : Study.Kind.DUE, slot.baselineDueAt())).toList();
        if (!store.lockSelection(user, deck, cards)) throw DomainException.conflict();
        persist(run, cards.size(), config, now, cards, selection);
        return new Receipt(session, revision, now, cards.size());
    }

    private Opening persist(Run run, int limit, pl.exceptionhandled.repetitio.learning.domain.Schedulers.Settings config,
                            Instant now, List<Candidate> cards, Selection selection) {
        long version = config.version();
        var receipt = new Opening(run.sessionId(), limit, cards.size(), version, now, now.plus(Study.LIFETIME));
        store.open(run, receipt, config, selection);
        int position = 0;
        for (Candidate card : cards) {
            var item = new Item(UUID.randomUUID(), UUID.randomUUID(), card.flashcardId(), card.cardVersion(),
                    card.progressVersion(), card.kind(), 1, now);
            store.append(run, item, ++position, null);
        }
        return receipt;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public View resume(UUID user, Run run) {
        decks.requireOwned(run.deckId(), user);
        Session session = store.find(run).orElseThrow(DomainException::notFound);
        var counts = store.counts(run);
        Item item = store.head(run);
        Status status = session.status(now(), settings.current(run.deckId()).version(), item, counts.exhausted());
        Offer offer = null;
        if (status == Status.ACTIVE || status == Status.WAITING) {
            var content = decks.content(run.deckId(), user, item.flashcardId(), item.cardVersion(), false);
            if (content.isEmpty() || store.sequence(run.deckId(), item.flashcardId()) != item.progressVersion()) {
                status = Status.STALE;
            } else if (status == Status.ACTIVE) {
                offer = new Offer(run.sessionId(), item.itemId(), item.attemptId(), item.flashcardId(), item.kind(),
                        item.occurrence(), content.get().question(), content.get().answer(), item.cardVersion(),
                        item.progressVersion(), session.opening().settingsVersion());
            }
        }
        return new View(session.opening(), status, counts.total(), counts.accepted(), offer,
                status == Status.WAITING ? item.eligibleAt() : null);
    }

    @Transactional
    public void complete(UUID user, Run run) {
        decks.lockOwned(run.deckId(), user);
        Session session = store.find(run).orElseThrow(DomainException::notFound);
        if (session.completedAt() == null) {
            Instant now = now();
            if (now.isBefore(session.opening().openedAt()) || !now.isBefore(session.opening().expiresAt())
                    || session.opening().settingsVersion() != settings.current(run.deckId()).version()) {
                throw DomainException.conflict();
            }
            store.complete(run, now);
        }
    }

    public record Offer(UUID sessionId, UUID itemId, UUID attemptId, UUID flashcardId, Study.Kind kind,
            int occurrence, String question, String answer, long cardVersion, long progressVersion,
            long settingsVersion) { }
    public record View(Opening opening, Status status, int total, int accepted, Offer offer, Instant nextEligibleAt) { }
}

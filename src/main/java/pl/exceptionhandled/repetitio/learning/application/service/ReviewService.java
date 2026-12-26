package pl.exceptionhandled.repetitio.learning.application.service;

import java.time.Clock;
import pl.exceptionhandled.repetitio.learning.domain.Timing;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.exceptionhandled.repetitio.flashcard.application.port.in.DeckAccess;
import pl.exceptionhandled.repetitio.learning.application.port.out.ReviewStore;
import pl.exceptionhandled.repetitio.learning.application.port.out.SettingsStore;
import pl.exceptionhandled.repetitio.learning.application.port.out.StudyStore;
import pl.exceptionhandled.repetitio.learning.domain.Progress;
import pl.exceptionhandled.repetitio.learning.domain.Rating;
import pl.exceptionhandled.repetitio.learning.domain.Review;
import pl.exceptionhandled.repetitio.learning.domain.Review.Command;
import pl.exceptionhandled.repetitio.learning.domain.Review.Result;
import pl.exceptionhandled.repetitio.learning.domain.Schedulers;
import pl.exceptionhandled.repetitio.learning.domain.Study;
import pl.exceptionhandled.repetitio.learning.domain.Study.Item;
import pl.exceptionhandled.repetitio.learning.domain.Study.Kind;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

@Service
public class ReviewService {
    private final DeckAccess decks;
    private final StudyStore sessions;
    private final SettingsStore settings;
    private final ReviewStore reviews;
    private final Clock clock;

    public ReviewService(DeckAccess decks, StudyStore sessions, SettingsStore settings, ReviewStore reviews, Clock clock) {
        this.decks = decks;
        this.sessions = sessions;
        this.settings = settings;
        this.reviews = reviews;
        this.clock = clock;
    }

    @Transactional
    public Instant start(UUID user, Study.Run run, UUID attempt) {
        UUID deck = run.deckId();
        decks.lockOwned(deck, user);
        var session = sessions.find(run).orElseThrow(DomainException::notFound);
        var item = sessions.head(run);
        Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
        if (item == null || !item.attemptId().equals(attempt)
                || session.status(now, settings.current(deck).version(), item, false) != Study.Status.ACTIVE
                || sessions.sequence(deck, item.flashcardId()) != item.progressVersion()
                || decks.content(deck, user, item.flashcardId(), item.cardVersion(), true).isEmpty()) {
            throw DomainException.conflict();
        }
        return reviews.start(deck, attempt, now);
    }

    @Transactional
    public Result submit(UUID user, Command command) {
        var run = command.run();
        UUID deck = run.deckId();
        decks.lockOwned(deck, user);
        var session = sessions.find(run).orElseThrow(DomainException::notFound);
        var replay = reviews.replay(command);
        if (replay.isPresent()) {
            return new Result(replay.get(), true);
        }
        var config = settings.current(deck);
        Item item = sessions.head(run);
        if (item == null || !item.itemId().equals(command.itemId()) || !item.attemptId().equals(command.attemptId())
                || decks.content(deck, user, item.flashcardId(), item.cardVersion(), true).isEmpty()) {
            throw DomainException.conflict();
        }
        Progress old = reviews.load(deck, item.flashcardId());
        Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
        if (session.status(now, config.version(), item, false) != Study.Status.ACTIVE
                || item.progressVersion() != (old == null ? 0 : old.sequence())) {
            throw DomainException.conflict();
        }

        boolean practice = item.kind() == Kind.PRACTICE;
        Progress next = Schedulers.advance(config, old, command.rating(), now, practice);
        int total = sessions.counts(run).total();
        boolean repeat = item.repeat(command.rating(), total, now, session.opening().expiresAt());
        Review receipt = new Review(deck, run.sessionId(), item.itemId(), item.attemptId(), item.flashcardId(),
                item.cardVersion(), next.sequence(), item.kind(), command.rating(), now, next.dueAt(),
                config.algorithm(), config.implementationVersion(), config.retention(), config.version(),
                Schedulers.POLICY, Schedulers.SM2.implementationVersion(), Schedulers.FSRS.implementationVersion(),
                !practice, repeat ? UUID.randomUUID() : null,
                Timing.assess(command.activeMillis(), reviews.started(deck, item.attemptId()), now));
        reviews.record(receipt, command.retryKey());
        reviews.project(deck, item.flashcardId(), next);
        reviews.consume(receipt, command.rating() == Rating.AGAIN && !repeat);
        if (repeat) {
            sessions.append(run, new Item(receipt.successorId(), UUID.randomUUID(), item.flashcardId(),
                    item.cardVersion(), next.sequence(), Kind.PRACTICE, item.occurrence() + 1, now.plus(Study.GAP)),
                    total + 1, item.attemptId());
        }
        return new Result(receipt, false);
    }
}

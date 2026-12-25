package pl.exceptionhandled.repetitio.learning.application.service;

import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import pl.exceptionhandled.repetitio.flashcard.application.port.in.DeckAccess;
import pl.exceptionhandled.repetitio.learning.application.port.out.ReportStore;
import pl.exceptionhandled.repetitio.learning.domain.LearningStatistics;
import pl.exceptionhandled.repetitio.learning.domain.Review;
import pl.exceptionhandled.repetitio.shared.application.PageQuery;
import pl.exceptionhandled.repetitio.shared.application.PageResult;

@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class ReportService {
    private final DeckAccess decks;
    private final ReportStore reports;
    private final Clock clock;

    public ReportService(DeckAccess decks, ReportStore reports, Clock clock) {
        this.decks = decks;
        this.reports = reports;
        this.clock = clock;
    }

    public PageResult<Review> history(UUID user, UUID deck, UUID card, UUID session, PageQuery page) {
        decks.requireOwned(deck, user);
        return reports.history(deck, card, session, page);
    }

    public LearningStatistics statistics(UUID user, UUID deck) {
        decks.requireOwned(deck, user);
        return reports.statistics(deck, clock.instant().truncatedTo(java.time.temporal.ChronoUnit.MICROS));
    }
}

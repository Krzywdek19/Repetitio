package pl.exceptionhandled.repetitio.learning.application.port.out;

import java.time.Instant;
import java.util.UUID;
import pl.exceptionhandled.repetitio.learning.domain.LearningStatistics;
import pl.exceptionhandled.repetitio.learning.domain.Review;
import pl.exceptionhandled.repetitio.shared.application.PageQuery;
import pl.exceptionhandled.repetitio.shared.application.PageResult;

public interface ReportStore {
    PageResult<Review> history(UUID deck, UUID card, UUID session, PageQuery page);
    LearningStatistics statistics(UUID deck, Instant now);
}

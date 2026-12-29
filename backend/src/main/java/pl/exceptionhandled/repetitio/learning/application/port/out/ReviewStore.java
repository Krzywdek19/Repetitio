package pl.exceptionhandled.repetitio.learning.application.port.out;

import java.util.Optional;
import java.util.UUID;
import pl.exceptionhandled.repetitio.learning.domain.Progress;
import pl.exceptionhandled.repetitio.learning.domain.Review;

public interface ReviewStore {
    Optional<Review> replay(Review.Command command);
    java.time.Instant start(UUID deck, UUID attempt, java.time.Instant now);
    java.time.Instant started(UUID deck, UUID attempt);
    Progress load(UUID deck, UUID card);
    void record(Review review, UUID retryKey);
    void project(UUID deck, UUID card, Progress progress);
    void consume(Review review, boolean exhausted);
}

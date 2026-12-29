package pl.exceptionhandled.repetitio.learning.domain;

import java.time.Instant;
import java.util.UUID;
import pl.exceptionhandled.repetitio.learning.domain.Study.Kind;
import pl.exceptionhandled.repetitio.learning.domain.Study.Run;

public record Review(UUID deckId, UUID sessionId, UUID itemId, UUID attemptId, UUID flashcardId, long cardVersion,
        long sequence, Kind kind, Rating rating, Instant reviewedAt, Instant baselineDueAt,
        String algorithm, String implementationVersion, double fsrsRetention, long settingsVersion,
        String policy, String sm2Revision, String fsrsRevision, boolean sm2Applied, UUID successorId, Timing timing) {

    public Instant getEffectiveDueAt() { return baselineDueAt; }
    public long getProgressVersion() { return sequence; }

    public record Command(Run run, UUID itemId, UUID attemptId, UUID retryKey, Rating rating, Long activeMillis) {
        public Command(Run run, UUID itemId, UUID attemptId, UUID retryKey, Rating rating) {
            this(run, itemId, attemptId, retryKey, rating, null);
        }
    }
    public record Result(Review receipt, boolean replay) { }

    public boolean matches(Command command) {
        return deckId.equals(command.run().deckId()) && sessionId.equals(command.run().sessionId())
                && itemId.equals(command.itemId()) && attemptId.equals(command.attemptId()) && rating == command.rating()
                && java.util.Objects.equals(timing == null ? null : timing.clientMillis(), command.activeMillis());
    }
}

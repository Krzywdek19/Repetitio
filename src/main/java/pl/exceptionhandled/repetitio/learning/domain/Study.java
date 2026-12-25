package pl.exceptionhandled.repetitio.learning.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

public final class Study {
    public static final int MAX_CARDS = 50;
    public static final int MAX_ATTEMPTS = 150;
    public static final int MAX_PER_CARD = 3;
    public static final Duration LIFETIME = Duration.ofHours(24);
    public static final Duration GAP = Duration.ofSeconds(60);

    private Study() { }

    public enum Kind { NEW, DUE, PRACTICE }
    public enum Status { ACTIVE, WAITING, FINISHED, EXHAUSTED, COMPLETED, EXPIRED, SUPERSEDED, STALE }

    public record Run(UUID deckId, UUID sessionId) { }
    public record Candidate(UUID flashcardId, long cardVersion, long progressVersion, Kind kind, Instant dueAt) { }
    public record Opening(UUID sessionId, int limit, int initialCount, long settingsVersion,
            Instant openedAt, Instant expiresAt) { }
    public record Session(Opening opening, Instant completedAt) {
        public Status status(Instant now, long currentVersion, Item next, boolean exhausted) {
            if (completedAt != null) { return Status.COMPLETED; }
            if (next == null) { return exhausted ? Status.EXHAUSTED : Status.FINISHED; }
            if (opening.settingsVersion() != currentVersion) { return Status.SUPERSEDED; }
            if (!now.isBefore(opening.expiresAt())) { return Status.EXPIRED; }
            return now.isBefore(next.eligibleAt()) ? Status.WAITING : Status.ACTIVE;
        }
    }

    public record Item(UUID itemId, UUID attemptId, UUID flashcardId, long cardVersion, long progressVersion,
            Kind kind, int occurrence, Instant eligibleAt) {
        public boolean repeat(Rating rating, int total, Instant now, Instant expiresAt) {
            return rating == Rating.AGAIN && occurrence < MAX_PER_CARD && total < MAX_ATTEMPTS
                    && now.plus(GAP).isBefore(expiresAt);
        }
    }

    public static void validateLimit(int limit) {
        if (limit < 1 || limit > MAX_CARDS) {
            throw new DomainException(DomainException.Kind.INVALID, "Expected 1 to 50 cards.");
        }
    }
}

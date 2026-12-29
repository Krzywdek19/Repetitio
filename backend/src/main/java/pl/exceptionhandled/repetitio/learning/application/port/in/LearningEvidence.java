package pl.exceptionhandled.repetitio.learning.application.port.in;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface LearningEvidence {
    Snapshot read(UUID user, UUID deck, Instant now, Instant dayStart, Instant horizon);

    record Memory(UUID id, long version, long sequence, Instant reviewed, Instant due,
                  Integer easeHundredths, Double difficulty, Double targetRecall) { }
    record Observation(String kind, Instant at, long millis) { }
    record Practice(UUID sessionId, UUID cardId, Instant eligibleAt) { }
    record Today(long spent, long missing, Instant last, String lastKind) { }
    record Snapshot(String algorithm, long version, List<Memory> cards, List<Observation> samples,
                    Today today, List<Practice> practice) { }
}

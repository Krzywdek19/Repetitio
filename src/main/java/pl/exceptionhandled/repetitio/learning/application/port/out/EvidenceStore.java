package pl.exceptionhandled.repetitio.learning.application.port.out;

import java.time.Instant;
import java.util.UUID;
import pl.exceptionhandled.repetitio.learning.application.port.in.LearningEvidence.Snapshot;
import pl.exceptionhandled.repetitio.learning.domain.Schedulers.Settings;

public interface EvidenceStore {
    Snapshot read(UUID deck, Instant now, Instant dayStart, Instant horizon, Settings settings);
}

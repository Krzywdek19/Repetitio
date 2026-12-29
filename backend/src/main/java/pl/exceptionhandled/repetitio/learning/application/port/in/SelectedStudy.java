package pl.exceptionhandled.repetitio.learning.application.port.in;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

public interface SelectedStudy {
    record Slot(UUID cardId, long version, long sequence, Instant baselineDueAt,
                Instant effectiveDueAt, String reason) { }
    record Selection(String revision, String policy, long preferenceVersion, long settingsVersion, List<Slot> slots) { }
    record Receipt(UUID sessionId, String revision, Instant openedAt, int count) { }

    Receipt openSelected(UUID user, UUID deck, UUID session, String revision, Function<Instant, Selection> select);
}

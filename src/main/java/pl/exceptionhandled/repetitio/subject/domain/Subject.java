package pl.exceptionhandled.repetitio.subject.domain;

import java.time.Instant;
import java.util.UUID;
import pl.exceptionhandled.repetitio.shared.domain.Checks;

public record Subject(UUID id, UUID userId, String name, Instant createdAt, Instant updatedAt, long version) {
    public Subject {
        name = Checks.text(name, 120, "Subject name");
    }

    public Subject rename(String name, long expectedVersion, Instant now) {
        Checks.version(version, expectedVersion);
        return new Subject(id, userId, name, createdAt, now, version);
    }
}

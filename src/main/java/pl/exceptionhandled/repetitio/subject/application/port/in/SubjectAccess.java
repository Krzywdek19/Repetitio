package pl.exceptionhandled.repetitio.subject.application.port.in;

import java.util.UUID;

public interface SubjectAccess {
    void requireOwned(UUID subjectId, UUID userId);
}

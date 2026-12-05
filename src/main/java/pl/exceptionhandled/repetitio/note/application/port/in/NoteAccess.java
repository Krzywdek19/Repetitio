package pl.exceptionhandled.repetitio.note.application.port.in;

import java.util.Set;
import java.util.UUID;

public interface NoteAccess {
    void requireSources(UUID userId, UUID subjectId, Set<UUID> noteIds);
}

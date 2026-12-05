package pl.exceptionhandled.repetitio.note.domain;

import java.time.Instant;
import java.util.UUID;
import pl.exceptionhandled.repetitio.shared.domain.Checks;

public record Note(UUID id, UUID subjectId, String title, NoteContent content,
        Instant createdAt, Instant updatedAt, long version) {
    public Note {
        title = Checks.text(title, 200, "Note title");
        java.util.Objects.requireNonNull(content);
    }

    public Note update(UUID destination, String title, NoteContent content, long expectedVersion, Instant now) {
        Checks.version(version, expectedVersion);
        return new Note(id, destination, title, content, createdAt, now, version);
    }
}

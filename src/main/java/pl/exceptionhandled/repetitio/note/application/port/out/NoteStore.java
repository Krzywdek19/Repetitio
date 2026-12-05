package pl.exceptionhandled.repetitio.note.application.port.out;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import pl.exceptionhandled.repetitio.note.domain.Note;
import pl.exceptionhandled.repetitio.shared.application.PageQuery;
import pl.exceptionhandled.repetitio.shared.application.PageResult;

public interface NoteStore {
    Note create(Note note);
    Note update(Note note);
    Optional<Note> findOwned(UUID noteId, UUID userId);
    PageResult<Note> listOwned(UUID userId, UUID subjectId, PageQuery page);
    PageResult<Note> searchOwned(UUID userId, String query, PageQuery page);
    long countSources(UUID userId, UUID subjectId, Set<UUID> noteIds);
    void detachSources(UUID noteId);
    void delete(Note note);
}

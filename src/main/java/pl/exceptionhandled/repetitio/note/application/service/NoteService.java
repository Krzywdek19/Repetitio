package pl.exceptionhandled.repetitio.note.application.service;

import java.time.Clock;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.exceptionhandled.repetitio.note.application.port.in.NoteAccess;
import pl.exceptionhandled.repetitio.note.application.port.out.NoteStore;
import pl.exceptionhandled.repetitio.note.domain.Note;
import pl.exceptionhandled.repetitio.note.domain.NoteContent;
import pl.exceptionhandled.repetitio.shared.application.PageQuery;
import pl.exceptionhandled.repetitio.shared.application.PageResult;
import pl.exceptionhandled.repetitio.shared.domain.Checks;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;
import pl.exceptionhandled.repetitio.subject.application.port.in.SubjectAccess;

@Service
@Transactional(readOnly = true)
public class NoteService implements NoteAccess {
    private final NoteStore notes;
    private final SubjectAccess subjects;
    private final Clock clock;

    public NoteService(NoteStore notes, SubjectAccess subjects, Clock clock) {
        this.notes = notes;
        this.subjects = subjects;
        this.clock = clock;
    }

    @Transactional
    public Note create(UUID userId, Create command) {
        subjects.requireOwned(command.subjectId(), userId);
        var now = clock.instant();
        return notes.create(new Note(UUID.randomUUID(), command.subjectId(), command.title(), command.content(), now, now, 0));
    }

    public Note get(UUID noteId, UUID userId) {
        return notes.findOwned(noteId, userId).orElseThrow(DomainException::notFound);
    }

    public PageResult<Note> list(UUID userId, UUID subjectId, PageQuery page) {
        subjects.requireOwned(subjectId, userId);
        return notes.listOwned(userId, subjectId, page);
    }

    public PageResult<Note> search(UUID userId, String query, PageQuery page) {
        return notes.searchOwned(userId, Checks.text(query, 200, "Search query"), page);
    }

    @Transactional
    public Note update(UUID userId, Update command) {
        Note existing = get(command.noteId(), userId);
        subjects.requireOwned(command.subjectId(), userId);
        Note updated = existing.update(command.subjectId(), command.title(), command.content(), command.version(), clock.instant());
        if (!existing.subjectId().equals(updated.subjectId())) {
            notes.detachSources(existing.id());
        }
        return notes.update(updated);
    }

    @Transactional
    public void delete(UUID noteId, UUID userId) {
        notes.delete(get(noteId, userId));
    }

    @Override
    public void requireSources(UUID userId, UUID subjectId, Set<UUID> noteIds) {
        if (!noteIds.isEmpty() && notes.countSources(userId, subjectId, noteIds) != noteIds.size()) {
            throw DomainException.notFound();
        }
    }

    public record Create(UUID subjectId, String title, NoteContent content) { }
    public record Update(UUID noteId, UUID subjectId, String title, NoteContent content, long version) { }
}

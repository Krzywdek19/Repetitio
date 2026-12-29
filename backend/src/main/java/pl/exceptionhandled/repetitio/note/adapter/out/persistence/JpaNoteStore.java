package pl.exceptionhandled.repetitio.note.adapter.out.persistence;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import pl.exceptionhandled.repetitio.note.application.port.out.NoteStore;
import pl.exceptionhandled.repetitio.note.domain.Note;
import pl.exceptionhandled.repetitio.shared.application.PageQuery;
import pl.exceptionhandled.repetitio.shared.application.PageResult;

@Component
public class JpaNoteStore implements NoteStore {
    private final NoteRepository repository;

    public JpaNoteStore(NoteRepository repository) { this.repository = repository; }

    @Override public Note create(Note note) {
        return repository.saveAndFlush(NoteEntity.from(note, null)).toDomain();
    }
    @Override public Note update(Note note) {
        return repository.saveAndFlush(NoteEntity.from(note, note.version())).toDomain();
    }
    @Override public Optional<Note> findOwned(UUID noteId, UUID userId) {
        return repository.findOwned(noteId, userId).map(NoteEntity::toDomain);
    }
    @Override public PageResult<Note> listOwned(UUID userId, UUID subjectId, PageQuery query) {
        return result(repository.listOwned(userId, subjectId, PageRequest.of(query.page(), query.size())), query);
    }
    @Override public PageResult<Note> searchOwned(UUID userId, String text, PageQuery query) {
        return result(repository.searchOwned(userId, text, PageRequest.of(query.page(), query.size())), query);
    }
    @Override public long countSources(UUID userId, UUID subjectId, Set<UUID> noteIds) {
        return repository.countSources(userId, subjectId, noteIds);
    }
    @Override public void detachSources(UUID noteId) { repository.detachSources(noteId); }
    @Override public void delete(Note note) {
        repository.delete(NoteEntity.from(note, note.version()));
        repository.flush();
    }
    private PageResult<Note> result(Page<NoteEntity> page, PageQuery query) {
        return new PageResult<>(page.map(NoteEntity::toDomain).getContent(), query.page(), query.size(), page.getTotalElements());
    }
}

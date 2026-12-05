package pl.exceptionhandled.repetitio.note.adapter.out.persistence;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import pl.exceptionhandled.repetitio.note.domain.Note;
import pl.exceptionhandled.repetitio.note.domain.NoteContent;

@Entity
@Table(name = "notes")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
class NoteEntity {
    @Id private UUID id;
    private UUID subjectId;
    private String title;
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> content;
    private String searchText;
    private Instant createdAt;
    private Instant updatedAt;
    @Version private Long version;

    Note toDomain() { return new Note(id, subjectId, title, new NoteContent(content), createdAt, updatedAt, version); }
    static NoteEntity from(Note note, Long version) {
        return new NoteEntity(note.id(), note.subjectId(), note.title(), note.content().document(), note.content().searchText(),
                note.createdAt(), note.updatedAt(), version);
    }
}

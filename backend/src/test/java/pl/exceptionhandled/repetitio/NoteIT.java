package pl.exceptionhandled.repetitio;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import pl.exceptionhandled.repetitio.auth.application.service.AccountService;
import pl.exceptionhandled.repetitio.auth.domain.Credentials;
import pl.exceptionhandled.repetitio.note.application.service.NoteService;
import pl.exceptionhandled.repetitio.note.domain.NoteContent;
import pl.exceptionhandled.repetitio.shared.application.PageQuery;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;
import pl.exceptionhandled.repetitio.subject.application.service.SubjectService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class NoteIT {
    @Autowired private AccountService accounts;
    @Autowired private SubjectService subjects;
    @Autowired private NoteService notes;

    @Test
    void shouldCreateSearchUpdateMoveAndDeleteNote() {
        UUID owner = user();
        var subject = subjects.create(owner, "Biology");
        var destination = subjects.create(owner, "Other");
        var note = notes.create(owner, new NoteService.Create(subject.id(), "Cell", content("Mitochondria")));
        assertThat(notes.get(note.id(), owner).content().searchText()).contains("Mitochondria");
        assertThat(notes.search(owner, "MITO", new PageQuery(0, 20)).items()).hasSize(1);
        assertThat(notes.search(owner, "' OR 1=1 --", new PageQuery(0, 20)).items()).isEmpty();
        var updated = notes.update(owner, new NoteService.Update(note.id(), destination.id(), "Moved", content("New"), 0));
        assertThat(updated.version()).isEqualTo(1);
        assertThat(notes.list(owner, subject.id(), new PageQuery(0, 20)).items()).isEmpty();
        assertThat(notes.list(owner, destination.id(), new PageQuery(0, 20)).items()).hasSize(1);
        assertThatThrownBy(() -> notes.update(owner,
                new NoteService.Update(note.id(), destination.id(), "Stale", content("Old"), 0)))
                .isInstanceOf(DomainException.class);
        notes.delete(note.id(), owner);
        assertThatThrownBy(() -> notes.get(note.id(), owner)).hasMessage("Resource not found.");
    }

    @Test
    void shouldRejectCrossAccountReadsWritesMovesAndSearch() {
        UUID owner = user();
        UUID other = user();
        var subject = subjects.create(owner, "Private");
        var otherSubject = subjects.create(other, "Other");
        var note = notes.create(owner, new NoteService.Create(subject.id(), "Private", content("Secret")));
        assertThatThrownBy(() -> notes.get(note.id(), other)).hasMessage("Resource not found.");
        assertThatThrownBy(() -> notes.list(other, subject.id(), new PageQuery(0, 20))).hasMessage("Resource not found.");
        assertThatThrownBy(() -> notes.create(other, new NoteService.Create(subject.id(), "Bad", content("Bad"))))
                .hasMessage("Resource not found.");
        assertThatThrownBy(() -> notes.update(owner,
                new NoteService.Update(note.id(), otherSubject.id(), "Bad", content("Bad"), 0)))
                .hasMessage("Resource not found.");
        assertThatThrownBy(() -> notes.delete(note.id(), other)).hasMessage("Resource not found.");
        assertThat(notes.search(other, "Secret", new PageQuery(0, 20)).items()).isEmpty();
    }

    static NoteContent content(String text) {
        return new NoteContent(Map.of("type", "doc", "content", List.of(
                Map.of("type", "paragraph", "content", List.of(Map.of("type", "text", "text", text))))));
    }

    private UUID user() {
        return accounts.register(new Credentials(UUID.randomUUID() + "@example.test", "A long note password!"),
                UUID.randomUUID().toString()).id();
    }
}

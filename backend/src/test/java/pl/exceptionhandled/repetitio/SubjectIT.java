package pl.exceptionhandled.repetitio;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import pl.exceptionhandled.repetitio.auth.application.service.AccountService;
import pl.exceptionhandled.repetitio.auth.domain.Credentials;
import pl.exceptionhandled.repetitio.shared.application.PageQuery;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;
import pl.exceptionhandled.repetitio.subject.application.service.SubjectService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class SubjectIT {
    @Autowired private AccountService accounts;
    @Autowired private SubjectService subjects;

    @Test
    void shouldCreateListRenameAndDeleteOwnedSubject() {
        UUID userId = user();
        var subject = subjects.create(userId, "Biology");
        assertThat(subjects.list(userId, new PageQuery(0, 20)).items()).hasSize(1);
        var renamed = subjects.rename(userId, new SubjectService.Rename(subject.id(), "Chemistry", subject.version()));
        assertThat(renamed.name()).isEqualTo("Chemistry");
        assertThat(renamed.version()).isEqualTo(1);
        subjects.delete(subject.id(), userId);
        assertThatThrownBy(() -> subjects.get(subject.id(), userId)).isInstanceOf(DomainException.class);
    }

    @Test
    void shouldHideOtherUsersSubjectsAndRejectStaleUpdates() {
        UUID owner = user();
        UUID other = user();
        var subject = subjects.create(owner, "Private");
        assertThat(subjects.list(other, new PageQuery(0, 20)).items()).isEmpty();
        assertThatThrownBy(() -> subjects.get(subject.id(), other)).hasMessage("Resource not found.");
        assertThatThrownBy(() -> subjects.delete(subject.id(), other)).hasMessage("Resource not found.");
        assertThatThrownBy(() -> subjects.rename(other, new SubjectService.Rename(subject.id(), "Stolen", 0)))
                .hasMessage("Resource not found.");
        subjects.rename(owner, new SubjectService.Rename(subject.id(), "Updated", 0));
        assertThatThrownBy(() -> subjects.rename(owner, new SubjectService.Rename(subject.id(), "Stale", 0)))
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.kind()).isEqualTo(DomainException.Kind.CONFLICT));
    }

    private UUID user() {
        return accounts.register(new Credentials(UUID.randomUUID() + "@example.test", "A long subject password!"),
                UUID.randomUUID().toString()).id();
    }
}

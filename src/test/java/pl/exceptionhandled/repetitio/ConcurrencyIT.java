package pl.exceptionhandled.repetitio;

import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.context.ActiveProfiles;
import pl.exceptionhandled.repetitio.auth.application.service.AccountService;
import pl.exceptionhandled.repetitio.auth.domain.Credentials;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;
import pl.exceptionhandled.repetitio.subject.application.service.SubjectService;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class ConcurrencyIT {
    @Autowired private AccountService accounts;
    @Autowired private SubjectService subjects;

    @Test
    void shouldAllowOnlyOneConcurrentRegistrationForNormalizedEmail() throws Exception {
        var credentials = new Credentials(UUID.randomUUID() + "@example.test", "A long race password!");
        var barrier = new CyclicBarrier(2);
        Callable<Boolean> register = () -> {
            barrier.await();
            try {
                accounts.register(credentials, UUID.randomUUID().toString());
                return true;
            } catch (DataIntegrityViolationException exception) {
                return false;
            }
        };
        assertThat(successes(register)).isEqualTo(1);
        assertThat(accounts.authenticate(credentials, UUID.randomUUID().toString()).email()).isEqualTo(credentials.email());
    }

    @Test
    void shouldPreventConcurrentLostSubjectUpdates() throws Exception {
        var owner = accounts.register(new Credentials(UUID.randomUUID() + "@example.test", "A long race password!"),
                UUID.randomUUID().toString()).id();
        var subject = subjects.create(owner, "Original");
        var barrier = new CyclicBarrier(2);
        Callable<Boolean> rename = () -> {
            barrier.await();
            try {
                subjects.rename(owner, new SubjectService.Rename(subject.id(), UUID.randomUUID().toString(), 0));
                return true;
            } catch (OptimisticLockingFailureException exception) {
                return false;
            } catch (DomainException exception) {
                assertThat(exception.kind()).isEqualTo(DomainException.Kind.CONFLICT);
                return false;
            }
        };
        assertThat(successes(rename)).isEqualTo(1);
        assertThat(subjects.get(subject.id(), owner).version()).isEqualTo(1);
    }

    private long successes(Callable<Boolean> action) throws Exception {
        try (var executor = Executors.newFixedThreadPool(2)) {
            long successes = 0;
            for (var result : executor.invokeAll(java.util.List.of(action, action))) {
                if (result.get()) { successes++; }
            }
            return successes;
        }
    }
}

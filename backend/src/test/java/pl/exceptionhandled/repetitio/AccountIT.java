package pl.exceptionhandled.repetitio;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import pl.exceptionhandled.repetitio.auth.application.service.AccountService;
import pl.exceptionhandled.repetitio.auth.domain.Credentials;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class AccountIT {
    @Autowired
    private AccountService accounts;

    @Test
    void shouldRegisterAndAuthenticateUsingRealArgon2id() {
        var credentials = credentials();
        String ip = UUID.randomUUID().toString();
        long started = System.nanoTime();
        var account = accounts.register(credentials, ip);
        assertThat(account.passwordHash()).startsWith("$argon2id$v=19$m=65536,t=3,p=1$");
        assertThat(account.passwordHash()).doesNotContain(credentials.password());
        assertThat(accounts.authenticate(credentials, ip).id()).isEqualTo(account.id());
        System.out.println("Argon2 registration + verification milliseconds: "
                + (System.nanoTime() - started) / 1_000_000);
    }

    @Test
    void shouldRejectDuplicateNormalizedEmailAndInvalidCredentials() {
        var credentials = credentials();
        String ip = UUID.randomUUID().toString();
        accounts.register(credentials, ip);
        assertThatThrownBy(() -> accounts.register(
                new Credentials(credentials.email().toUpperCase(java.util.Locale.ROOT), credentials.password()), ip))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> accounts.authenticate(
                new Credentials(credentials.email(), "Incorrect password value"), ip))
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.kind()).isEqualTo(DomainException.Kind.UNAUTHORIZED));
        assertThatThrownBy(() -> accounts.authenticate(credentials(), ip))
                .hasMessage("Authentication failed.");
    }

    private Credentials credentials() {
        return new Credentials(UUID.randomUUID() + "@example.test", "A long secure passphrase!");
    }
}

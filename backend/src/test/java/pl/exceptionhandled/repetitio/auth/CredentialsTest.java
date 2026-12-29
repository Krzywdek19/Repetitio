package pl.exceptionhandled.repetitio.auth;

import org.junit.jupiter.api.Test;
import pl.exceptionhandled.repetitio.auth.domain.Credentials;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CredentialsTest {
    @Test
    void shouldNormalizeEmailWithoutTruncatingPassword() {
        var credentials = new Credentials(" Person@Example.Test ", "  A long passphrase!  ");
        assertThat(credentials.email()).isEqualTo("person@example.test");
        assertThat(credentials.password()).isEqualTo("  A long passphrase!  ");
        assertThat(credentials.toString()).doesNotContain("passphrase", "Person");
    }

    @Test
    void shouldRejectInvalidCredentialSizes() {
        assertThatThrownBy(() -> new Credentials("a@example.test", "short")).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> new Credentials("a@example.test", "x".repeat(129)))
                .isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> new Credentials("not-an-email", "x".repeat(15)))
                .isInstanceOf(DomainException.class);
    }
}

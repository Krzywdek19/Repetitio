package pl.exceptionhandled.repetitio;

import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import pl.exceptionhandled.repetitio.auth.application.service.AccountService;
import pl.exceptionhandled.repetitio.auth.application.service.SessionService;
import pl.exceptionhandled.repetitio.auth.application.port.out.SecurityStore;
import pl.exceptionhandled.repetitio.auth.domain.Credentials;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class RefreshSessionIT {
    @Autowired private AccountService accounts;
    @Autowired private SessionService sessions;
    @Autowired private SecurityStore security;
    @Autowired private JwtDecoder decoder;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void shouldRotateDigestOnlyTokensAndRevokeFamilyOnReplay() {
        var first = start();
        var second = sessions.refresh(first.refreshToken());
        assertThat(second.refreshToken()).isNotEqualTo(first.refreshToken());
        assertThat(second.refreshExpiresAt()).isEqualTo(first.refreshExpiresAt());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM refresh_tokens WHERE digest = ?",
                Integer.class, first.refreshToken())).isZero();
        assertThatThrownBy(() -> sessions.refresh(first.refreshToken())).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> sessions.refresh(second.refreshToken())).isInstanceOf(DomainException.class);
    }

    @Test
    void shouldAdmitOnlyOneConcurrentRotationAndRevokeFamily() throws Exception {
        var first = start();
        var barrier = new CyclicBarrier(2);
        Callable<SessionService.SessionTokens> rotate = () -> {
            barrier.await();
            try {
                return sessions.refresh(first.refreshToken());
            } catch (DomainException exception) {
                assertThat(exception.kind()).isEqualTo(DomainException.Kind.UNAUTHORIZED);
                return null;
            }
        };
        var successes = new ArrayList<SessionService.SessionTokens>();
        try (var executor = Executors.newFixedThreadPool(2)) {
            for (var result : executor.invokeAll(java.util.List.of(rotate, rotate))) {
                var tokens = result.get();
                if (tokens != null) { successes.add(tokens); }
            }
        }
        assertThat(successes).hasSize(1);
        assertThatThrownBy(() -> sessions.refresh(successes.getFirst().refreshToken()))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void shouldLogoutCurrentAccessTokenAndRefreshFamily() {
        var first = start();
        var jwt = decoder.decode(first.accessToken());
        sessions.logout(new SessionService.Logout(UUID.fromString(jwt.getSubject()),
                UUID.fromString(jwt.getClaimAsString("sid")), jwt.getId(), jwt.getExpiresAt()));
        assertThat(security.isRevoked(jwt.getId())).isTrue();
        assertThatThrownBy(() -> sessions.refresh(first.refreshToken())).isInstanceOf(DomainException.class);
    }

    private SessionService.SessionTokens start() {
        var account = accounts.register(
                new Credentials(UUID.randomUUID() + "@example.test", "A long refresh passphrase!"),
                UUID.randomUUID().toString());
        return sessions.start(account.id());
    }
}

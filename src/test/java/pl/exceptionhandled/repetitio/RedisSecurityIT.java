package pl.exceptionhandled.repetitio;

import java.time.Duration;
import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import pl.exceptionhandled.repetitio.auth.application.port.out.SecurityStore;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class RedisSecurityIT {
    @Autowired
    private SecurityStore security;

    @Test
    void shouldLimitConcurrentRequestsAtomically() throws Exception {
        String identity = UUID.randomUUID().toString();
        int requestCount = 12;
        CyclicBarrier start = new CyclicBarrier(requestCount);
        var tasks = new ArrayList<Callable<Boolean>>();
        for (int index = 0; index < requestCount; index++) {
            tasks.add(() -> {
                start.await();
                try {
                    security.consume("concurrent-test", identity, 5, Duration.ofMinutes(1));
                    return true;
                } catch (DomainException exception) {
                    assertThat(exception.kind()).isEqualTo(DomainException.Kind.RATE_LIMITED);
                    assertThat(exception.retryAfterSeconds()).isPositive();
                    return false;
                }
            });
        }
        try (var executor = Executors.newFixedThreadPool(requestCount)) {
            long allowed = 0;
            for (var result : executor.invokeAll(tasks)) {
                if (result.get()) { allowed++; }
            }
            assertThat(allowed).isEqualTo(5);
        }
    }

    @Test
    void shouldRevokeAccessTokensAndReturnRetryDelay() {
        String tokenId = UUID.randomUUID().toString();
        assertThat(security.isRevoked(tokenId)).isFalse();
        security.revoke(tokenId, Duration.ofMinutes(1));
        assertThat(security.isRevoked(tokenId)).isTrue();
        security.consume("single-test", tokenId, 1, Duration.ofMinutes(1));
        assertThatThrownBy(() -> security.consume("single-test", tokenId, 1, Duration.ofMinutes(1)))
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.retryAfterSeconds()).isBetween(1L, 60L));
    }
}

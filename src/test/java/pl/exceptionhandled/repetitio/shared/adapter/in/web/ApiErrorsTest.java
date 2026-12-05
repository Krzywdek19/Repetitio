package pl.exceptionhandled.repetitio.shared.adapter.in.web;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

import static org.assertj.core.api.Assertions.assertThat;

class ApiErrorsTest {
    private final ApiErrors errors = new ApiErrors();

    @Test
    void shouldHidePersistenceDetails() {
        var problem = errors.handleConflict(new DataIntegrityViolationException("secret SQL"));
        assertThat(problem.getStatus()).isEqualTo(409);
        assertThat(problem.getDetail()).doesNotContain("secret", "SQL");
    }

    @Test
    void shouldReturnRateLimitRetryDelay() {
        var response = errors.handleDomain(new DomainException(
                DomainException.Kind.RATE_LIMITED, "Too many requests.", 30));
        assertThat(response.getStatusCode().value()).isEqualTo(429);
        assertThat(response.getHeaders().getFirst("Retry-After")).isEqualTo("30");
    }
}

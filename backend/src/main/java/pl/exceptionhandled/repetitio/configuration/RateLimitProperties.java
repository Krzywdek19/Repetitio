package pl.exceptionhandled.repetitio.configuration;

import java.time.Duration;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.rate-limit")
public record RateLimitProperties(
        @Valid Limit loginAccount,
        @Valid Limit loginIp,
        @Valid Limit registrationIp,
        @Valid Limit refreshSession) {
    public record Limit(@Min(1) int maximum, Duration window) {
        public Limit {
            if (window == null || window.isNegative() || window.isZero()) {
                throw new IllegalArgumentException("Rate limit window must be positive.");
            }
        }
    }
}

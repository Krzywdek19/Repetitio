package pl.exceptionhandled.repetitio.configuration;

import java.nio.file.Path;
import java.time.Duration;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.jwt")
public record JwtProperties(@NotNull Path privateKeyPath, @NotNull Path publicKeyPath,
        @NotBlank String issuer, @NotBlank String audience, @NotBlank String keyId,
        @NotNull Duration accessTokenTtl, @NotNull Duration refreshTokenTtl) {
    public JwtProperties {
        validateLifetime(accessTokenTtl, Duration.ofDays(1));
        validateLifetime(refreshTokenTtl, Duration.ofDays(30));
    }

    private static void validateLifetime(Duration value, Duration maximum) {
        if (value == null || value.compareTo(Duration.ofSeconds(1)) < 0 || value.compareTo(maximum) > 0) {
            throw new IllegalArgumentException("Invalid token lifetime.");
        }
    }
}

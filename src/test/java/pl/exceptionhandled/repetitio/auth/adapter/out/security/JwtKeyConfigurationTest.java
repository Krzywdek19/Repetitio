package pl.exceptionhandled.repetitio.auth.adapter.out.security;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPairGenerator;
import java.security.spec.ECGenParameterSpec;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.security.oauth2.jwt.JwtException;
import pl.exceptionhandled.repetitio.configuration.JwtProperties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtKeyConfigurationTest {
    @TempDir Path directory;
    private final JwtKeyConfiguration configuration = new JwtKeyConfiguration();

    @Test
    void shouldValidateSignedTokensUsingControllableTimeAndRejectExpiration() throws Exception {
        var properties = keys("valid", "secp256r1");
        var key = configuration.signingKey(properties);
        Clock now = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
        var token = new Es256AccessTokens(configuration.jwtEncoder(key), properties, now)
                .issue(UUID.randomUUID(), UUID.randomUUID());
        assertThat(configuration.jwtDecoder(key, properties, now).decode(token.value()).getAudience()).contains("repetitio-api");
        Clock later = Clock.offset(now, Duration.ofMinutes(16));
        assertThatThrownBy(() -> configuration.jwtDecoder(key, properties, later).decode(token.value()))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void shouldRejectIncorrectlySignedTokensAndMismatchedKeyFiles() throws Exception {
        var first = keys("first", "secp256r1");
        var second = keys("second", "secp256r1");
        var firstKey = configuration.signingKey(first);
        var secondKey = configuration.signingKey(second);
        var token = new Es256AccessTokens(configuration.jwtEncoder(firstKey), first, Clock.systemUTC())
                .issue(UUID.randomUUID(), UUID.randomUUID());
        assertThatThrownBy(() -> configuration.jwtDecoder(secondKey, second, Clock.systemUTC()).decode(token.value()))
                .isInstanceOf(JwtException.class);
        var mismatch = new JwtProperties(first.privateKeyPath(), second.publicKeyPath(), first.issuer(),
                first.audience(), first.keyId(), first.accessTokenTtl(), first.refreshTokenTtl());
        assertThatThrownBy(() -> configuration.signingKey(mismatch)).hasMessageContaining("do not match");
    }

    @Test
    void shouldRejectNonP256KeysAtStartup() throws Exception {
        var properties = keys("wrong-curve", "secp384r1");
        assertThatThrownBy(() -> configuration.signingKey(properties)).hasMessageContaining("P-256");
    }

    private JwtProperties keys(String prefix, String curve) throws Exception {
        var generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(new ECGenParameterSpec(curve));
        var pair = generator.generateKeyPair();
        Path privateKey = write(prefix + "-private.pem", "PRIVATE KEY", pair.getPrivate().getEncoded());
        Path publicKey = write(prefix + "-public.pem", "PUBLIC KEY", pair.getPublic().getEncoded());
        return new JwtProperties(privateKey, publicKey, "repetitio", "repetitio-api", "test",
                Duration.ofMinutes(15), Duration.ofDays(7));
    }

    private Path write(String name, String label, byte[] bytes) throws Exception {
        return Files.writeString(directory.resolve(name), "-----BEGIN " + label + "-----\n"
                + Base64.getEncoder().encodeToString(bytes) + "\n-----END " + label + "-----");
    }
}

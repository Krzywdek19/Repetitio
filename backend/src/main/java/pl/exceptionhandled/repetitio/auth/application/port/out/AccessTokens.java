package pl.exceptionhandled.repetitio.auth.application.port.out;

import java.time.Instant;
import java.util.UUID;

public interface AccessTokens {
    IssuedToken issue(UUID userId, UUID sessionId);
    record IssuedToken(String value, Instant expiresAt) { }
}

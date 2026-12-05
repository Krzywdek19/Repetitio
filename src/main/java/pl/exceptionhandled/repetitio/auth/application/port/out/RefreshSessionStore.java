package pl.exceptionhandled.repetitio.auth.application.port.out;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import pl.exceptionhandled.repetitio.auth.domain.RefreshSession;

public interface RefreshSessionStore {
    void create(RefreshSession session, String tokenDigest);
    Optional<UUID> findSessionId(String tokenDigest);
    Optional<RefreshSession> rotate(String previousDigest, String nextDigest, Instant now);
    void revoke(UUID sessionId, UUID userId, Instant now);
}

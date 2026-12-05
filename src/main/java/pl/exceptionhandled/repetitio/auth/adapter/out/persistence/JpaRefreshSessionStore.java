package pl.exceptionhandled.repetitio.auth.adapter.out.persistence;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pl.exceptionhandled.repetitio.auth.application.port.out.RefreshSessionStore;
import pl.exceptionhandled.repetitio.auth.domain.RefreshSession;

@Component
public class JpaRefreshSessionStore implements RefreshSessionStore {
    private final RefreshSessionRepository sessions;
    private final RefreshTokenRepository tokens;

    public JpaRefreshSessionStore(RefreshSessionRepository sessions, RefreshTokenRepository tokens) {
        this.sessions = sessions;
        this.tokens = tokens;
    }

    @Override
    @Transactional
    public void create(RefreshSession session, String tokenDigest) {
        sessions.saveAndFlush(new RefreshSessionEntity(session.id(), session.userId(),
                session.createdAt(), session.expiresAt(), null));
        tokens.saveAndFlush(new RefreshTokenEntity(tokenDigest, session.id(), session.createdAt(), null));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> findSessionId(String tokenDigest) {
        return tokens.findSessionId(tokenDigest);
    }

    @Override
    @Transactional
    public Optional<RefreshSession> rotate(String previousDigest, String nextDigest, Instant now) {
        var sessionId = tokens.findSessionId(previousDigest);
        if (sessionId.isEmpty()) {
            return Optional.empty();
        }
        var session = sessions.lockById(sessionId.orElseThrow()).orElseThrow();
        var token = tokens.findById(previousDigest).orElseThrow();
        if (!session.isActive(now)) {
            return Optional.empty();
        }
        if (token.getConsumedAt() != null) {
            // Return failure instead of throwing so replay revocation commits.
            session.revoke(now);
            return Optional.empty();
        }
        token.consume(now);
        tokens.saveAndFlush(new RefreshTokenEntity(nextDigest, session.getId(), now, null));
        return Optional.of(session.toDomain());
    }

    @Override
    @Transactional
    public void revoke(UUID sessionId, UUID userId, Instant now) {
        sessions.lockById(sessionId).filter(session -> session.getUserId().equals(userId))
                .ifPresent(session -> session.revoke(now));
    }
}

package pl.exceptionhandled.repetitio.auth.application.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import pl.exceptionhandled.repetitio.auth.application.port.out.AccessTokens;
import pl.exceptionhandled.repetitio.auth.application.port.out.RefreshSecrets;
import pl.exceptionhandled.repetitio.auth.application.port.out.RefreshSessionStore;
import pl.exceptionhandled.repetitio.auth.application.port.out.SecurityStore;
import pl.exceptionhandled.repetitio.auth.domain.RefreshSession;
import pl.exceptionhandled.repetitio.configuration.JwtProperties;
import pl.exceptionhandled.repetitio.configuration.RateLimitProperties;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

@Service
public class SessionService {
    private final RefreshSessionStore sessions;
    private final RefreshSecrets secrets;
    private final AccessTokens accessTokens;
    private final SecurityStore security;
    private final JwtProperties jwt;
    private final RateLimitProperties limits;
    private final Clock clock;

    public SessionService(RefreshSessionStore sessions, RefreshSecrets secrets, AccessTokens accessTokens,
            SecurityStore security, JwtProperties jwt, RateLimitProperties limits, Clock clock) {
        this.sessions = sessions;
        this.secrets = secrets;
        this.accessTokens = accessTokens;
        this.security = security;
        this.jwt = jwt;
        this.limits = limits;
        this.clock = clock;
    }

    public SessionTokens start(UUID userId) {
        security.requireAvailable();
        Instant now = clock.instant().truncatedTo(java.time.temporal.ChronoUnit.MICROS);
        var session = new RefreshSession(UUID.randomUUID(), userId, now, now.plus(jwt.refreshTokenTtl()));
        String refreshToken = secrets.generate();
        sessions.create(session, secrets.digest(refreshToken));
        return issue(session, refreshToken);
    }

    public SessionTokens refresh(String refreshToken) {
        security.requireAvailable();
        String previousDigest = secrets.digest(refreshToken);
        UUID sessionId = sessions.findSessionId(previousDigest).orElseThrow(DomainException::unauthorized);
        var limit = limits.refreshSession();
        security.consume("refresh-session", sessionId.toString(), limit.maximum(), limit.window());
        String nextToken = secrets.generate();
        var session = sessions.rotate(previousDigest, secrets.digest(nextToken), clock.instant())
                .orElseThrow(DomainException::unauthorized);
        return issue(session, nextToken);
    }

    public void logout(Logout command) {
        security.revoke(command.tokenId(), Duration.between(clock.instant(), command.expiresAt()));
        sessions.revoke(command.sessionId(), command.userId(), clock.instant());
    }

    private SessionTokens issue(RefreshSession session, String refreshToken) {
        var access = accessTokens.issue(session.userId(), session.id());
        return new SessionTokens(access.value(), access.expiresAt(), refreshToken, session.expiresAt());
    }

    public record Logout(UUID userId, UUID sessionId, String tokenId, Instant expiresAt) { }
    public record SessionTokens(String accessToken, Instant expiresAt, String refreshToken, Instant refreshExpiresAt) {
        @Override public String toString() { return "SessionTokens[REDACTED]"; }
    }
}

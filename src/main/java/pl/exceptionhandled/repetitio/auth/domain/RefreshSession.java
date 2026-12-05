package pl.exceptionhandled.repetitio.auth.domain;

import java.time.Instant;
import java.util.UUID;

public record RefreshSession(UUID id, UUID userId, Instant createdAt, Instant expiresAt) { }

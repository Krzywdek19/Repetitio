package pl.exceptionhandled.repetitio.auth.domain;

import java.time.Instant;
import java.util.UUID;

public record Account(UUID id, String email, String passwordHash, Instant createdAt, Instant updatedAt) { }

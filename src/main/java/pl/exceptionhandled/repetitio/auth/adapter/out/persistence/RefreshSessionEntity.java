package pl.exceptionhandled.repetitio.auth.adapter.out.persistence;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import pl.exceptionhandled.repetitio.auth.domain.RefreshSession;

@Entity
@Table(name = "refresh_sessions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
class RefreshSessionEntity {
    @Id private UUID id;
    private UUID userId;
    private Instant createdAt;
    private Instant expiresAt;
    private Instant revokedAt;

    void revoke(Instant now) { revokedAt = now; }
    boolean isActive(Instant now) { return revokedAt == null && expiresAt.isAfter(now); }
    RefreshSession toDomain() { return new RefreshSession(id, userId, createdAt, expiresAt); }
}

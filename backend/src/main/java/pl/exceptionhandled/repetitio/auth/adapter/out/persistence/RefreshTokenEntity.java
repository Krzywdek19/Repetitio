package pl.exceptionhandled.repetitio.auth.adapter.out.persistence;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "refresh_tokens")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
class RefreshTokenEntity {
    @Id
    @org.hibernate.annotations.JdbcTypeCode(java.sql.Types.CHAR)
    @Column(length = 64)
    private String digest;
    private UUID sessionId;
    private Instant createdAt;
    private Instant consumedAt;

    void consume(Instant now) { consumedAt = now; }
}

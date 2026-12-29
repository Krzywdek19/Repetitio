package pl.exceptionhandled.repetitio.auth.adapter.out.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface RefreshTokenRepository extends JpaRepository<RefreshTokenEntity, String> {
    @Query("select token.sessionId from RefreshTokenEntity token where token.digest = :digest")
    Optional<UUID> findSessionId(String digest);
}

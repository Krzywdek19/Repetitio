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
import pl.exceptionhandled.repetitio.auth.domain.Account;

@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
class AccountEntity {
    @Id
    private UUID id;
    private String email;
    private String passwordHash;
    private Instant createdAt;
    private Instant updatedAt;

    Account toDomain() {
        return new Account(id, email, passwordHash, createdAt, updatedAt);
    }
}

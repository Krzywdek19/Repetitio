package pl.exceptionhandled.repetitio.subject.adapter.out.persistence;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import pl.exceptionhandled.repetitio.subject.domain.Subject;

@Entity
@Table(name = "subjects")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
class SubjectEntity {
    @Id private UUID id;
    private UUID userId;
    private String name;
    private Instant createdAt;
    private Instant updatedAt;
    @Version private Long version;

    Subject toDomain() { return new Subject(id, userId, name, createdAt, updatedAt, version); }
    static SubjectEntity from(Subject subject, Long version) {
        return new SubjectEntity(subject.id(), subject.userId(), subject.name(),
                subject.createdAt(), subject.updatedAt(), version);
    }
}

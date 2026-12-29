package pl.exceptionhandled.repetitio.subject.adapter.out.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface SubjectRepository extends JpaRepository<SubjectEntity, UUID> {
    Optional<SubjectEntity> findByIdAndUserId(UUID id, UUID userId);
    Page<SubjectEntity> findByUserId(UUID userId, Pageable page);
}

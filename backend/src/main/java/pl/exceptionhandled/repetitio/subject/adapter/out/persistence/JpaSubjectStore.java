package pl.exceptionhandled.repetitio.subject.adapter.out.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import pl.exceptionhandled.repetitio.shared.application.PageQuery;
import pl.exceptionhandled.repetitio.shared.application.PageResult;
import pl.exceptionhandled.repetitio.subject.application.port.out.SubjectStore;
import pl.exceptionhandled.repetitio.subject.domain.Subject;

@Component
public class JpaSubjectStore implements SubjectStore {
    private final SubjectRepository repository;

    public JpaSubjectStore(SubjectRepository repository) { this.repository = repository; }

    @Override
    public Subject create(Subject subject) {
        return repository.saveAndFlush(SubjectEntity.from(subject, null)).toDomain();
    }

    @Override
    public Subject update(Subject subject) {
        return repository.saveAndFlush(SubjectEntity.from(subject, subject.version())).toDomain();
    }

    @Override
    public Optional<Subject> findOwned(UUID subjectId, UUID userId) {
        return repository.findByIdAndUserId(subjectId, userId).map(SubjectEntity::toDomain);
    }

    @Override
    public PageResult<Subject> listOwned(UUID userId, PageQuery query) {
        var page = repository.findByUserId(userId, PageRequest.of(query.page(), query.size(), Sort.by("id")));
        return new PageResult<>(page.map(SubjectEntity::toDomain).getContent(), query.page(), query.size(), page.getTotalElements());
    }

    @Override
    public void delete(Subject subject) {
        repository.delete(SubjectEntity.from(subject, subject.version()));
        repository.flush();
    }
}

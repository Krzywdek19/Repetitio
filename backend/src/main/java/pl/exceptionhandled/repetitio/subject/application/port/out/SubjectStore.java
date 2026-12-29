package pl.exceptionhandled.repetitio.subject.application.port.out;

import java.util.Optional;
import java.util.UUID;
import pl.exceptionhandled.repetitio.shared.application.PageQuery;
import pl.exceptionhandled.repetitio.shared.application.PageResult;
import pl.exceptionhandled.repetitio.subject.domain.Subject;

public interface SubjectStore {
    Subject create(Subject subject);
    Subject update(Subject subject);
    Optional<Subject> findOwned(UUID subjectId, UUID userId);
    PageResult<Subject> listOwned(UUID userId, PageQuery page);
    void delete(Subject subject);
}

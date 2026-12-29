package pl.exceptionhandled.repetitio.subject.application.service;

import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.exceptionhandled.repetitio.shared.application.PageQuery;
import pl.exceptionhandled.repetitio.shared.application.PageResult;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;
import pl.exceptionhandled.repetitio.subject.application.port.in.SubjectAccess;
import pl.exceptionhandled.repetitio.subject.application.port.out.SubjectStore;
import pl.exceptionhandled.repetitio.subject.domain.Subject;

@Service
@Transactional(readOnly = true)
public class SubjectService implements SubjectAccess {
    private final SubjectStore subjects;
    private final Clock clock;

    public SubjectService(SubjectStore subjects, Clock clock) {
        this.subjects = subjects;
        this.clock = clock;
    }

    @Transactional
    public Subject create(UUID userId, String name) {
        var now = clock.instant();
        return subjects.create(new Subject(UUID.randomUUID(), userId, name, now, now, 0));
    }

    public Subject get(UUID subjectId, UUID userId) {
        return subjects.findOwned(subjectId, userId).orElseThrow(DomainException::notFound);
    }

    public PageResult<Subject> list(UUID userId, PageQuery page) {
        return subjects.listOwned(userId, page);
    }

    @Transactional
    public Subject rename(UUID userId, Rename command) {
        return subjects.update(get(command.subjectId(), userId)
                .rename(command.name(), command.version(), clock.instant()));
    }

    @Transactional
    public void delete(UUID subjectId, UUID userId) {
        subjects.delete(get(subjectId, userId));
    }

    @Override
    public void requireOwned(UUID subjectId, UUID userId) {
        get(subjectId, userId);
    }

    public record Rename(UUID subjectId, String name, long version) { }
}

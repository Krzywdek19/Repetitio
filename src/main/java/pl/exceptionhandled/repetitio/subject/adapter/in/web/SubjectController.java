package pl.exceptionhandled.repetitio.subject.adapter.in.web;

import java.time.Instant;
import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.exceptionhandled.repetitio.shared.application.PageQuery;
import pl.exceptionhandled.repetitio.shared.application.PageResult;
import pl.exceptionhandled.repetitio.subject.application.service.SubjectService;
import pl.exceptionhandled.repetitio.subject.domain.Subject;

@RestController
@RequestMapping("/api/v1/subjects")
public class SubjectController {
    private final SubjectService subjects;

    public SubjectController(SubjectService subjects) { this.subjects = subjects; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    SubjectResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateSubjectRequest body) {
        return SubjectResponse.from(subjects.create(UUID.fromString(jwt.getSubject()), body.name()));
    }

    @GetMapping("/{id}")
    SubjectResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return SubjectResponse.from(subjects.get(id, UUID.fromString(jwt.getSubject())));
    }

    @GetMapping
    PageResult<SubjectResponse> list(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        var result = subjects.list(UUID.fromString(jwt.getSubject()), new PageQuery(page, size));
        return new PageResult<>(result.items().stream().map(SubjectResponse::from).toList(),
                result.page(), result.size(), result.totalElements());
    }

    @PutMapping("/{id}")
    SubjectResponse rename(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody RenameSubjectRequest body) {
        return SubjectResponse.from(subjects.rename(UUID.fromString(jwt.getSubject()),
                new SubjectService.Rename(id, body.name(), body.version())));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        subjects.delete(id, UUID.fromString(jwt.getSubject()));
    }

    record CreateSubjectRequest(@NotBlank @Size(max = 120) String name) { }
    record RenameSubjectRequest(@NotBlank @Size(max = 120) String name, @NotNull @PositiveOrZero Long version) { }
    record SubjectResponse(UUID id, String name, Instant createdAt, Instant updatedAt, long version) {
        static SubjectResponse from(Subject subject) {
            return new SubjectResponse(subject.id(), subject.name(), subject.createdAt(), subject.updatedAt(), subject.version());
        }
    }
}

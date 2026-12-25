package pl.exceptionhandled.repetitio.note.adapter.in.web;

import java.time.Instant;
import java.util.Map;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.exceptionhandled.repetitio.note.application.service.NoteService;
import pl.exceptionhandled.repetitio.note.domain.Note;
import pl.exceptionhandled.repetitio.note.domain.NoteContent;
import pl.exceptionhandled.repetitio.shared.application.PageQuery;
import pl.exceptionhandled.repetitio.shared.application.PageResult;

@RestController
public class NoteController {
    private final NoteService notes;

    public NoteController(NoteService notes) { this.notes = notes; }

    @PostMapping("/api/v1/subjects/{id}/notes")
    @ResponseStatus(HttpStatus.CREATED)
    NoteResponse create(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody CreateNoteRequest body) {
        return NoteResponse.from(notes.create(UUID.fromString(jwt.getSubject()),
                new NoteService.Create(id, body.title(), new NoteContent(body.content()))));
    }

    @GetMapping("/api/v1/notes/{id}")
    NoteResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return NoteResponse.from(notes.get(id, UUID.fromString(jwt.getSubject())));
    }

    @GetMapping("/api/v1/subjects/{id}/notes")
    PageResult<NoteResponse> list(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return response(notes.list(UUID.fromString(jwt.getSubject()), id, new PageQuery(page, size)));
    }

    @GetMapping("/api/v1/notes")
    PageResult<NoteResponse> search(@AuthenticationPrincipal Jwt jwt, @RequestParam String query,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return response(notes.search(UUID.fromString(jwt.getSubject()), query, new PageQuery(page, size)));
    }

    @PutMapping("/api/v1/notes/{id}")
    NoteResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody UpdateNoteRequest body) {
        return NoteResponse.from(notes.update(UUID.fromString(jwt.getSubject()), new NoteService.Update(id,
                body.subjectId(), body.title(), new NoteContent(body.content()), body.version())));
    }

    @DeleteMapping("/api/v1/notes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        notes.delete(id, UUID.fromString(jwt.getSubject()));
    }

    private PageResult<NoteResponse> response(PageResult<Note> result) {
        return new PageResult<>(result.items().stream().map(NoteResponse::from).toList(),
                result.page(), result.size(), result.totalElements());
    }

    record CreateNoteRequest(@NotBlank @Size(max = 200) String title, @NotNull Map<String, Object> content) { }
    record UpdateNoteRequest(@NotNull UUID subjectId, @NotBlank @Size(max = 200) String title,
            @NotNull Map<String, Object> content, @NotNull @PositiveOrZero Long version) { }
    record NoteResponse(UUID id, UUID subjectId, String title, Map<String, Object> content,
            Instant createdAt, Instant updatedAt, long version) {
        static NoteResponse from(Note note) {
            return new NoteResponse(note.id(), note.subjectId(), note.title(), note.content().document(),
                    note.createdAt(), note.updatedAt(), note.version());
        }
    }
}

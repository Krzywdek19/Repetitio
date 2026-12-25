package pl.exceptionhandled.repetitio.learning.adapter.in.web;

import jakarta.validation.Valid;
import tools.jackson.databind.annotation.JsonDeserialize;
import pl.exceptionhandled.repetitio.shared.adapter.in.web.JsonInteger;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.exceptionhandled.repetitio.learning.application.service.StudyService;
import pl.exceptionhandled.repetitio.learning.domain.Study;

@RestController
@RequestMapping("/api/v1/decks/{deckId}/learning")
public class StudyController {
    private final StudyService service;

    public StudyController(StudyService service) {
        this.service = service;
    }

    @GetMapping("/queue")
    List<Study.Candidate> queue(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID deckId,
            @RequestParam(defaultValue = "20") int limit) {
        return service.queue(UUID.fromString(jwt.getSubject()), deckId, limit);
    }

    @PutMapping("/sessions/{sessionId}")
    Study.Opening open(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID deckId, @PathVariable UUID sessionId,
            @Valid @RequestBody OpenSession request) {
        return service.open(UUID.fromString(jwt.getSubject()), new Study.Run(deckId, sessionId),
                request.settingsVersion(), request.limit() == null ? 20 : request.limit().intValue());
    }

    @GetMapping("/sessions/{sessionId}")
    StudyService.View resume(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID deckId, @PathVariable UUID sessionId) {
        return service.resume(UUID.fromString(jwt.getSubject()), new Study.Run(deckId, sessionId));
    }

    @PutMapping("/sessions/{sessionId}/completion")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void complete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID deckId, @PathVariable UUID sessionId) {
        service.complete(UUID.fromString(jwt.getSubject()), new Study.Run(deckId, sessionId));
    }

    record OpenSession(@NotNull @PositiveOrZero @JsonDeserialize(using = JsonInteger.class) Long settingsVersion,
            @jakarta.validation.constraints.Min(1) @jakarta.validation.constraints.Max(50)
            @JsonDeserialize(using = JsonInteger.class) Long limit) { }
}

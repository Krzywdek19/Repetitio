package pl.exceptionhandled.repetitio.learning.adapter.in.web;

import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.UUID;
import java.time.Instant;
import tools.jackson.databind.annotation.JsonDeserialize;
import pl.exceptionhandled.repetitio.shared.adapter.in.web.JsonInteger;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import pl.exceptionhandled.repetitio.learning.application.service.ReviewService;
import pl.exceptionhandled.repetitio.learning.domain.Rating;
import pl.exceptionhandled.repetitio.learning.domain.Review;
import pl.exceptionhandled.repetitio.learning.domain.Study.Run;

@RestController
public class ReviewController {
    private final ReviewService service;

    public ReviewController(ReviewService service) {
        this.service = service;
    }

    @PutMapping("/api/v1/decks/{deckId}/learning/sessions/{sessionId}/items/{itemId}/attempts/{attemptId}")
    @ApiResponse(responseCode = "201", description = "Accepted", content = @Content(schema = @Schema(implementation = Review.class)))
    @ApiResponse(responseCode = "200", description = "Replay", content = @Content(schema = @Schema(implementation = Review.class)))
    ResponseEntity<Review> submit(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID deckId,
            @PathVariable UUID sessionId, @PathVariable UUID itemId, @PathVariable UUID attemptId,
            @RequestHeader("Idempotency-Key") @Pattern(regexp = "[0-9a-fA-F]{8}(?:-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}")
            String key, @Valid @RequestBody Grade body) {
        var command = new Review.Command(new Run(deckId, sessionId), itemId, attemptId, UUID.fromString(key), Rating.valueOf(body.rating()), body.activeMillis());
        var result = service.submit(UUID.fromString(jwt.getSubject()), command);
        return ResponseEntity.status(result.replay() ? 200 : 201).body(result.receipt());
    }

    @PutMapping("/api/v1/decks/{deckId}/learning/sessions/{sessionId}/attempts/{attemptId}/start")
    Instant start(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID deckId,
            @PathVariable UUID sessionId, @PathVariable UUID attemptId) {
        return service.start(UUID.fromString(jwt.getSubject()), new Run(deckId, sessionId), attemptId);
    }

    record Grade(@NotNull @Pattern(regexp = "AGAIN|HARD|GOOD|EASY") String rating,
            @JsonDeserialize(using = JsonInteger.class) Long activeMillis) { }
}

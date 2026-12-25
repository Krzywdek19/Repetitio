package pl.exceptionhandled.repetitio.flashcard.adapter.in.web;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import jakarta.validation.Valid;
import tools.jackson.databind.annotation.JsonDeserialize;
import pl.exceptionhandled.repetitio.shared.adapter.in.web.JsonInteger;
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
import pl.exceptionhandled.repetitio.flashcard.application.service.FlashcardService;
import pl.exceptionhandled.repetitio.flashcard.domain.Flashcard;
import pl.exceptionhandled.repetitio.shared.application.PageQuery;
import pl.exceptionhandled.repetitio.shared.application.PageResult;

@RestController
public class FlashcardController {
    private final FlashcardService flashcards;

    public FlashcardController(FlashcardService flashcards) { this.flashcards = flashcards; }

    @PostMapping("/api/v1/subjects/{id}/flashcards")
    @ResponseStatus(HttpStatus.CREATED)
    FlashcardResponse create(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody CreateFlashcardRequest body) {
        return FlashcardResponse.from(flashcards.create(UUID.fromString(jwt.getSubject()),
                new FlashcardService.Create(id, body.question(), body.answer(), body.sourceNoteIds())));
    }

    @PostMapping("/api/v1/decks/{id}/flashcards")
    @ResponseStatus(HttpStatus.CREATED)
    FlashcardResponse createInDeck(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody CreateFlashcardRequest body) {
        return FlashcardResponse.from(flashcards.createInDeck(UUID.fromString(jwt.getSubject()), id,
                body.question(), body.answer(), body.sourceNoteIds()));
    }

    @GetMapping("/api/v1/decks/{id}/flashcards")
    PageResult<FlashcardResponse> listDeck(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return response(flashcards.listDeck(UUID.fromString(jwt.getSubject()), id, new PageQuery(page, size)));
    }

    @GetMapping("/api/v1/flashcards/{id}")
    FlashcardResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return FlashcardResponse.from(flashcards.get(id, UUID.fromString(jwt.getSubject())));
    }

    @GetMapping("/api/v1/subjects/{id}/flashcards")
    PageResult<FlashcardResponse> list(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return response(flashcards.list(UUID.fromString(jwt.getSubject()), id, new PageQuery(page, size)));
    }

    private PageResult<FlashcardResponse> response(PageResult<Flashcard> result) {
        return new PageResult<>(result.items().stream().map(FlashcardResponse::from).toList(),
                result.page(), result.size(), result.totalElements());
    }

    @PutMapping("/api/v1/flashcards/{id}")
    FlashcardResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody UpdateFlashcardRequest body) {
        return FlashcardResponse.from(flashcards.update(UUID.fromString(jwt.getSubject()), new FlashcardService.Update(
                id, body.question(), body.answer(), body.sourceNoteIds(), body.version())));
    }

    @DeleteMapping("/api/v1/flashcards/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        flashcards.delete(id, UUID.fromString(jwt.getSubject()));
    }

    record CreateFlashcardRequest(@NotBlank @Size(max = 4000) String question, @NotBlank @Size(max = 8000) String answer,
            @NotNull @Size(max = 50) Set<@NotNull UUID> sourceNoteIds) { }
    record UpdateFlashcardRequest(@NotBlank @Size(max = 4000) String question, @NotBlank @Size(max = 8000) String answer,
            @NotNull @Size(max = 50) Set<@NotNull UUID> sourceNoteIds, @NotNull @PositiveOrZero @JsonDeserialize(using = JsonInteger.class) Long version) { }
    record FlashcardResponse(UUID id, UUID subjectId, UUID deckId, String question, String answer, Set<UUID> sourceNoteIds,
            Instant createdAt, Instant updatedAt, long version) {
        static FlashcardResponse from(Flashcard card) {
            return new FlashcardResponse(card.id(), card.subjectId(), card.deckId(), card.question(), card.answer(), card.sourceNoteIds(),
                    card.createdAt(), card.updatedAt(), card.version());
        }
    }
}

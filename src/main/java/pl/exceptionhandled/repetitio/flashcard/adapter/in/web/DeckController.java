package pl.exceptionhandled.repetitio.flashcard.adapter.in.web;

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
import pl.exceptionhandled.repetitio.flashcard.application.service.DeckService;
import pl.exceptionhandled.repetitio.flashcard.domain.Deck;
import pl.exceptionhandled.repetitio.shared.application.PageQuery;
import pl.exceptionhandled.repetitio.shared.application.PageResult;

@RestController
public class DeckController {
    private final DeckService decks;

    public DeckController(DeckService decks) {
        this.decks = decks;
    }

    @PostMapping("/api/v1/subjects/{id}/decks")
    @ResponseStatus(HttpStatus.CREATED)
    Deck create(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody CreateDeck body) {
        return decks.create(id, UUID.fromString(jwt.getSubject()), body.name());
    }

    @GetMapping("/api/v1/subjects/{id}/decks")
    PageResult<Deck> list(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return decks.list(id, UUID.fromString(jwt.getSubject()), new PageQuery(page, size));
    }

    @GetMapping("/api/v1/decks/{id}")
    Deck get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return decks.get(id, UUID.fromString(jwt.getSubject()));
    }

    @PutMapping("/api/v1/decks/{id}")
    Deck rename(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody RenameDeck body) {
        return decks.rename(id, UUID.fromString(jwt.getSubject()), body.name(), body.version());
    }

    @DeleteMapping("/api/v1/decks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        decks.delete(id, UUID.fromString(jwt.getSubject()));
    }

    record CreateDeck(@NotBlank @Size(max = 120) String name) { }
    record RenameDeck(@NotBlank @Size(max = 120) String name, @NotNull @PositiveOrZero @JsonDeserialize(using = JsonInteger.class) Long version) { }
}

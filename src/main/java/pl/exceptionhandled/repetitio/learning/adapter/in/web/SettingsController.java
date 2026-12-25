package pl.exceptionhandled.repetitio.learning.adapter.in.web;

import jakarta.validation.Valid;
import tools.jackson.databind.annotation.JsonDeserialize;
import pl.exceptionhandled.repetitio.shared.adapter.in.web.JsonInteger;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import pl.exceptionhandled.repetitio.learning.application.service.SettingsService;
import pl.exceptionhandled.repetitio.learning.domain.Schedulers;
import pl.exceptionhandled.repetitio.learning.domain.Schedulers.Settings;

@RestController
public class SettingsController {
    private final SettingsService service;

    public SettingsController(SettingsService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/learning/algorithms")
    Catalogue algorithms() {
        return new Catalogue(Schedulers.CATALOGUE, Schedulers.BUTTONS);
    }

    @GetMapping("/api/v1/decks/{deckId}/learning/settings")
    DeckSettings settings(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID deckId) {
        return response(service.get(UUID.fromString(jwt.getSubject()), deckId));
    }

    @PutMapping("/api/v1/decks/{deckId}/learning/settings")
    DeckSettings change(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID deckId,
            @Valid @RequestBody ChangeSettings body) {
        return response(service.change(UUID.fromString(jwt.getSubject()), deckId,
                new Settings(body.algorithm(), body.implementationVersion(), body.parameters(), body.version())));
    }

    private DeckSettings response(Settings settings) {
        return new DeckSettings(settings.algorithm(), settings.implementationVersion(), settings.parameters(),
                settings.version(), Schedulers.CATALOGUE, Map.of());
    }

    record Catalogue(List<Schedulers.Descriptor> algorithms, List<Schedulers.Button> ratings) { }
    record DeckSettings(String algorithm, String implementationVersion, Map<String, BigDecimal> parameters,
            long version, List<Schedulers.Descriptor> available, Map<String, String> disabledReasons) { }
    record ChangeSettings(@NotBlank String algorithm, @NotBlank String implementationVersion,
            @NotNull @Size(max = 1) Map<String, @NotNull BigDecimal> parameters,
            @NotNull @PositiveOrZero @JsonDeserialize(using = JsonInteger.class) Long version) { }
}

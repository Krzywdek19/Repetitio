package pl.exceptionhandled.repetitio.planning.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import pl.exceptionhandled.repetitio.learning.application.port.in.SelectedStudy;
import pl.exceptionhandled.repetitio.planning.application.service.GoalService;
import pl.exceptionhandled.repetitio.planning.application.service.PlanService;
import pl.exceptionhandled.repetitio.planning.domain.Plan;
import pl.exceptionhandled.repetitio.planning.domain.Preferences;
import pl.exceptionhandled.repetitio.planning.domain.Preferences.Action;
import pl.exceptionhandled.repetitio.planning.domain.Preferences.After;
import pl.exceptionhandled.repetitio.planning.domain.Preferences.Change;
import pl.exceptionhandled.repetitio.shared.adapter.in.web.JsonInteger;
import tools.jackson.databind.annotation.JsonDeserialize;

@RestController
@RequestMapping("/api/v1/decks/{deckId}/planning")
public class PlanningController {
    private final GoalService goals;
    private final PlanService plans;

    public PlanningController(GoalService goals, PlanService plans) {
        this.goals = goals;
        this.plans = plans;
    }

    private static UUID user(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    @GetMapping("/settings")
    @Operation(summary = "Read effective preferences and goal after elapsed local deadlines")
    Preferences current(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID deckId) {
        return goals.get(user(jwt), deckId);
    }

    static final class PauseFlag extends ValueDeserializer<Boolean> {
        @Override public Boolean deserialize(JsonParser parser, DeserializationContext context) {
            if (parser.hasToken(JsonToken.VALUE_TRUE)) return true;
            if (parser.hasToken(JsonToken.VALUE_FALSE)) return false;
            return context.reportInputMismatch(Boolean.class, "Expected a JSON boolean");
        }
    }

    static final class TargetDate extends ValueDeserializer<LocalDate> {
        @Override public LocalDate deserialize(JsonParser parser, DeserializationContext context) {
            if (parser.hasToken(JsonToken.VALUE_STRING)) {
                String value = parser.getString();
                if (value.length() == 10) {
                    try {
                        return LocalDate.parse(value);
                    } catch (DateTimeParseException invalid) {
                        return context.reportInputMismatch(LocalDate.class, "Invalid calendar date");
                    }
                }
            }
            return context.reportInputMismatch(LocalDate.class, "Expected YYYY-MM-DD");
        }
    }

    record PlanningSettings(@NotNull @PositiveOrZero @JsonDeserialize(using = JsonInteger.class) Long version,
                    @NotBlank @Size(max = 100) String zone, @NotNull @JsonDeserialize(using = PauseFlag.class) Boolean paused,
                    @Min(1) @Max(86400) @JsonDeserialize(using = JsonInteger.class) Long dailySeconds) { }

    @PutMapping("/settings")
    @Operation(summary = "Replace the daily budget, time zone and pause state")
    Preferences update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID deckId, @Valid @RequestBody PlanningSettings request) {
        return goals.change(user(jwt), deckId, request.version(), new Change(Action.SETTINGS, null, null, null, null,
                request.zone(), request.dailySeconds() == null ? null : request.dailySeconds().intValue(), request.paused()));
    }

    record GoalUpdate(@NotNull @PositiveOrZero @JsonDeserialize(using = JsonInteger.class) Long version,
                      @NotNull @Pattern(regexp = "CREATE|EDIT|REPLACE|CANCEL") String action,
                      UUID goalId, @JsonDeserialize(using = TargetDate.class) LocalDate date, @Pattern(regexp = "CONTINUE|PAUSE|NEXT_GOAL") String after,
                      @JsonDeserialize(using = TargetDate.class) LocalDate nextDate) { }

    @PutMapping("/goal")
    @Operation(summary = "Create, edit, replace or cancel the current goal with optimistic version checking")
    Preferences goal(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID deckId, @Valid @RequestBody GoalUpdate body) {
        var action = Action.valueOf(body.action());
        var policy = body.after() == null && action != Action.CANCEL ? After.CONTINUE
                : body.after() == null ? null : After.valueOf(body.after());
        return goals.change(user(jwt), deckId, body.version(), new Change(action, body.goalId(), body.date(),
                policy, body.nextDate(), null, null, null));
    }

    @PutMapping("/settlement")
    @Operation(summary = "Record elapsed periods once, including after downtime")
    Preferences settle(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID deckId) {
        return goals.settle(user(jwt), deckId);
    }

    @GetMapping("/revisions")
    @Operation(summary = "Read immutable deck and goal revisions before the exclusive version cursor")
    List<Preferences> history(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID deckId,
            @RequestParam(defaultValue = "9223372036854775807") long before,
            @RequestParam(defaultValue = "20") int size) {
        return goals.history(user(jwt), deckId, before, size);
    }

    @GetMapping("/plan")
    @Operation(summary = "Compute workload, conditional feasibility, practice and recommendations without writes")
    Plan plan(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID deckId) {
        return plans.get(user(jwt), deckId);
    }

    record PlannedOpening(@NotNull @Pattern(regexp = "[0-9a-f]{64}") String revision) { }

    @PutMapping("/sessions/{sessionId}")
    @Operation(summary = "Open or replay a selected learning session bound to the displayed revision")
    SelectedStudy.Receipt open(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID deckId,
            @PathVariable UUID sessionId, @Valid @RequestBody PlannedOpening request) {
        return plans.open(user(jwt), deckId, sessionId, request.revision());
    }
}

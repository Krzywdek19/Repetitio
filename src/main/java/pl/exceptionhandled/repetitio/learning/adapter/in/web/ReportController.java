package pl.exceptionhandled.repetitio.learning.adapter.in.web;

import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pl.exceptionhandled.repetitio.learning.application.service.ReportService;
import pl.exceptionhandled.repetitio.learning.domain.LearningStatistics;
import pl.exceptionhandled.repetitio.learning.domain.Review;
import pl.exceptionhandled.repetitio.shared.application.PageQuery;
import pl.exceptionhandled.repetitio.shared.application.PageResult;

@RestController
@RequestMapping("/api/v1/decks/{deckId}/learning")
public class ReportController {
    private final ReportService reports;

    public ReportController(ReportService reports) {
        this.reports = reports;
    }

    @GetMapping("/reviews")
    PageResult<Review> history(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID deckId,
            @RequestParam(required = false) UUID flashcardId, @RequestParam(required = false) UUID sessionId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return reports.history(UUID.fromString(jwt.getSubject()), deckId, flashcardId, sessionId, new PageQuery(page, size));
    }

    @GetMapping("/statistics")
    LearningStatistics statistics(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID deckId) {
        return reports.statistics(UUID.fromString(jwt.getSubject()), deckId);
    }
}

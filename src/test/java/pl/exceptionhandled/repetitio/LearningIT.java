package pl.exceptionhandled.repetitio;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import pl.exceptionhandled.repetitio.flashcard.application.service.DeckService;
import pl.exceptionhandled.repetitio.flashcard.application.service.FlashcardService;
import pl.exceptionhandled.repetitio.learning.application.service.SettingsService;
import pl.exceptionhandled.repetitio.learning.application.service.StudyService;
import pl.exceptionhandled.repetitio.learning.domain.Schedulers.Settings;
import pl.exceptionhandled.repetitio.learning.domain.Study.Run;
import pl.exceptionhandled.repetitio.learning.domain.Study.Status;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;
import pl.exceptionhandled.repetitio.subject.application.service.SubjectService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, LearningIT.Time.class})
class LearningIT {
    @Autowired private JdbcTemplate jdbc;
    @Autowired private StudyService study;
    @Autowired private DeckService decks;
    @Autowired private FlashcardService cards;
    @Autowired private SubjectService subjects;
    @Autowired private SettingsService settings;
    @Autowired private TestClock clock;
    private final UUID user = UUID.randomUUID();
    private UUID subject;
    private UUID deck;
    private UUID card;
    private Run run;

    @TestConfiguration
    static class Time {
        @Bean @Primary TestClock testClock() { return new TestClock(); }
    }

    static class TestClock extends Clock {
        private volatile Instant now;
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return Clock.fixed(now, zone); }
        @Override public Instant instant() { return now; }
    }

    @BeforeEach
    void prepare() {
        clock.now = Instant.parse("2026-03-28T23:59:30Z");
        jdbc.update("INSERT INTO users VALUES (?, ?, 'test-hash', now(), now())", user, user + "@example.test");
        subject = subjects.create(user, "Math").id();
        deck = decks.create(subject, user, "Fractions").id();
        card = cards.createInDeck(user, deck, "Q", "A", Set.of()).id();
        run = new Run(deck, UUID.randomUUID());
    }

    @Test
    void freezesOpeningAndOfferUntilCompletionOrEdit() {
        assertThat(study.queue(user, deck, 1)).extracting("flashcardId").containsExactly(card);
        var opening = study.open(user, run, 0, 20);
        var view = study.resume(user, run);
        assertThat(view.offer().flashcardId()).isEqualTo(card);
        assertThat(view.offer().question()).isEqualTo("Q");
        cards.createInDeck(user, deck, "Later", "A", Set.of());
        assertThat(study.open(user, run, 0, 20)).isEqualTo(opening);
        assertThat(study.resume(user, run)).isEqualTo(view);
        assertThatThrownBy(() -> study.open(user, run, 0, 1)).isInstanceOf(DomainException.class);
        cards.update(user, new FlashcardService.Update(card, "Edited", "A", Set.of(), 0));
        assertThat(study.resume(user, run).status()).isEqualTo(Status.STALE);
        study.complete(user, run);
        study.complete(user, run);
        assertThat(study.resume(user, run).status()).isEqualTo(Status.COMPLETED);
        assertThat(study.queue(user, deck, 20)).hasSize(2);
    }

    @Test
    void isolatesRunsAndChecksExpiryAndSettings() {
        UUID other = decks.create(subject, user, "Other").id();
        assertThat(study.queue(user, other, 50)).isEmpty();
        assertThatThrownBy(() -> study.queue(user, deck, 51)).isInstanceOf(DomainException.class);
        study.open(user, run, 0, 1);
        assertThatThrownBy(() -> study.resume(user, new Run(other, run.sessionId()))).hasMessage("Resource not found.");
        assertThatThrownBy(() -> study.resume(UUID.randomUUID(), run)).hasMessage("Resource not found.");
        clock.now = clock.now.plusSeconds(86400);
        assertThat(study.resume(user, run).status()).isEqualTo(Status.EXPIRED);
        Run another = new Run(deck, UUID.randomUUID());
        study.open(user, another, 0, 1);
        settings.change(user, deck, new Settings("FSRS", "fsrs6-1", Map.of(), 0));
        assertThat(study.resume(user, another).status()).isEqualTo(Status.SUPERSEDED);
    }
}

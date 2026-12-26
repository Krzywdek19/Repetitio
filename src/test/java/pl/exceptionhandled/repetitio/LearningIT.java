package pl.exceptionhandled.repetitio;

import pl.exceptionhandled.repetitio.learning.application.port.in.SelectedStudy;
import pl.exceptionhandled.repetitio.planning.application.service.PlanService;
import pl.exceptionhandled.repetitio.planning.application.service.GoalService;
import pl.exceptionhandled.repetitio.planning.domain.Preferences;
import java.time.LocalDate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import pl.exceptionhandled.repetitio.learning.application.service.ReportService;
import pl.exceptionhandled.repetitio.shared.application.PageQuery;
import pl.exceptionhandled.repetitio.learning.application.service.ReviewService;
import pl.exceptionhandled.repetitio.learning.domain.Review;
import pl.exceptionhandled.repetitio.learning.domain.Rating;
import pl.exceptionhandled.repetitio.learning.domain.Study.Kind;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;
import java.util.List;
import org.springframework.transaction.support.TransactionTemplate;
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

    @Autowired private ReviewService reviews;
    @Autowired private TransactionTemplate transactions;

    private Review.Command command(Run target, Rating rating) {
        var offer = study.resume(user, target).offer();
        return new Review.Command(target, offer.itemId(), offer.attemptId(), UUID.randomUUID(), rating);
    }

    private long attempts() {
        return jdbc.queryForObject("SELECT count(*) FROM accepted_reviews WHERE deck_id=?", Long.class, deck);
    }

    @Test
    void retriesOneFailureWithoutCreatingAdditionalPracticeAndStopsAtCap() {
        study.open(user, run, 0, 1);
        var command = command(run, Rating.AGAIN);
        var first = reviews.submit(user, command);
        assertThat(study.resume(user, run).status()).isEqualTo(Status.WAITING);
        assertThat(study.resume(user, run).nextEligibleAt()).isEqualTo(clock.now.plusSeconds(60));
        assertThat(reviews.submit(user, command).receipt()).isEqualTo(first.receipt());
        assertThatThrownBy(() -> reviews.submit(user, new Review.Command(run, command.itemId(),
                command.attemptId(), UUID.randomUUID(), Rating.AGAIN))).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> reviews.submit(user, new Review.Command(run, command.itemId(),
                command.attemptId(), command.retryKey(), Rating.GOOD))).isInstanceOf(DomainException.class);
        for (int i = 2; i <= 3; i++) {
            clock.now = clock.now.plusSeconds(60);
            var practice = command(run, Rating.AGAIN);
            clock.now = clock.now.minusNanos(1000);
            assertThatThrownBy(() -> reviews.submit(user, practice)).isInstanceOf(DomainException.class);
            clock.now = clock.now.plusNanos(1000);
            var result = reviews.submit(user, practice).receipt();
            assertThat(result.kind()).isEqualTo(Kind.PRACTICE);
            assertThat(result.sm2Applied()).isFalse();
            assertThat(result.baselineDueAt()).isEqualTo(first.receipt().baselineDueAt());
            assertThat(result.sequence()).isEqualTo(i);
        }
        assertThat(study.resume(user, run).status()).isEqualTo(Status.EXHAUSTED);
        study.complete(user, run);
        assertThat(reviews.submit(user, command).replay()).isTrue();
        assertThat(attempts()).isEqualTo(3);
    }

    @Test
    void switchesBothWaysWithoutChangingHistoryOrAssignedDates() {
        study.open(user, run, 0, 1);
        var initial = command(run, Rating.GOOD);
        var first = reviews.submit(user, initial).receipt();
        settings.change(user, deck, new Settings("FSRS", "fsrs6-1", Map.of(), 0));
        clock.now = first.baselineDueAt().minusNanos(1000);
        assertThat(study.queue(user, deck, 1)).isEmpty();
        clock.now = first.baselineDueAt();
        assertThat(study.queue(user, deck, 1).getFirst().kind()).isEqualTo(Kind.DUE);
        Run next = new Run(deck, UUID.randomUUID());
        study.open(user, next, 1, 1);
        var second = reviews.submit(user, command(next, Rating.GOOD)).receipt();
        assertThat(second.algorithm()).isEqualTo("FSRS");
        assertThat(second.baselineDueAt()).isAfter(clock.now.plusSeconds(2 * 86400));
        settings.change(user, deck, new Settings("SM2", "sm2-1", Map.of(), 1));
        assertThat(reviews.submit(user, initial).receipt()).isEqualTo(first);
        clock.now = second.baselineDueAt();
        Run last = new Run(deck, UUID.randomUUID());
        study.open(user, last, 2, 1);
        var third = reviews.submit(user, command(last, Rating.GOOD)).receipt();
        assertThat(third.baselineDueAt()).isEqualTo(clock.now.plusSeconds(15 * 86400));
        assertThat(third.sequence()).isEqualTo(3);
    }

    @Test
    void rollbackRestoresOfferAndBothProjections() {
        study.open(user, run, 0, 1);
        var before = study.resume(user, run);
        var command = command(run, Rating.AGAIN);
        transactions.executeWithoutResult(tx -> {
            reviews.submit(user, command);
            assertThat(attempts()).isOne();
            tx.setRollbackOnly();
        });
        assertThat(attempts()).isZero();
        assertThat(study.resume(user, run)).isEqualTo(before);
        assertThat(reviews.submit(user, command).replay()).isFalse();
    }

    @Test
    void serializesConcurrentRetriesAndCompetingSessions() throws Exception {
        study.open(user, run, 0, 1);
        var competing = new Run(deck, UUID.randomUUID());
        study.open(user, competing, 0, 1);
        var first = command(run, Rating.AGAIN);
        var second = command(competing, Rating.AGAIN);
        var gate = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(4)) {
            var requests = List.of(first, second, first, second).stream().map(c -> (Callable<String>) () -> {
                gate.await();
                try {
                    return reviews.submit(user, c).replay() ? "replay" : "accepted";
                } catch (DomainException ex) {
                    return ex.kind().name();
                }
            }).map(pool::submit).toList();
            gate.countDown();
            var results = new java.util.ArrayList<String>();
            for (var request : requests) {
                results.add(request.get(15, TimeUnit.SECONDS));
            }
            assertThat(results).containsExactlyInAnyOrder("accepted", "replay", "CONFLICT", "CONFLICT");
        }
        assertThat(attempts()).isOne();
        assertThat(study.resume(user, run).total() + study.resume(user, competing).total()).isEqualTo(3);
    }

    @Test
    void rejectsDeletedOrSupersededOffersAndRetainsContentFreeReceipts() {
        study.open(user, run, 0, 1);
        var old = command(run, Rating.HARD);
        settings.change(user, deck, new Settings("FSRS", "fsrs6-1", Map.of(), 0));
        assertThatThrownBy(() -> reviews.submit(user, old)).isInstanceOf(DomainException.class);
        Run next = new Run(deck, UUID.randomUUID());
        study.open(user, next, 1, 1);
        var current = command(next, Rating.GOOD);
        var receipt = reviews.submit(user, current).receipt();
        cards.delete(card, user);
        assertThat(study.queue(user, deck, 1)).isEmpty();
        assertThat(reviews.submit(user, current).receipt()).isEqualTo(receipt);
        assertThatThrownBy(() -> decks.delete(deck, user)).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        assertThatThrownBy(() -> subjects.delete(subject, user)).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        assertThat(attempts()).isOne();
    }

    @Autowired private ReportService reports;

    @Test
    void separatesPracticeFromInitialRecallAndPreservesHistoryAfterDeletion() {
        var empty = reports.statistics(user, deck);
        assertThat(empty.unseen()).isOne();
        assertThat(empty.all().getRecallFraction()).isNull();
        assertThat(empty.activeSeconds()).isNull();
        study.open(user, run, 0, 20);
        var failure = command(run, Rating.AGAIN);
        reviews.submit(user, failure);
        clock.now = clock.now.plusSeconds(60);
        var practice = reviews.submit(user, command(run, Rating.GOOD)).receipt();
        reviews.submit(user, failure);
        var stats = reports.statistics(user, deck);
        assertThat(stats.all().getAttempts()).isEqualTo(2);
        assertThat(stats.uniqueCardsReviewed()).isOne();
        assertThat(stats.introduced()).isOne();
        assertThat(stats.scheduled()).isOne();
        assertThat(stats.all().getRecallFraction()).isEqualTo(0.5);
        assertThat(stats.firstAttempts().getRecallFraction()).isZero();
        assertThat(stats.practice().getRecallFraction()).isOne();
        assertThat(stats.activeDays()).isEqualTo(2);
        var page = new PageQuery(0, 1);
        assertThat(reports.history(user, deck, card, run.sessionId(), page).items()).containsExactly(practice);
        clock.now = practice.baselineDueAt();
        assertThat(reports.statistics(user, deck).due()).isOne();
        cards.delete(card, user);
        assertThat(reports.statistics(user, deck).introduced()).isZero();
        assertThat(reports.history(user, deck, card, null, page).totalElements()).isEqualTo(2);
    }

    @Test
    void rejectsMixedHistoryFiltersAndForeignStatistics() {
        var other = decks.create(subject, user, "Other").id();
        var page = new PageQuery(0, 20);
        study.open(user, run, 0, 1);
        reviews.submit(user, command(run, Rating.EASY));
        assertThat(reports.statistics(user, other).all().getAttempts()).isZero();
        assertThatThrownBy(() -> reports.statistics(UUID.randomUUID(), deck)).hasMessage("Resource not found.");
        assertThatThrownBy(() -> reports.history(user, other, card, null, page)).hasMessage("Resource not found.");
        assertThatThrownBy(() -> reports.history(user, other, null, run.sessionId(), page)).hasMessage("Resource not found.");
        assertThatThrownBy(() -> reports.history(UUID.randomUUID(), deck, null, null, page)).hasMessage("Resource not found.");
    }

    @Test
    void boundsLockWaitWithoutBlockingAnotherDeckOrLosingRetry() throws Exception {
        UUID independent = decks.create(subject, user, "Independent").id();
        study.open(user, run, 0, 1);
        var grade = command(run, Rating.GOOD);
        var locked = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        try (var pool = Executors.newSingleThreadExecutor()) {
            var holder = pool.submit(() -> transactions.executeWithoutResult(tx -> {
                decks.lockOwned(deck, user);
                locked.countDown();
                try {
                    if (!release.await(15, TimeUnit.SECONDS)) { throw new AssertionError("Stuck writer"); }
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError(interrupted);
                }
            }));
            try {
                assertThat(locked.await(5, TimeUnit.SECONDS)).isTrue();
                settings.change(user, independent, new Settings("FSRS", "fsrs6-1", Map.of(), 0));
                assertThatThrownBy(() -> reviews.submit(user, grade)).isInstanceOf(PessimisticLockingFailureException.class);
                assertThat(attempts()).isZero();
            } finally {
                release.countDown();
            }
            holder.get(5, TimeUnit.SECONDS);
        }
        assertThat(reviews.submit(user, grade).replay()).isFalse();
    }

    @Test
    void interveningItemsComeBeforePracticeAndExpiredAttemptsCannotAdvance() {
        cards.createInDeck(user, deck, "Second", "A", Set.of());
        study.open(user, run, 0, 2);
        var original = reviews.submit(user, command(run, Rating.AGAIN)).receipt();
        var next = study.resume(user, run).offer();
        assertThat(next.flashcardId()).isNotEqualTo(original.flashcardId());
        var another = command(run, Rating.GOOD);
        reviews.submit(user, another);
        clock.now = clock.now.plusSeconds(60);
        var practice = command(run, Rating.GOOD);
        assertThat(practice.itemId()).isEqualTo(original.successorId());
        clock.now = clock.now.plusSeconds(86400);
        assertThatThrownBy(() -> reviews.submit(user, practice)).isInstanceOf(DomainException.class);
        assertThat(reviews.submit(user, another).replay()).isTrue();
        assertThat(study.queue(user, deck, 20)).hasSize(2);
    }

    @Test
    void editsAndDeletesInvalidateOfferedContentBeforeSubmission() {
        study.open(user, run, 0, 1);
        var grade = command(run, Rating.GOOD);
        cards.update(user, new FlashcardService.Update(card, "Q2", "A2", Set.of(), 0));
        assertThatThrownBy(() -> reviews.submit(user, grade)).isInstanceOf(DomainException.class);
        Run another = new Run(deck, UUID.randomUUID());
        study.open(user, another, 0, 1);
        var updated = command(another, Rating.EASY);
        cards.delete(card, user);
        assertThatThrownBy(() -> reviews.submit(user, updated)).isInstanceOf(DomainException.class);
        assertThat(attempts()).isZero();
    }

    @Test
    void rejectsMalformedProjectionsAndHistoryRewrites() {
        study.open(user, run, 0, 1);
        var original = command(run, Rating.GOOD);
        var receipt = reviews.submit(user, original).receipt();
        for (String invalid : List.of(
                "UPDATE learning_progress SET sequence=42 WHERE deck_id=?",
                "UPDATE learning_progress SET sm2=jsonb_set(sm2,'{streak}','1.5') WHERE deck_id=?",
                "UPDATE learning_progress SET sm2=jsonb_set(sm2,'{easeHundredths}','0') WHERE deck_id=?",
                "UPDATE learning_progress SET fsrs=jsonb_set(fsrs,'{difficulty}','null') WHERE deck_id=?",
                "UPDATE learning_progress SET fsrs=jsonb_set(fsrs,'{stability}','0') WHERE deck_id=?",
                "UPDATE accepted_reviews SET rating='AGAIN' WHERE deck_id=?",
                "DELETE FROM accepted_reviews WHERE deck_id=?")) {
            assertThatThrownBy(() -> jdbc.update(invalid, deck)).as(invalid)
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
        assertThat(reviews.submit(user, original).receipt()).isEqualTo(receipt);
    }

    @Test
    void cannotAttachAPracticeItemToASuccessfulAttempt() {
        study.open(user, run, 0, 1);
        var receipt = reviews.submit(user, command(run, Rating.GOOD)).receipt();
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO study_items(deck_id,session_id,id,attempt_id,card_id,position,kind,occurrence,
                    eligible_at,card_version,progress_version,predecessor)
                VALUES (?,?,gen_random_uuid(),gen_random_uuid(),?,2,'PRACTICE',2,now(),0,1,?)
                """, deck, run.sessionId(), card, receipt.attemptId()))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(study.resume(user, run).status()).isEqualTo(Status.FINISHED);
    }

    @Test
    void fillsOnlyRemainingQueueSlotsWithUnseenCardsAfterOldestDue() {
        study.open(user, run, 0, 1);
        reviews.submit(user, command(run, Rating.GOOD));
        clock.now = clock.now.plusSeconds(5);
        var second = cards.createInDeck(user, deck, "Second", "A", Set.of());
        var next = new Run(deck, UUID.randomUUID());
        study.open(user, next, 0, 1);
        reviews.submit(user, command(next, Rating.EASY));
        var third = cards.createInDeck(user, deck, "Third", "A", Set.of());
        clock.now = clock.now.plusSeconds(86400);
        cards.createInDeck(user, deck, "Fourth", "A", Set.of());
        assertThat(study.queue(user, deck, 1)).extracting("flashcardId").containsExactly(card);
        assertThat(study.queue(user, deck, 2)).extracting("flashcardId").containsExactly(card, second.id());
        assertThat(study.queue(user, deck, 3)).extracting("flashcardId").containsExactly(card, second.id(), third.id());
    }

    @Autowired private GoalService goals;

    @Test void expiresOnlyOnceAfterDowntimeAndProjectsWithoutWriting() throws Exception {
        var request = new Preferences.Change(Preferences.Action.CREATE, null, LocalDate.parse("2026-03-28"),
                Preferences.After.NEXT_GOAL, LocalDate.parse("2026-03-29"), null, null, null);
        var first = goals.change(user, deck, 0, request);
        assertThatThrownBy(() -> goals.change(user, deck, 0, request)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> goals.get(UUID.randomUUID(), deck)).isInstanceOf(DomainException.class);
        clock.now = first.goal().target().cutoff();
        assertThat(goals.get(user, deck).goal().target()).isEqualTo(first.goal().next());
        clock.now = clock.now.plusSeconds(86401);
        assertThat(goals.get(user, deck).goal()).isNull();
        assertThat(goals.history(user, deck, 100, 10)).containsExactly(first);
        try (var pool = Executors.newFixedThreadPool(2)) {
            Callable<Preferences> settle = () -> goals.settle(user, deck);
            for (var result : pool.invokeAll(List.of(settle, settle))) {
                assertThat(result.get().version()).isEqualTo(3);
            }
        }
        assertThat(goals.history(user, deck, 100, 10)).hasSize(3);
        assertThatThrownBy(() -> jdbc.update("DELETE FROM planning_history WHERE deck_id=?", deck))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }

    @Test void timingIsBoundToOneAttemptAndNeverReplacesServerTime() throws Exception {
        study.open(user, run, 0, 1);
        var c = command(run, Rating.GOOD);
        var started = reviews.start(user, run, c.attemptId());
        clock.now = clock.now.plusSeconds(5);
        assertThat(reviews.start(user, run, c.attemptId())).isEqualTo(started);
        var measured = new Review.Command(run, c.itemId(), c.attemptId(), c.retryKey(), c.rating(), 4000L);
        try (var pool = Executors.newFixedThreadPool(2)) {
            Callable<Review.Result> retry = () -> reviews.submit(user, measured);
            for (var result : pool.invokeAll(List.of(retry, retry))) {
                var receipt = result.get().receipt();
                assertThat(receipt.timing().getActiveMillis()).isEqualTo(4000L);
                assertThat(receipt.timing().elapsedMillis()).isEqualTo(5000L);
                assertThat(receipt.reviewedAt()).isEqualTo(clock.now);
            }
        }
        assertThatThrownBy(() -> reviews.submit(user, c)).isInstanceOf(DomainException.class);
        assertThat(attempts()).isOne();
    }

    @Autowired private PlanService planner;

    @Test void bindsSelectionAndReconstructsAfterRollbackOrPause() {
        var before = planner.get(user, deck);
        assertThat(before).isEqualTo(planner.get(user, deck));
        assertThat(before.recommendations()).hasSize(1);
        assertThat(attempts()).isZero();
        assertThatThrownBy(() -> planner.get(UUID.randomUUID(), deck)).isInstanceOf(DomainException.class);
        var receipt = planner.open(user, deck, run.sessionId(), before.revision());
        assertThatThrownBy(() -> study.open(user, run, 0, 1)).isInstanceOf(DomainException.class);
        var c = command(run, Rating.AGAIN);
        transactions.executeWithoutResult(tx -> {
            reviews.submit(user, c);
            assertThat(planner.get(user, deck).revision()).isNotEqualTo(before.revision());
            tx.setRollbackOnly();
        });
        assertThat(planner.get(user, deck)).isEqualTo(before);
        goals.change(user, deck, 0, new Preferences.Change(Preferences.Action.SETTINGS,
                null, null, null, null, "UTC", 60, true));
        assertThat(planner.get(user, deck).recommendations()).isEmpty();
        assertThat(planner.open(user, deck, run.sessionId(), before.revision())).isEqualTo(receipt);
        assertThatThrownBy(() -> planner.open(user, deck, UUID.randomUUID(), before.revision()))
                .isInstanceOf(DomainException.class);
        reviews.submit(user, c);
        assertThat(planner.get(user, deck).facts().pendingPractice()).isOne();
        goals.change(user, deck, 1, new Preferences.Change(Preferences.Action.SETTINGS,
                null, null, null, null, "UTC", 60, false));
        assertThat(planner.get(user, deck).resume().getFirst().sessionId()).isEqualTo(run.sessionId());
        assertThat(attempts()).isOne();
    }

    @Test void planReactsToNewContentAndRolloverWithoutChangingMemory() {
        var first = planner.get(user, deck);
        cards.createInDeck(user, deck, "Second", "A", Set.of());
        var changed = planner.get(user, deck);
        assertThat(changed.revision()).isNotEqualTo(first.revision());
        assertThat(changed.facts().unseen()).isEqualTo(2);
        clock.now = clock.now.plusSeconds(86400);
        assertThat(planner.get(user, deck).revision()).isNotEqualTo(changed.revision());
        assertThat(attempts()).isZero();
    }

    @Test void deadlineAndActiveSessionHaveIndependentClocks() {
        var request = new Preferences.Change(Preferences.Action.CREATE, null, LocalDate.parse("2026-03-28"),
                Preferences.After.PAUSE, null, null, null, null);
        var state = goals.change(user, deck, 0, request);
        var cutoff = state.goal().target().cutoff();
        cards.createInDeck(user, deck, "Boundary", "Answer", Set.of());
        var first = planner.get(user, deck);
        planner.open(user, deck, run.sessionId(), first.revision());
        clock.now = cutoff.minusNanos(1000);
        var before = reviews.submit(user, command(run, Rating.GOOD)).receipt();
        assertThat(before.reviewedAt()).isBefore(cutoff);
        assertThat(goals.get(user, deck).goal()).isNotNull();
        clock.now = cutoff;
        assertThat(planner.get(user, deck).preferences().paused()).isTrue();
        var after = reviews.submit(user, command(run, Rating.GOOD)).receipt();
        assertThat(after.reviewedAt()).isEqualTo(cutoff);
        assertThat(state.current(after.reviewedAt()).goal()).isNull();
        assertThat(goals.settle(user, deck).version()).isEqualTo(2);
        assertThat(attempts()).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM accepted_reviews WHERE deck_id=? AND preference_version=1",
                Integer.class, deck)).isEqualTo(2);
        cards.createInDeck(user, deck, "Manual", "Answer", Set.of());
        Run manual = new Run(deck, UUID.randomUUID());
        study.open(user, manual, 0, 1);
        assertThat(reviews.submit(user, command(manual, Rating.GOOD)).receipt().sequence()).isOne();
    }

    @Test void earlyReviewChangesMemoryOnlyOnAcceptance() {
        Review last = null;
        for (int i = 0; i < 3; i++) {
            if (last != null) clock.now = last.baselineDueAt();
            Run session = new Run(deck, UUID.randomUUID());
            study.open(user, session, 0, 1);
            last = reviews.submit(user, command(session, Rating.HARD)).receipt();
        }
        clock.now = clock.now.plusSeconds(86400);
        var date = clock.now.atZone(ZoneOffset.UTC).toLocalDate().plusDays(2);
        goals.change(user, deck, 0, new Preferences.Change(Preferences.Action.CREATE,
                null, date, Preferences.After.CONTINUE, null, null, null, null));
        var plan = planner.get(user, deck);
        var task = plan.recommendations().getFirst();
        assertThat(task.reason()).isEqualTo("DEADLINE_PREPARATION");
        assertThat(task.baselineDueAt()).isEqualTo(last.baselineDueAt());
        assertThat(task.effectiveDueAt()).isBefore(last.baselineDueAt());
        assertThat(study.queue(user, deck, 1)).isEmpty();
        planner.open(user, deck, run.sessionId(), plan.revision());
        assertThat(attempts()).isEqualTo(3);
        var accepted = reviews.submit(user, command(run, Rating.GOOD)).receipt();
        assertThat(accepted.reviewedAt()).isEqualTo(clock.now);
        assertThat(accepted.sequence()).isEqualTo(4);
        assertThat(planner.get(user, deck).recommendations()).isEmpty();
        settings.change(user, deck, new Settings("FSRS", "fsrs6-1", Map.of(), 0));
        var switched = planner.get(user, deck);
        assertThat(switched.algorithm()).isEqualTo("FSRS");
        assertThat(switched.recommendations()).isEmpty();
        assertThat(attempts()).isEqualTo(4);
    }

    @Test void concurrentBudgetWritersAndSelectedRetriesAreSerialized() throws Exception {
        try (var pool = Executors.newFixedThreadPool(2)) {
            var revision = planner.get(user, deck).revision();
            Callable<Object> open = () -> planner.open(user, deck, run.sessionId(), revision);
            var results = pool.invokeAll(List.of(open, open));
            assertThat(results.getFirst().get()).isEqualTo(results.getLast().get());
            Callable<Boolean> update = () -> {
                try {
                    goals.change(user, deck, 0, new Preferences.Change(Preferences.Action.SETTINGS,
                            null, null, null, null, "UTC", 120, false));
                    return true;
                } catch (DomainException e) {
                    assertThat(e.kind()).isEqualTo(DomainException.Kind.CONFLICT);
                    return false;
                }
            };
            var updates = pool.invokeAll(List.of(update, update));
            assertThat(updates.getFirst().get()).isNotEqualTo(updates.getLast().get());
            assertThat(goals.history(user, deck, 100, 10)).hasSize(1);
            assertThatThrownBy(() -> planner.open(user, deck, UUID.randomUUID(), revision))
                    .isInstanceOf(DomainException.class);
            assertThat(study.resume(user, run).status()).isEqualTo(Status.ACTIVE);
        }
    }

    @Test void selectedOpeningRejectsMixedStaleAndDuplicateSlotsAtomically() {
        var other = decks.create(subject, user, "Other").id();
        var foreign = cards.createInDeck(user, other, "Other", "A", Set.of()).id();
        var valid = new SelectedStudy.Slot(card, 0, 0, null, null, "NEW_MATERIAL_COVERAGE");
        var mixed = new SelectedStudy.Slot(foreign, 0, 0, null, null, "NEW_MATERIAL_COVERAGE");
        var fake = new SelectedStudy.Slot(card, 0, 1, clock.now, clock.now, "DUE_REVIEW");
        String revision = "a".repeat(64);
        for (var slots : List.of(List.of(valid, mixed), List.of(valid, valid), List.of(fake))) {
            assertThatThrownBy(() -> study.openSelected(user, deck, run.sessionId(), revision,
                    at -> new SelectedStudy.Selection(revision, "test", 0, 0, slots)))
                    .isInstanceOf(DomainException.class);
        }
        cards.update(user, new FlashcardService.Update(card, "Edited", "A", Set.of(), 0));
        assertThatThrownBy(() -> study.openSelected(user, deck, run.sessionId(), revision,
                at -> new SelectedStudy.Selection(revision, "test", 0, 0, List.of(valid))))
                .isInstanceOf(DomainException.class);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM study_sessions WHERE deck_id=?", Integer.class, deck))
                .isZero();
    }

    @Test void databaseProtectsOriginalTimingAndSelectionWithoutBlockingCompletion() {
        var revision = planner.get(user, deck).revision();
        var opened = planner.open(user, deck, run.sessionId(), revision);
        var c = command(run, Rating.GOOD);
        var start = reviews.start(user, run, c.attemptId());
        for (String sql : List.of(
                "UPDATE study_sessions SET plan_revision=NULL, selection=NULL WHERE deck_id=?",
                "UPDATE study_sessions SET selection=selection - 'policy' WHERE deck_id=?",
                "UPDATE study_items SET started_at=NULL WHERE deck_id=?",
                "UPDATE study_items SET started_at=started_at + interval '1 second' WHERE deck_id=?")) {
            assertThatThrownBy(() -> jdbc.update(sql, deck))
                    .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        }
        clock.now = clock.now.plusSeconds(5);
        assertThat(reviews.start(user, run, c.attemptId())).isEqualTo(start);
        assertThat(reviews.submit(user, c).receipt().timing().elapsedMillis()).isEqualTo(5000);
        study.complete(user, run);
        assertThat(planner.open(user, deck, run.sessionId(), revision)).isEqualTo(opened);
    }
}

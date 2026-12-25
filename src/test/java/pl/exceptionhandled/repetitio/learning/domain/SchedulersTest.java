package pl.exceptionhandled.repetitio.learning.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import pl.exceptionhandled.repetitio.learning.domain.Schedulers.Settings;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SchedulersTest {
    private static final Instant START = Instant.parse("2026-03-28T23:59:30Z");
    private static final Settings FSRS = new Settings("FSRS", "fsrs6-1", Map.of(), 1);

    @ParameterizedTest
    @CsvSource({"AGAIN,2,1,1", "HARD,3,2,1", "GOOD,4,3,2", "EASY,5,4,8"})
    void mapsRatingsAndUsesSelectedBaseline(Rating rating, int quality, int grade, int days) {
        var result = Schedulers.advance(FSRS, null, rating, START, false);
        assertEquals(Sm2.initial().review(quality, 36500), result.sm2());
        assertEquals(Fsrs6.initial(grade), result.fsrs());
        assertEquals(START.plusSeconds(days * 86400L), result.dueAt());
    }

    @Test
    void replaysAcrossMidnightAndSwitchWithoutAdvancingDailyPractice() {
        var first = Schedulers.advance(Settings.defaults(), null, Rating.AGAIN, START, false);
        var second = Schedulers.advance(Settings.defaults(), first, Rating.GOOD, START.plusSeconds(60), true);
        assertEquals(first.dueAt(), second.dueAt());
        assertEquals(first.sm2(), second.sm2());
        assertEquals(first.fsrs().review(3, 0), second.fsrs());
        assertEquals(second, Schedulers.advance(Settings.defaults(), first, Rating.GOOD, START.plusSeconds(60), true));
        var third = Schedulers.advance(FSRS, second, Rating.GOOD, START.plusSeconds(86460), false);
        assertEquals(second.fsrs().review(3, 1), third.fsrs());
        assertEquals(3, third.sequence());
        assertEquals(1, third.sm2().streak());
        assertThrows(DomainException.class, () -> Schedulers.advance(FSRS, second, Rating.HARD, START, false));
    }

    @Test
    void rejectsUnknownProfilesAndRoundsTiesToEven() {
        assertThrows(DomainException.class, () -> new Settings("FSRS", "future", Map.of(), 1));
        assertThrows(DomainException.class, () -> new Settings("SM2", "sm2-1", Map.of("x", BigDecimal.ONE), 1));
        assertEquals(2, Schedulers.days(2.5));
        assertEquals(4, Schedulers.days(3.5));
        assertEquals(1, Schedulers.days(0.1));
        assertEquals(36500, Schedulers.days(40000));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.79", "0.98", "0.901"})
    void rejectsInvalidRetention(String target) {
        assertThrows(DomainException.class, () -> new Settings("FSRS", "fsrs6-1",
                Map.of("desiredRetention", new BigDecimal(target)), 1));
    }
}

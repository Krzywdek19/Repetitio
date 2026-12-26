package pl.exceptionhandled.repetitio.planning.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import pl.exceptionhandled.repetitio.planning.domain.Pace.Sample;
import pl.exceptionhandled.repetitio.planning.domain.Pace.Type;

import static org.assertj.core.api.Assertions.*;

class PaceTest {
    private final Instant now = Instant.parse("2026-03-29T00:00:00Z");

    @Test void medianGuardAndColdStart() {
        assertThat(Pace.median(new double[]{9, 1, 2, 4})).isEqualTo(3);
        assertThat(Pace.estimate(Type.NEW, List.of(), now).millis()).isEqualTo(40000);
        assertThat(Pace.estimate(Type.DUE, List.of(new Sample(now, 5000)), now).millis()).isEqualTo(12000);
        assertThat(Pace.estimate(Type.DUE, List.of(new Sample(now, Long.MAX_VALUE),
                new Sample(now.minusSeconds(31 * 86400), 500)), now).fallback()).isTrue();
        for (double alpha : new double[]{Double.NaN, Double.POSITIVE_INFINITY, 0, -0.5}) {
            assertThatThrownBy(() -> Pace.estimate(Type.NEW, List.of(), now, alpha, 9))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test void boundedInfluenceWithZeroMadButAdaptsToPersistentShifts() {
        var samples = new ArrayList<Sample>();
        for (int i = 0; i < 80; i++) samples.add(new Sample(now, 10000));
        samples.add(new Sample(now, 300000));
        var result = Pace.estimate(Type.PRACTICE, samples, now);
        assertThat(result.observations()).isEqualTo(64);
        assertThat(result.millis()).isEqualTo(10750);
        for (int i = 0; i < 20; i++) samples.add(new Sample(now, 30000));
        assertThat(Pace.estimate(Type.PRACTICE, samples, now).millis()).isBetween(29800L, 30000L);
    }
}

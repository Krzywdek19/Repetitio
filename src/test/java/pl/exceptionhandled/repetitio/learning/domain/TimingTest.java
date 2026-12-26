package pl.exceptionhandled.repetitio.learning.domain;

import java.time.Instant;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TimingTest {
    @Test void neverTrustMissingStartsOrOutOfRangeSamples() {
        var t = Instant.EPOCH;
        assertThat(Timing.assess(null, null, t).quality()).isEqualTo(Timing.Quality.MISSING);
        assertThat(Timing.assess(500L, null, t).quality()).isEqualTo(Timing.Quality.UNVERIFIED);
        for (long value : new long[]{Long.MIN_VALUE, -1, 0, 249, 1001, Long.MAX_VALUE}) {
            assertThat(Timing.assess(value, t, t.plusSeconds(1)).getActiveMillis()).isNull();
        }
        assertThat(Timing.assess(250L, t, t.plusMillis(250)).getActiveMillis()).isEqualTo(250L);
        assertThat(Timing.assess(300001L, t, t.plusSeconds(500)).getActiveMillis()).isNull();
    }
}

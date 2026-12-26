package pl.exceptionhandled.repetitio.learning.domain;

import java.time.Duration;
import java.time.Instant;

public record Timing(Long clientMillis, Long elapsedMillis, Quality quality, String revision) {
    public enum Quality { MISSING, UNVERIFIED, IMPLAUSIBLE, PLAUSIBLE }

    public static Timing assess(Long value, Instant started, Instant accepted) {
        Long elapsed = started == null || started.isAfter(accepted) ? null
                : Duration.between(started, accepted).toMillis();
        Quality quality;
        if (value == null) quality = Quality.MISSING;
        else if (value < 250 || value > 300_000) quality = Quality.IMPLAUSIBLE;
        else if (elapsed == null) quality = Quality.UNVERIFIED;
        else quality = value <= elapsed ? Quality.PLAUSIBLE : Quality.IMPLAUSIBLE;
        return new Timing(value, elapsed, quality, "hybrid-1");
    }

    public Long getActiveMillis() {
        return quality == Quality.PLAUSIBLE ? clientMillis : null;
    }
}

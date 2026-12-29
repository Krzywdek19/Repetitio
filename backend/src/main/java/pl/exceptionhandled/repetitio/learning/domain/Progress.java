package pl.exceptionhandled.repetitio.learning.domain;

import java.time.Instant;
import java.util.Objects;

public record Progress(long sequence, Instant reviewedAt, Instant dueAt, Sm2 sm2, Instant sm2Anchor, Fsrs6 fsrs) {
    public Progress {
        Objects.requireNonNull(sm2);
        Objects.requireNonNull(fsrs);
        Objects.requireNonNull(dueAt);
        if (sequence < 1 || sm2Anchor.isAfter(reviewedAt)) {
            throw new IllegalArgumentException("Invalid projection checkpoint");
        }
    }
}

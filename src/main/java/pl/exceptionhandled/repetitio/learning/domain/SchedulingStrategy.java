package pl.exceptionhandled.repetitio.learning.domain;

import java.time.Instant;

interface SchedulingStrategy<S> {
    S advance(S state, Rating rating, long elapsedDays, boolean practice);
    Instant due(S state, Instant anchor, double retention);
}

package pl.exceptionhandled.repetitio.learning.domain;

import java.time.Instant;

public record LearningStatistics(Instant asOf, String window, String zone, long unseen, long introduced,
        long due, long scheduled, long uniqueCardsReviewed, long activeDays, Long activeSeconds,
        Outcomes all, Outcomes firstAttempts, Outcomes practice) {

    public record Outcomes(long again, long hard, long good, long easy) {
        public long getAttempts() {
            return again + hard + good + easy;
        }

        public Double getRecallFraction() {
            return getAttempts() == 0 ? null : (double) (hard + good + easy) / getAttempts();
        }

        public Outcomes plus(Outcomes other) {
            return new Outcomes(again + other.again, hard + other.hard, good + other.good, easy + other.easy);
        }
    }
}

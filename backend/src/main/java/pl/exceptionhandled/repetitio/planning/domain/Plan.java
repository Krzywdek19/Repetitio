package pl.exceptionhandled.repetitio.planning.domain;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import pl.exceptionhandled.repetitio.planning.domain.Pace.Type;

public record Plan(Instant asOf, Instant horizon, Preferences preferences, String revision, String policy,
                   String algorithm, long settingsVersion, Facts facts, Map<Type, Pace> estimates,
                   Forecast forecast, List<Task> recommendations, List<Practice> resume, List<String> reasons) {
    public record Practice(UUID sessionId, UUID cardId, Instant eligibleAt) { }
    public record Card(UUID id, long version, long sequence, Instant reviewed, Instant due,
                       double weakness) { }
    public record Input(Instant now, Preferences preferences, String revision, String algorithm, long settingsVersion,
                        List<Card> cards, Map<Type, Pace> estimates, long spentMillis, long missingToday,
                        Type last, Instant lastReview, List<Practice> practice, int limit) { }
    public record Task(UUID cardId, long version, long sequence, Type kind, Instant baselineDueAt,
                       Instant effectiveDueAt, String reason, long millis) { }
    public record Facts(int unseen, int due, int overdue, int futureDue, int pendingPractice,
                        long measuredMillisToday, long missingToday) { }
    public enum Status { INSUFFICIENT_DATA, INFEASIBLE_UNDER_ASSUMPTIONS, AT_RISK, FEASIBLE_UNDER_ASSUMPTIONS }
    public record Forecast(Status status, int days, Long capacityMillis, long workloadMillis,
                           Map<Type, Long> millisByKind, Long shortfallMillis, int unmetToday,
                           int accelerated, long selectedMillis, List<String> assumptions) { }
}

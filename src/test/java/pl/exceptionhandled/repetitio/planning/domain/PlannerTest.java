package pl.exceptionhandled.repetitio.planning.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import pl.exceptionhandled.repetitio.planning.domain.Pace.Type;
import pl.exceptionhandled.repetitio.planning.domain.Plan.Card;
import pl.exceptionhandled.repetitio.planning.domain.Plan.Input;

import static org.assertj.core.api.Assertions.assertThat;

class PlannerTest {
    private final Instant now = Instant.parse("2026-03-29T10:00:00Z");
    private final Card fresh = new Card(new UUID(0, 1), 0, 0, null, null, 0);
    private final Card due = new Card(new UUID(0, 2), 0, 1, now.minusSeconds(90000), now.minusSeconds(1), 0.3);
    private final Map<Type, Pace> estimates = Map.of(Type.NEW, Pace.estimate(Type.NEW, List.of(), now),
            Type.DUE, Pace.estimate(Type.DUE, List.of(), now), Type.PRACTICE, Pace.estimate(Type.PRACTICE, List.of(), now));

    private Plan plan(Preferences state, Type last, Card... cards) {
        return Planner.plan(new Input(now, state, "r", "SM2", 0, List.of(cards), estimates,
                0, 0, last, null, List.of(), 50));
    }

    @Test void overdueAndNewSurviveTinyBudgets() {
        var state = new Preferences(1, now, Preferences.Action.SETTINGS, "UTC", 1, false, null);
        var plan = plan(state, null, due, fresh);
        assertThat(plan.forecast().workloadMillis()).isEqualTo(55000);
        assertThat(plan.forecast().shortfallMillis()).isEqualTo(54000);
        assertThat(plan.forecast().status()).isEqualTo(Plan.Status.INSUFFICIENT_DATA);
        assertThat(plan.recommendations().getFirst().cardId()).isEqualTo(due.id());
        assertThat(plan.forecast().unmetToday()).isOne();
        assertThat(plan(state, Type.DUE, due, fresh).recommendations().getFirst().kind()).isEqualTo(Type.NEW);
        assertThat(plan.facts().overdue()).isOne();
    }

    @Test void deterministicOrderingAndNoAccelerationWithoutGoal() {
        var copy = new Card(new UUID(0, 3), 0, 1, due.reviewed(), due.due(), 0.3);
        var state = Preferences.initial();
        assertThat(plan(state, null, due, copy, fresh)).isEqualTo(plan(state, null, copy, fresh, due));
        var later = new Card(copy.id(), 0, 1, due.reviewed(), now.plusSeconds(864000), 0.6);
        assertThat(plan(state, null, later).recommendations()).isEmpty();
        var goal = state.change(new Preferences.Change(Preferences.Action.CREATE, null, LocalDate.parse("2026-03-31"),
                Preferences.After.CONTINUE, null, null, null, null), now, UUID.randomUUID(), UUID.randomUUID());
        var early = plan(goal, null, later).recommendations().getFirst();
        assertThat(early.baselineDueAt()).isEqualTo(later.due());
        assertThat(early.effectiveDueAt()).isBefore(now);
        assertThat(early.reason()).isEqualTo("DEADLINE_PREPARATION");
        assertThat(plan(state, null).forecast().workloadMillis()).isZero();
    }

    @Test void capacityRequiresEvidenceAndReservesPendingPractice() {
        var recent = new java.util.EnumMap<Type, Pace>(Type.class);
        estimates.forEach((type, pace) -> recent.put(type,
                new Pace(type, pace.millis(), 8, Pace.Source.RECENT, false, "pace-1")));
        for (int seconds : new int[]{20, 50, 100}) {
            var state = new Preferences(1, now, Preferences.Action.SETTINGS, "UTC", seconds, false, null);
            var result = Planner.plan(new Input(now, state, "r", "SM2", 0, List.of(fresh), recent,
                    0, 0, null, null, List.of(new Plan.Practice(UUID.randomUUID(), due.id(), now)), 50));
            assertThat(result.forecast().workloadMillis()).isEqualTo(50000);
            assertThat(result.forecast().status()).isEqualTo(switch (seconds) {
                case 20 -> Plan.Status.INFEASIBLE_UNDER_ASSUMPTIONS;
                case 50 -> Plan.Status.AT_RISK;
                default -> Plan.Status.FEASIBLE_UNDER_ASSUMPTIONS;
            });
        }
    }

    @Test void cannotBankEarlierCapacityForLateReleases() {
        var date = LocalDate.parse("2026-03-30");
        var state = Preferences.initial().change(new Preferences.Change(Preferences.Action.SETTINGS,
                null, null, null, null, "UTC", 20, false), now, null, null)
                .change(new Preferences.Change(Preferences.Action.CREATE, null, date, Preferences.After.CONTINUE,
                        null, null, null, null), now, UUID.randomUUID(), null);
        var end = state.goal().target().cutoff();
        var later = new Card(fresh.id(), 0, 1, now, end.minusSeconds(60), 0);
        var latest = new Card(due.id(), 0, 1, now, end.minusSeconds(5), 0);
        var forecast = plan(state, null, later, latest).forecast();
        assertThat(forecast.capacityMillis()).isEqualTo(40000);
        assertThat(forecast.workloadMillis()).isEqualTo(30000);
        assertThat(forecast.shortfallMillis()).isEqualTo(10000);
        assertThat(plan(state, null, latest).forecast().shortfallMillis()).isEqualTo(10000);
        assertThat(plan(state, null, later).forecast().shortfallMillis()).isZero();
    }

    @Test void preserveInclusiveRecallThresholdAndSeparateEaseHeuristic() {
        assertThat(Planner.fsrsWeakness(0.9, 1)).isEqualTo(0.5);
        assertThat(Planner.fsrsWeakness(Math.nextUp(0.9), 1)).isLessThan(0.5);
        assertThat(Planner.fsrsWeakness(Math.nextDown(0.9), 1)).isGreaterThan(0.5);
        assertThat(Planner.fsrsWeakness(1, 5.5)).isEqualTo(0.5);
        assertThat(Planner.fsrsWeakness(1, 1)).isZero();
        assertThat(Planner.fsrsWeakness(0, 1)).isOne();
        assertThat(Planner.sm2Weakness(220)).isEqualTo(0.5);
        assertThat(Planner.sm2Weakness(Integer.MAX_VALUE)).isZero();
        org.assertj.core.api.Assertions.assertThatIllegalArgumentException()
                .isThrownBy(() -> Planner.fsrsWeakness(Double.NaN, 1));
    }
}

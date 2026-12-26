package pl.exceptionhandled.repetitio.planning.domain;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import pl.exceptionhandled.repetitio.planning.domain.Pace.Sample;
import pl.exceptionhandled.repetitio.planning.domain.Pace.Type;
import pl.exceptionhandled.repetitio.planning.domain.Plan.Card;
import pl.exceptionhandled.repetitio.planning.domain.Plan.Input;

import static org.assertj.core.api.Assertions.assertThat;

class SimulationTest {
    private static final Instant START = Instant.parse("2026-01-01T10:00:00Z");
    private enum Strategy { DUE_FIRST, FIXED, HYBRID }
    private record Metrics(int introduced, int reviewed, int debt, int maxAge, int unmet, long used,
                           long budget, long over, long absoluteError, int changes, int retained, long scanned) { }

    @Test void heldOutScenarios() {
        for (String scenario : List.of("regular", "faster", "slower", "missed", "debt", "new", "short",
                "longTerm", "edit", "budget", "added", "tiny", "missing", "invalid", "outlier", "shift",
                "failures", "pause", "large", "early")) {
            for (Strategy strategy : Strategy.values()) {
                Metrics result = run(scenario, strategy, 8723);
                if (scenario.equals("regular") && strategy == Strategy.HYBRID) {
                    assertThat(result.introduced()).isPositive();
                    assertThat(result.reviewed()).isPositive();
                }
                if (scenario.equals("early")) {
                    if (strategy == Strategy.HYBRID) assertThat(result.reviewed()).isEqualTo(10);
                    else assertThat(result.reviewed()).isZero();
                }
                assertThat(run(scenario, strategy, 8723)).isEqualTo(result);
                System.out.println("simulation: " + scenario + " " + strategy + " " + result);
            }
        }
    }

    private static Metrics run(String scenario, Strategy policy, long seed) {
        Random random = new Random(seed);
        Map<UUID, Card> cards = new LinkedHashMap<>();
        int count = switch (scenario) {
            case "early" -> 10;
            case "large" -> 10000;
            case "debt", "new" -> 1000;
            default -> 100;
        };
        for (int i = 0; i < count; i++) {
            if (scenario.equals("early")) {
                var id = new UUID(0, i);
                cards.put(id, new Card(id, 0, 1, START.minusSeconds(864000), START.plusSeconds(20 * 86400L), 0.8));
                continue;
            }
            boolean known = i < (scenario.equals("new") ? 10 : count / 2);
            UUID id = new UUID(0, i);
            cards.put(id, new Card(id, 0, known ? 1 : 0, known ? START.minusSeconds(864000) : null,
                    known ? START.minusSeconds(random.nextInt(8) * 86400L) : null, random.nextDouble()));
        }
        int introduced = 0, reviewed = 0, changes = 0, retained = 0, maxAge = 0;
        long used = 0, budget = 0, over = 0, error = 0, scanned = 0;
        Type last = null;
        List<UUID> previous = List.of();
        var samples = new EnumMap<Type, List<Sample>>(Type.class);
        for (Type type : Type.values()) samples.put(type, new ArrayList<>());
        int length = scenario.equals("short") ? 3 : 14;
        for (int day = 0; day < length; day++) {
            var now = START.plusSeconds(day * 86400L);
            boolean paused = scenario.equals("pause") && day >= 4 && day <= 7;
            int seconds = scenario.equals("tiny") ? 5 : scenario.equals("budget") && day >= 5 ? 600 : 240;
            int end = scenario.equals("edit") && day < 5 ? 8 : length;
            var target = new Preferences.Target(new UUID(1, 1), LocalDate.of(2026, 1, end),
                    Instant.parse("2026-01-01T00:00:00Z").plusSeconds(end * 86400L));
            var state = new Preferences(day, now, Preferences.Action.SETTINGS, "UTC", seconds, paused,
                    scenario.equals("longTerm") ? null : new Preferences.Goal(target, Preferences.After.CONTINUE, null));
            if (scenario.equals("added") && day == 5) {
                for (int i = 0; i < 80; i++) {
                    var id = new UUID(1, i);
                    cards.put(id, new Card(id, 0, 0, null, null, 0));
                }
            }
            var pace = new EnumMap<Type, Pace>(Type.class);
            samples.forEach((type, list) -> pace.put(type, Pace.estimate(type, list, now)));
            var input = new Input(now, state, "simulation", "SM2", 0, List.copyOf(cards.values()), pace,
                    0, 0, last, null, List.of(), 50);
            scanned += cards.size();
            var selected = select(policy, input);
            if (!previous.equals(selected)) changes++;
            retained += (int) selected.stream().filter(previous::contains).count();
            previous = selected;
            budget += seconds;
            long actual = 0;
            for (Card card : cards.values()) {
                if (card.due() != null) maxAge = Math.max(maxAge, (int) Duration.between(card.due(), now).toDays());
            }
            if (scenario.equals("missed") && day % 3 == 0) continue;
            for (UUID id : selected) {
                Card c = cards.get(id);
                last = c.sequence() == 0 ? Type.NEW : Type.DUE;
                if (last == Type.NEW) introduced++;
                else reviewed++;
                int base = last == Type.NEW ? 40 : 15;
                int shift = switch (scenario) {
                    case "faster" -> -day;
                    case "slower" -> day;
                    case "shift" -> day < 5 ? 0 : 20;
                    default -> 0;
                };
                // Pair outcomes by day and card across policies regardless of consumption order.
                var draw = new java.util.SplittableRandom(seed + day * 100000L
                        + id.getMostSignificantBits() * 50000L + id.getLeastSignificantBits());
                int time = Math.max(1, base + shift + draw.nextInt(7) - 3);
                if (scenario.equals("outlier") && day == 3 && actual == 0) time = 270;
                actual += time;
                error += Math.abs(time - Math.round(pace.get(last).millis() / 1000.0));
                if (!scenario.equals("missing")) {
                    samples.get(last).add(new Sample(now, scenario.equals("invalid") ? -1 : time * 1000L));
                }
                boolean failed = scenario.equals("failures") && draw.nextBoolean();
                cards.put(id, new Card(id, 0, c.sequence() + 1, now,
                        now.plusSeconds((failed ? 1 : 6) * 86400L), failed ? 1 : 0.2));
            }
            used += actual;
            over += Math.max(0, actual - seconds);
        }
        var cutoff = START.truncatedTo(java.time.temporal.ChronoUnit.DAYS).plusSeconds(length * 86400L);
        int debt = (int) cards.values().stream().filter(c -> c.due() != null
                && c.due().isBefore(cutoff)).count();
        return new Metrics(introduced, reviewed, debt, maxAge, debt + countUnseen(cards), used, budget, over,
                error, changes, retained, scanned);
    }

    private static int countUnseen(Map<UUID, Card> cards) {
        return (int) cards.values().stream().filter(c -> c.sequence() == 0).count();
    }

    private static List<UUID> select(Strategy policy, Input input) {
        if (policy == Strategy.HYBRID) {
            return Planner.plan(input).recommendations().stream().map(Plan.Task::cardId).toList();
        }
        if (input.preferences().paused()) return List.of();
        List<UUID> result = new ArrayList<>();
        long remaining = 1000L * input.preferences().dailySeconds();
        var ordered = input.cards().stream().filter(c -> c.due() == null || !c.due().isAfter(input.now()))
                .sorted(Comparator.comparing(Card::due, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Card::id)).toList();
        long reviewQuota = policy == Strategy.FIXED ? remaining * 6 / 10 : remaining;
        for (Card card : ordered) {
            boolean due = card.due() != null;
            long cost = input.estimates().get(due ? Type.DUE : Type.NEW).millis();
            if (policy == Strategy.FIXED && due && cost > reviewQuota && !result.isEmpty()) continue;
            if (cost > remaining && !result.isEmpty()) break;
            result.add(card.id());
            if (due) reviewQuota -= cost;
            remaining -= cost;
            if (result.size() == 50) break;
        }
        return result;
    }

    @Test void estimateSensitivity() {
        for (int seed : new int[]{103, 3187}) {
            for (int window : new int[]{5, 9, 15}) {
                for (double alpha : new double[]{0.15, 0.30, 0.50}) {
                    var samples = new ArrayList<Sample>();
                    var random = new Random(seed);
                    double simple = 15000;
                    double[] errors = new double[120];
                    double meanError = 0, simpleError = 0;
                    for (int i = 0; i < errors.length; i++) {
                        long target = i < 60 ? 15000 : seed == 103 ? 30000 : 8000;
                        long observed = i % 23 == 9 ? 220000 : target + random.nextInt(6001) - 3000;
                        long prediction = Pace.estimate(Type.DUE, samples, START, alpha, window).millis();
                        errors[i] = Math.abs(prediction - target);
                        // The comparison mean sees the same bounded history as the production estimator.
                        meanError += Math.abs(samples.stream().skip(Math.max(0, i - Pace.LIMIT)).mapToLong(Sample::millis).average().orElse(15000) - target);
                        simpleError += Math.abs(simple - target);
                        simple += alpha * (observed - simple);
                        samples.add(new Sample(START, observed));
                    }
                    double mae = Arrays.stream(errors).average().orElseThrow();
                    double rmse = Math.sqrt(Arrays.stream(errors).map(x -> x * x).average().orElseThrow());
                    System.out.printf(Locale.ROOT, "simulation: %d %d %.2f mean %.0f ewma %.0f robust %.0f median %.0f rmse %.0f%n",
                            seed, window, alpha, meanError / 120, simpleError / 120, mae, Pace.median(errors), rmse);
                    if (window == 5 && alpha == 0.30) {
                        assertThat(Math.round(mae)).isEqualTo(seed == 103 ? 1099 : 907);
                    }
                    assertThat(mae).isBetween(0.0, 300000.0);
                }
            }
        }
    }

    @Test void boundedScale() {
        for (int size : new int[]{100, 1000, 10000, 50000}) {
            var cards = new ArrayList<Card>();
            var random = new Random(2718);
            for (int i = 0; i < size; i++) {
                cards.add(new Card(new UUID(0, random.nextLong()), 0, 1, START.minusSeconds(86400),
                        START.minusSeconds(random.nextInt(80000)), random.nextDouble()));
            }
            var pace = new EnumMap<Type, Pace>(Type.class);
            for (Type type : Type.values()) pace.put(type, Pace.estimate(type, List.of(), START));
            var input = new Input(START, Preferences.initial(), "benchmark", "SM2", 0, cards, pace,
                    0, 0, null, null, List.of(), 50);
            long start = System.nanoTime();
            var plan = Planner.plan(input);
            long duration = System.nanoTime() - start;
            assertThat(plan.facts().due()).isEqualTo(size);
            assertThat(plan.recommendations()).hasSize(50);
            System.out.println("bench: " + size + " " + duration);
        }
    }
}

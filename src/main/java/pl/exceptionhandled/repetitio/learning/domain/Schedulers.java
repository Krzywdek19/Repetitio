package pl.exceptionhandled.repetitio.learning.domain;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

public final class Schedulers {
    public static final String POLICY = "daily-1";
    public static final int MAX_DAYS = 36500;
    private static final Parameter RETENTION = new Parameter("desiredRetention", "decimal", "fraction",
            new BigDecimal("0.80"), new BigDecimal("0.97"), 2, new BigDecimal("0.90"));
    public static final Descriptor SM2 = new Descriptor("SM2", "sm2-1", "SuperMemo 2",
            "Daily streak and ease", "Explainable progression", "No target recall probability",
            "Simple daily practice", List.of());
    public static final Descriptor FSRS = new Descriptor("FSRS", "fsrs6-1", "FSRS-6",
            "Difficulty and stability with fixed weights", "Adjustable target retention",
            "Population coefficients, no personal fitting", "Retention-oriented study", List.of(RETENTION));
    public static final List<Button> BUTTONS = Arrays.stream(Rating.values())
            .map(r -> new Button(r, r.meaning(), r.quality(), r.grade(), r != Rating.AGAIN)).toList();

    private Schedulers() { }

    public record Button(Rating rating, String meaning, int sm2Quality, int fsrsGrade, boolean recalled) { }
    public record Parameter(String name, String type, String unit, BigDecimal minimum, BigDecimal maximum,
            int precision, BigDecimal defaultValue) { }
    public record Descriptor(String algorithm, String implementationVersion, String name, String summary,
            String advantage, String limitation, String recommendedUse, List<Parameter> parameters) { }

    public record Settings(String algorithm, String implementationVersion, Map<String, BigDecimal> parameters,
            long version) {
        public Settings {
            var descriptor = resolve(algorithm, implementationVersion).descriptor();
            if (version < 0 || parameters == null || !descriptor.parameters().stream().map(Parameter::name)
                    .toList().containsAll(parameters.keySet())) {
                throw invalid();
            }
            var normalized = new java.util.HashMap<String, BigDecimal>();
            for (Parameter parameter : descriptor.parameters()) {
                BigDecimal value = parameters.getOrDefault(parameter.name(), parameter.defaultValue());
                if (value == null || value.compareTo(parameter.minimum()) < 0
                        || value.compareTo(parameter.maximum()) > 0
                        || value.stripTrailingZeros().scale() > parameter.precision()) {
                    throw invalid();
                }
                normalized.put(parameter.name(), value.setScale(parameter.precision()));
            }
            parameters = Map.copyOf(normalized);
        }

        public static Settings defaults() {
            return new Settings(SM2.algorithm(), SM2.implementationVersion(), Map.of(), 0);
        }

        public double retention() {
            return parameters.getOrDefault(RETENTION.name(), RETENTION.defaultValue()).doubleValue();
        }
    }

    private static DomainException invalid() {
        return new DomainException(DomainException.Kind.INVALID, "Unsupported scheduler revision or parameters.");
    }

    private static final SchedulingStrategy<Sm2> DAILY = new SchedulingStrategy<>() {
        @Override public Sm2 advance(Sm2 state, Rating rating, long elapsedDays, boolean practice) {
            return practice ? state : state.review(rating.quality(), MAX_DAYS);
        }

        @Override public Instant due(Sm2 state, Instant anchor, double retention) {
            return anchor.plus(state.intervalDays(), ChronoUnit.DAYS);
        }
    };

    private static final SchedulingStrategy<Fsrs6> MEMORY = new SchedulingStrategy<>() {
        @Override public Fsrs6 advance(Fsrs6 state, Rating rating, long elapsedDays, boolean practice) {
            return state == null ? Fsrs6.initial(rating.grade()) : state.review(rating.grade(), elapsedDays);
        }

        @Override public Instant due(Fsrs6 state, Instant anchor, double retention) {
            return anchor.plus(days(state.interval(retention)), ChronoUnit.DAYS);
        }
    };

    static long days(double interval) {
        if (!Double.isFinite(interval) || interval <= 0) {
            throw new IllegalArgumentException("Invalid interval");
        }
        return Math.clamp((long) Math.rint(interval), 1, MAX_DAYS);
    }

    private interface Baseline {
        Instant due(Sm2 sm2, Instant anchor, Fsrs6 fsrs, Instant now, double retention);
    }

    private record Registration(Descriptor descriptor, Baseline baseline) { }

    private static final List<Registration> REGISTRY = List.of(
            new Registration(SM2, (sm2, anchor, fsrs, now, retention) -> DAILY.due(sm2, anchor, retention)),
            new Registration(FSRS, (sm2, anchor, fsrs, now, retention) -> MEMORY.due(fsrs, now, retention)));
    public static final List<Descriptor> CATALOGUE = REGISTRY.stream().map(Registration::descriptor).toList();

    private static Registration resolve(String algorithm, String revision) {
        return REGISTRY.stream().filter(entry -> entry.descriptor().algorithm().equals(algorithm)
                && entry.descriptor().implementationVersion().equals(revision))
                .findFirst().orElseThrow(Schedulers::invalid);
    }

    public static Progress advance(Settings settings, Progress previous, Rating rating, Instant now, boolean practice) {
        if ((previous == null && practice) || (previous != null && now.isBefore(previous.reviewedAt()))) {
            throw DomainException.conflict();
        }
        long elapsed = previous == null ? 0 : Duration.between(previous.reviewedAt(), now).toDays();
        Sm2 sm2 = DAILY.advance(previous == null ? Sm2.initial() : previous.sm2(), rating, elapsed, practice);
        Fsrs6 fsrs = MEMORY.advance(previous == null ? null : previous.fsrs(), rating, elapsed, practice);
        Instant anchor = practice ? previous.sm2Anchor() : now;
        Instant due = resolve(settings.algorithm(), settings.implementationVersion()).baseline()
                .due(sm2, anchor, fsrs, now, settings.retention());
        return new Progress(previous == null ? 1 : Math.incrementExact(previous.sequence()), now, due, sm2, anchor, fsrs);
    }
}

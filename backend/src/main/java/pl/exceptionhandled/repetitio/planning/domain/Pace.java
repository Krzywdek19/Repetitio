package pl.exceptionhandled.repetitio.planning.domain;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;

public record Pace(Type type, long millis, int observations, Source source, boolean fallback, String revision) {
    public enum Type { NEW, DUE, PRACTICE }
    public enum Source { DEFAULT, SPARSE, RECENT }
    public record Sample(Instant at, long millis) { }
    public static final int LIMIT = 64;
    static final int WINDOW = 5;
    static final double ALPHA = 0.30;

    public static Pace estimate(Type type, List<Sample> samples, Instant now) {
        return estimate(type, samples, now, ALPHA, WINDOW);
    }

    static Pace estimate(Type type, List<Sample> samples, Instant now, double alpha, int window) {
        if (!(alpha > 0 && alpha <= 1) || window < 3 || window > LIMIT) throw new IllegalArgumentException();
        long prior = switch (type) {
            case NEW -> 40000;
            case DUE -> 15000;
            case PRACTICE -> 10000;
        };
        var recent = samples.stream().filter(s -> !s.at.isAfter(now)
                && !s.at.isBefore(now.minus(30, ChronoUnit.DAYS)) && s.millis >= 250 && s.millis <= 300000)
                .toList();
        int n = Math.min(LIMIT, recent.size());
        double estimate = prior;
        double[] history = new double[window];
        for (int i = 0; i < n; i++) {
            double raw = recent.get(recent.size() - n + i).millis;
            double center = prior;
            double radius = prior;
            if (i >= 3) {
                double[] values = Arrays.copyOf(history, Math.min(i, window));
                center = median(values);
                for (int j = 0; j < values.length; j++) values[j] = Math.abs(values[j] - center);
                radius = Math.max(center / 4, 4 * median(values));
            }
            double guarded = Math.clamp(raw, center - radius, center + radius);
            estimate += alpha * (guarded - estimate);
            history[i % window] = raw;
        }
        return new Pace(type, Math.round(estimate), n, n == 0 ? Source.DEFAULT : n < 5 ? Source.SPARSE : Source.RECENT,
                n == 0, "pace-1");
    }

    static double median(double[] values) {
        Arrays.sort(values);
        return (values[(values.length - 1) / 2] + values[values.length / 2]) / 2;
    }
}

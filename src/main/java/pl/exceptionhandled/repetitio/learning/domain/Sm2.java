package pl.exceptionhandled.repetitio.learning.domain;

/** One eligible daily SM-2 transition. Session practice is handled by the caller. */
public record Sm2(int streak, int intervalDays, int easeHundredths) {
    public Sm2 {
        if (streak < 0 || intervalDays < 0 || easeHundredths < 130
                || (streak == 0 && intervalDays > 1) || (streak > 0 && intervalDays == 0)) {
            throw new IllegalArgumentException("Invalid SM-2 state");
        }
    }

    public static Sm2 initial() {
        return new Sm2(0, 0, 250);
    }

    public Sm2 review(int quality, int maximumDays) {
        if (quality < 0 || quality > 5 || maximumDays < 1) {
            throw new IllegalArgumentException("Invalid SM-2 quality or interval bound");
        }
        if (quality < 3) {
            return new Sm2(0, 1, easeHundredths);
        }
        // Apply the prior ease before updating it. Integer arithmetic avoids spurious ceiling days.
        long days = switch (streak) {
            case 0 -> 1;
            case 1 -> 6;
            default -> Math.ceilDiv((long) intervalDays * easeHundredths, 100);
        };
        int distance = 5 - quality;
        int change = 10 - distance * (8 + 2 * distance);
        int ease = Math.max(130, Math.addExact(easeHundredths, change));
        return new Sm2(Math.incrementExact(streak), (int) Math.min(days, maximumDays), ease);
    }
}

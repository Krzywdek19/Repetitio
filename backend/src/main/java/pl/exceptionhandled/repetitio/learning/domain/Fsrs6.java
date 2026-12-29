package pl.exceptionhandled.repetitio.learning.domain;

/** Memory model for an eligible observation, pinned to py-fsrs v6.3.4. */
public record Fsrs6(double difficulty, double stability) {
    private static final double[] W = {
            0.212, 1.2931, 2.3065, 8.2956, 6.4133, 0.8334, 3.0194, 0.001,
            1.8722, 0.1666, 0.796, 1.4835, 0.0614, 0.2629, 1.6483, 0.6014,
            1.8729, 0.5425, 0.0912, 0.0658, 0.1542
    };
    private static final double DECAY = -W[20];
    private static final double FACTOR = Math.expm1(Math.log(0.9) / DECAY);
    private static final double MIN_STABILITY = 0.001;

    public Fsrs6 {
        if (!(difficulty >= 1 && difficulty <= 10 && stability >= MIN_STABILITY && Double.isFinite(stability))) {
            throw new IllegalArgumentException("Invalid FSRS memory state");
        }
    }

    public static Fsrs6 initial(int grade) {
        checkGrade(grade);
        return new Fsrs6(Math.clamp(initialDifficulty(grade), 1, 10), W[grade - 1]);
    }

    public Fsrs6 review(int grade, long elapsedDays) {
        checkGrade(grade);
        if (elapsedDays < 0) {
            throw new IllegalArgumentException("Review precedes previous observation");
        }
        double next = elapsedDays == 0 ? shortTerm(grade) : delayed(grade, retrievability(elapsedDays));
        double damped = difficulty - W[6] * (grade - 3) * (10 - difficulty) / 9;
        // Mean reversion uses the raw easy difficulty, even when it falls below one.
        double blended = W[7] * initialDifficulty(4) + (1 - W[7]) * damped;
        return new Fsrs6(Math.clamp(blended, 1, 10), Math.max(MIN_STABILITY, next));
    }

    public double retrievability(double elapsedDays) {
        if (!Double.isFinite(elapsedDays) || elapsedDays < 0) {
            throw new IllegalArgumentException("Invalid elapsed days");
        }
        return Math.exp(DECAY * Math.log1p(FACTOR * elapsedDays / stability));
    }

    public double interval(double retention) {
        if (!(retention > 0 && retention < 1)) {
            throw new IllegalArgumentException("Invalid target retention");
        }
        double days = stability * (Math.expm1(Math.log(retention) / DECAY) / FACTOR);
        if (!Double.isFinite(days)) {
            throw new ArithmeticException("Unrepresentable interval");
        }
        return days;
    }

    private double shortTerm(int grade) {
        double growth = Math.exp(W[17] * (grade - 3 + W[18])) * Math.pow(stability, -W[19]);
        return stability * (grade == 1 ? growth : Math.max(1, growth));
    }

    private double delayed(int grade, double recall) {
        if (grade == 1) {
            double lapse = W[11] * Math.pow(difficulty, -W[12])
                    * Math.expm1(W[13] * Math.log1p(stability)) * Math.exp((1 - recall) * W[14]);
            return Math.min(lapse, stability / Math.exp(W[17] * W[18]));
        }
        double modifier = switch (grade) {
            case 2 -> W[15];
            case 4 -> W[16];
            default -> 1;
        };
        return stability * (1 + Math.exp(W[8]) * (11 - difficulty) * Math.pow(stability, -W[9])
                * Math.expm1((1 - recall) * W[10]) * modifier);
    }

    private static double initialDifficulty(int grade) {
        return W[4] - Math.exp(W[5] * (grade - 1)) + 1;
    }

    private static void checkGrade(int grade) {
        if (grade < 1 || grade > 4) {
            throw new IllegalArgumentException("Expected FSRS grade 1 through 4");
        }
    }
}

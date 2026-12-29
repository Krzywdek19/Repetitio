package pl.exceptionhandled.repetitio.learning.domain;

public enum Rating {
    AGAIN(2, 1, "Could not recall"),
    HARD(3, 2, "Correct with serious difficulty"),
    GOOD(4, 3, "Correct with normal effort"),
    EASY(5, 4, "Immediate confident recall");

    private final int quality;
    private final int grade;
    private final String meaning;

    Rating(int quality, int grade, String meaning) {
        this.quality = quality;
        this.grade = grade;
        this.meaning = meaning;
    }

    public int quality() { return quality; }
    public int grade() { return grade; }
    public String meaning() { return meaning; }
}

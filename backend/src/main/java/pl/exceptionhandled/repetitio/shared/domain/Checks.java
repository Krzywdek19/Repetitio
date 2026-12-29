package pl.exceptionhandled.repetitio.shared.domain;

public final class Checks {
    private Checks() { }

    public static String text(String value, int maximumLength, String field) {
        if (value == null || value.isBlank() || value.length() > maximumLength) {
            throw new DomainException(DomainException.Kind.INVALID, field + " is invalid.");
        }
        return value.strip();
    }

    public static void version(long actual, long expected) {
        if (expected < 0 || actual != expected) {
            throw DomainException.conflict();
        }
    }
}

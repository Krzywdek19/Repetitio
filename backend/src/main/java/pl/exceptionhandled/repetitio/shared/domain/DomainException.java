package pl.exceptionhandled.repetitio.shared.domain;

public final class DomainException extends RuntimeException {
    public enum Kind { INVALID, NOT_FOUND, CONFLICT, UNAUTHORIZED, UNAVAILABLE, RATE_LIMITED }

    private final Kind kind;
    private final long retryAfterSeconds;

    public DomainException(Kind kind, String message) {
        this(kind, message, 0);
    }

    public DomainException(Kind kind, String message, long retryAfterSeconds) {
        super(message);
        this.kind = kind;
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public Kind kind() { return kind; }
    public long retryAfterSeconds() { return retryAfterSeconds; }

    public static DomainException notFound() {
        return new DomainException(Kind.NOT_FOUND, "Resource not found.");
    }

    public static DomainException conflict() {
        return new DomainException(Kind.CONFLICT, "The resource changed. Reload and retry.");
    }

    public static DomainException unauthorized() {
        return new DomainException(Kind.UNAUTHORIZED, "Authentication failed.");
    }

    public static DomainException unavailable() {
        return new DomainException(Kind.UNAVAILABLE, "Service temporarily unavailable.");
    }
}

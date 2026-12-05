package pl.exceptionhandled.repetitio.auth.domain;

import java.util.Locale;
import java.util.regex.Pattern;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

public record Credentials(String email, String password) {
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    public Credentials {
        if (email == null || email.length() > 254 || !EMAIL.matcher(email.strip()).matches()) {
            throw new DomainException(DomainException.Kind.INVALID, "Email is invalid.");
        }
        email = email.strip().toLowerCase(Locale.ROOT);
        if (password == null || password.length() < 15 || password.length() > 128) {
            throw new DomainException(DomainException.Kind.INVALID, "Password must contain 15–128 characters.");
        }
    }

    @Override
    public String toString() {
        return "Credentials[REDACTED]";
    }
}

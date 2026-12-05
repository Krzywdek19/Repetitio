package pl.exceptionhandled.repetitio.auth.application.port.out;

public interface PasswordHasher {
    String hash(String password);
    boolean matches(String password, String encodedPassword);
    String dummyHash();
}

package pl.exceptionhandled.repetitio.auth.application.port.out;

public interface RefreshSecrets {
    String generate();
    String digest(String token);
}

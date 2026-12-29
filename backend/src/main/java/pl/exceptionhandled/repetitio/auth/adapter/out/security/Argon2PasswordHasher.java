package pl.exceptionhandled.repetitio.auth.adapter.out.security;

import java.util.UUID;
import java.util.concurrent.Semaphore;
import java.util.function.Supplier;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.stereotype.Component;
import pl.exceptionhandled.repetitio.auth.application.port.out.PasswordHasher;
import pl.exceptionhandled.repetitio.configuration.PasswordProperties;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

@Component
public class Argon2PasswordHasher implements PasswordHasher {
    private final Argon2PasswordEncoder encoder;
    private final Semaphore permits;
    private final String dummyHash;

    public Argon2PasswordHasher(PasswordProperties properties) {
        encoder = new Argon2PasswordEncoder(properties.saltLength(), properties.hashLength(),
                properties.parallelism(), properties.memory(), properties.iterations());
        permits = new Semaphore(properties.concurrency());
        dummyHash = encoder.encode(UUID.randomUUID().toString());
    }

    @Override
    public String hash(String password) {
        return withPermit(() -> encoder.encode(password));
    }

    @Override
    public boolean matches(String password, String encodedPassword) {
        return withPermit(() -> encoder.matches(password, encodedPassword));
    }

    @Override
    public String dummyHash() {
        return dummyHash;
    }

    private <T> T withPermit(Supplier<T> operation) {
        // Local bound protects each instance's memory; Redis limits coordinate request rates.
        if (!permits.tryAcquire()) {
            throw DomainException.unavailable();
        }
        try {
            return operation.get();
        } finally {
            permits.release();
        }
    }
}

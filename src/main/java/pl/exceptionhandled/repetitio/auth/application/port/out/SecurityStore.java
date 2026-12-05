package pl.exceptionhandled.repetitio.auth.application.port.out;

import java.time.Duration;

public interface SecurityStore {
    void consume(String bucket, String identity, int maximum, Duration window);
    void revoke(String tokenId, Duration remainingLifetime);
    boolean isRevoked(String tokenId);
    void requireAvailable();
}

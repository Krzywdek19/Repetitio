package pl.exceptionhandled.repetitio.auth.adapter.out.redis;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import pl.exceptionhandled.repetitio.auth.application.port.out.SecurityStore;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

@Component
public class RedisSecurityStore implements SecurityStore {
    private static final DefaultRedisScript<Long> LIMIT = new DefaultRedisScript<>("""
            local count = redis.call('INCR', KEYS[1])
            if count == 1 then redis.call('PEXPIRE', KEYS[1], ARGV[2]) end
            if count > tonumber(ARGV[1]) then return redis.call('PTTL', KEYS[1]) end
            return 0
            """, Long.class);
    private final StringRedisTemplate redis;

    public RedisSecurityStore(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public void consume(String bucket, String identity, int maximum, Duration window) {
        try {
            Long delay = redis.execute(LIMIT, List.of("limit:" + bucket + ":" + digest(identity)),
                    Integer.toString(maximum), Long.toString(window.toMillis()));
            if (delay == null || delay < 0) {
                throw DomainException.unavailable();
            }
            if (delay > 0) {
                throw new DomainException(DomainException.Kind.RATE_LIMITED,
                        "Too many requests. Try again later.", Math.max(1, (delay + 999) / 1000));
            }
        } catch (DataAccessException exception) {
            throw unavailable(exception);
        }
    }

    @Override
    public void revoke(String tokenId, Duration remainingLifetime) {
        if (remainingLifetime.isNegative() || remainingLifetime.isZero()) {
            return;
        }
        try {
            redis.opsForValue().set("revoked:" + tokenId, "1", remainingLifetime);
        } catch (DataAccessException exception) {
            throw unavailable(exception);
        }
    }

    @Override
    public boolean isRevoked(String tokenId) {
        try {
            return Boolean.TRUE.equals(redis.hasKey("revoked:" + tokenId));
        } catch (DataAccessException exception) {
            throw unavailable(exception);
        }
    }

    @Override
    public void requireAvailable() {
        try {
            redis.hasKey("security:availability");
        } catch (DataAccessException exception) {
            throw unavailable(exception);
        }
    }

    private DomainException unavailable(DataAccessException cause) {
        DomainException failure = DomainException.unavailable();
        failure.initCause(cause);
        return failure;
    }

    private String digest(String identity) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(identity.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required by the Java runtime.", exception);
        }
    }
}

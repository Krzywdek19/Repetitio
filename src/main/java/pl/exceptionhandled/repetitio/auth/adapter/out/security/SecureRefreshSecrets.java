package pl.exceptionhandled.repetitio.auth.adapter.out.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.stereotype.Component;
import pl.exceptionhandled.repetitio.auth.application.port.out.RefreshSecrets;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

@Component
public class SecureRefreshSecrets implements RefreshSecrets {
    private final SecureRandom random = new SecureRandom();

    @Override
    public String generate() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    @Override
    public String digest(String token) {
        if (token == null || !token.matches("[A-Za-z0-9_-]{43}")) {
            throw DomainException.unauthorized();
        }
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required by the Java runtime.", exception);
        }
    }
}

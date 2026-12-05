package pl.exceptionhandled.repetitio.auth.adapter.out.security;

import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Component;
import pl.exceptionhandled.repetitio.auth.application.port.out.AccessTokens;
import pl.exceptionhandled.repetitio.configuration.JwtProperties;

@Component
public class Es256AccessTokens implements AccessTokens {
    private final JwtEncoder encoder;
    private final JwtProperties properties;
    private final Clock clock;

    public Es256AccessTokens(JwtEncoder encoder, JwtProperties properties, Clock clock) {
        this.encoder = encoder;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    public IssuedToken issue(UUID userId, UUID sessionId) {
        var now = clock.instant();
        var expiresAt = now.plus(properties.accessTokenTtl());
        var claims = JwtClaimsSet.builder().issuer(properties.issuer()).audience(List.of(properties.audience()))
                .subject(userId.toString()).id(UUID.randomUUID().toString()).issuedAt(now).expiresAt(expiresAt)
                .claim("sid", sessionId.toString()).build();
        var header = JwsHeader.with(SignatureAlgorithm.ES256).keyId(properties.keyId()).build();
        return new IssuedToken(encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue(), expiresAt);
    }
}

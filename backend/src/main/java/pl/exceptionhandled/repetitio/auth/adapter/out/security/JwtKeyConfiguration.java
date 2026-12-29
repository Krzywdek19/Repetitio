package pl.exceptionhandled.repetitio.auth.adapter.out.security;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.AlgorithmParameters;
import java.security.KeyFactory;
import java.security.Signature;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.ECKey;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import pl.exceptionhandled.repetitio.configuration.JwtProperties;

@Configuration(proxyBeanMethods = false)
public class JwtKeyConfiguration {
    @Bean
    ECKey signingKey(JwtProperties properties) throws Exception {
        KeyFactory factory = KeyFactory.getInstance("EC");
        var privateKey = (ECPrivateKey) factory.generatePrivate(
                new PKCS8EncodedKeySpec(readPem(properties.privateKeyPath(), "PRIVATE KEY")));
        var publicKey = (ECPublicKey) factory.generatePublic(
                new X509EncodedKeySpec(readPem(properties.publicKeyPath(), "PUBLIC KEY")));
        requireP256(publicKey.getParams());
        requireP256(privateKey.getParams());
        Signature signature = Signature.getInstance("SHA256withECDSA");
        byte[] challenge = "Repetitio key pair validation".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        signature.initSign(privateKey);
        signature.update(challenge);
        byte[] signed = signature.sign();
        signature.initVerify(publicKey);
        signature.update(challenge);
        if (!signature.verify(signed)) {
            throw new IllegalArgumentException("JWT signing and verification keys do not match.");
        }
        return new ECKey.Builder(Curve.P_256, publicKey).privateKey(privateKey)
                .keyID(properties.keyId()).algorithm(JWSAlgorithm.ES256).build();
    }

    @Bean
    JwtEncoder jwtEncoder(ECKey key) {
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)));
    }

    @Bean
    JwtDecoder jwtDecoder(ECKey key, JwtProperties properties, Clock clock) {
        var processor = new DefaultJWTProcessor<SecurityContext>();
        processor.setJWTClaimsSetVerifier(new com.nimbusds.jwt.proc.DefaultJWTClaimsVerifier<>() {
            @Override
            protected java.util.Date currentTime() {
                return java.util.Date.from(clock.instant());
            }
        });
        processor.setJWSKeySelector(new JWSVerificationKeySelector<>(JWSAlgorithm.ES256,
                new ImmutableJWKSet<>(new JWKSet(key.toPublicJWK()))));
        var decoder = new NimbusJwtDecoder(processor);
        var timestamps = new JwtTimestampValidator(Duration.ZERO);
        timestamps.setClock(clock);
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(List.of(timestamps,
                new JwtIssuerValidator(properties.issuer()), jwt -> validateClaims(jwt, properties, clock))));
        return decoder;
    }

    private OAuth2TokenValidatorResult validateClaims(Jwt jwt, JwtProperties properties, Clock clock) {
        try {
            UUID.fromString(jwt.getSubject());
            UUID.fromString(jwt.getId());
            UUID.fromString(jwt.getClaimAsString("sid"));
            if (jwt.getExpiresAt() != null && jwt.getIssuedAt() != null
                    && jwt.getExpiresAt().isAfter(jwt.getIssuedAt())
                    && !jwt.getIssuedAt().isAfter(clock.instant().plusSeconds(30))
                    && jwt.getAudience().contains(properties.audience())
                    && properties.keyId().equals(jwt.getHeaders().get("kid"))) {
                return OAuth2TokenValidatorResult.success();
            }
        } catch (IllegalArgumentException | NullPointerException exception) {
            // Invalid or absent mandatory claims are authentication failures.
        }
        return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Invalid token claims.", null));
    }

    private byte[] readPem(Path path, String label) throws java.io.IOException {
        String pem = Files.readString(path);
        String encoded = pem.replace("-----BEGIN " + label + "-----", "")
                .replace("-----END " + label + "-----", "").replaceAll("\\s", "");
        return Base64.getDecoder().decode(encoded);
    }

    private void requireP256(ECParameterSpec actual) throws Exception {
        AlgorithmParameters parameters = AlgorithmParameters.getInstance("EC");
        parameters.init(new ECGenParameterSpec("secp256r1"));
        ECParameterSpec expected = parameters.getParameterSpec(ECParameterSpec.class);
        if (!actual.getCurve().equals(expected.getCurve()) || !actual.getGenerator().equals(expected.getGenerator())
                || !actual.getOrder().equals(expected.getOrder()) || actual.getCofactor() != expected.getCofactor()) {
            throw new IllegalArgumentException("JWT keys must use P-256.");
        }
    }
}

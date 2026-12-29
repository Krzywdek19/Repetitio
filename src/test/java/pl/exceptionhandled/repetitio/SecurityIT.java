package pl.exceptionhandled.repetitio;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.web-security.allowed-origins=https://study.example.test")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class SecurityIT {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper mapper;
    @Autowired private JwtEncoder encoder;

    @Test
    void browserCanGradeFromAnAllowedOriginOnly() throws Exception {
        String path = "/api/v1/decks/{deck}/learning/sessions/{session}/items/{item}/attempts/{attempt}";
        for (String origin : List.of("https://study.example.test", "https://other.example.test")) {
            var preflight = org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options(path,
                            UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID())
                    .header("Origin", origin)
                    .header("Access-Control-Request-Method", "PUT")
                    .header("Access-Control-Request-Headers", "authorization,content-type,idempotency-key");
            if (origin.equals("https://study.example.test")) {
                var response = mvc.perform(preflight).andExpect(status().isOk()).andReturn().getResponse();
                assertThat(response.getHeader("Access-Control-Allow-Origin")).isEqualTo(origin);
                assertThat(response.getHeader("Access-Control-Allow-Headers"))
                        .containsIgnoringCase("Idempotency-Key").containsIgnoringCase("Authorization")
                        .containsIgnoringCase("Content-Type");
            } else {
                mvc.perform(preflight).andExpect(status().isForbidden());
            }
        }
    }

    @Test
    void shouldRegisterLoginAndRetrieveAccountWithEs256() throws Exception {
        String email = UUID.randomUUID() + "@example.test";
        String body = mapper.writeValueAsString(java.util.Map.of("email", email, "password", "A long passphrase!"));
        mvc.perform(csrf(post("/api/v1/auth/register")).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        var login = mvc.perform(csrf(post("/api/v1/auth/login")).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn();
        String token = mapper.readTree(login.getResponse().getContentAsString()).get("accessToken").asText();
        assertThat(com.nimbusds.jwt.SignedJWT.parse(token).getHeader().getAlgorithm().getName()).isEqualTo("ES256");
        mvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email));
        mvc.perform(csrf(post("/api/v1/auth/register")).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value("The request conflicts with current state."));
    }

    @Test
    void shouldRejectMissingCsrfAndMissingAuthenticationAndOversizedBody() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
        mvc.perform(get("/api/v1/users/me")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/register").content("x".repeat(262145)))
                .andExpect(status().isPayloadTooLarge());
        mvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectExpiredWrongAudienceMissingClaimsAndTamperedJwt() throws Exception {
        String expired = signedToken(Instant.now().minusSeconds(10), "repetitio-api", UUID.randomUUID().toString());
        String wrongAudience = signedToken(Instant.now().plusSeconds(120), "wrong", UUID.randomUUID().toString());
        String wrongSubject = signedToken(Instant.now().plusSeconds(120), "repetitio-api", "not-a-uuid");
        String valid = signedToken(Instant.now().plusSeconds(120), "repetitio-api", UUID.randomUUID().toString());
        String[] parts = valid.split("\\.");
        String signature = (parts[2].startsWith("A") ? "B" : "A") + parts[2].substring(1);
        for (String token : List.of(expired, wrongAudience, wrongSubject, parts[0] + "." + parts[1] + "." + signature,
                "eyJhbGciOiJub25lIn0.e30.")) {
            mvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer " + token))
                    .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
        }
    }

    private String signedToken(Instant expiry, String audience, String subject) {
        var claims = JwtClaimsSet.builder().issuer("repetitio").audience(List.of(audience)).subject(subject)
                .id(UUID.randomUUID().toString()).claim("sid", UUID.randomUUID().toString())
                .issuedAt(Instant.now().minusSeconds(60)).expiresAt(expiry).build();
        return encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(SignatureAlgorithm.ES256).keyId("test-key").build(), claims)).getTokenValue();
    }

    private MockHttpServletRequestBuilder csrf(MockHttpServletRequestBuilder request) throws Exception {
        var response = mvc.perform(get("/api/v1/auth/csrf")).andExpect(status().isOk()).andReturn().getResponse();
        Cookie cookie = response.getCookie("XSRF-TOKEN");
        String token = mapper.readTree(response.getContentAsString()).get("token").asText();
        return request.cookie(cookie).header("X-XSRF-TOKEN", token).with(servlet -> {
            servlet.setRemoteAddr(UUID.randomUUID().toString());
            return servlet;
        });
    }
}

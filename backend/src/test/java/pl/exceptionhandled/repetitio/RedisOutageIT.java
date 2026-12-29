package pl.exceptionhandled.repetitio;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.GenericContainer;
import tools.jackson.databind.ObjectMapper;
import pl.exceptionhandled.repetitio.auth.application.port.out.AccessTokens;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.test.redis-outage=true")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@DirtiesContext
class RedisOutageIT {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper mapper;
    @Autowired private AccessTokens tokens;
    @Autowired @Qualifier("redisContainer") private GenericContainer<?> redis;

    @Test
    void shouldFailClosedForAuthenticationAndAuthenticatedRequestsWhenRealRedisStops() throws Exception {
        String access = tokens.issue(UUID.randomUUID(), UUID.randomUUID()).value();
        var csrf = mvc.perform(get("/api/v1/auth/csrf")).andReturn().getResponse();
        String csrfToken = mapper.readTree(csrf.getContentAsString()).get("token").asText();
        redis.stop();
        mvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer " + access))
                .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.status").value(503));
        for (String endpoint : java.util.List.of("register", "login", "refresh")) {
            mvc.perform(post("/api/v1/auth/" + endpoint).cookie(csrf.getCookie("XSRF-TOKEN"))
                            .header("X-XSRF-TOKEN", csrfToken).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"outage@example.test\",\"password\":\"A long outage password!\"}"))
                    .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.detail").value("Service temporarily unavailable."));
        }
    }
}

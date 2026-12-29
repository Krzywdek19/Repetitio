package pl.exceptionhandled.repetitio;

import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"springdoc.api-docs.enabled=true", "springdoc.swagger-ui.enabled=true"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class OpenApiIT {
    @Autowired private MockMvc mvc;

    @Test
    void shouldDescribeResourceVersionsAndAuthenticationSecurity() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/notes/{id}'].put").exists())
                .andExpect(jsonPath("$.paths['/api/v1/subjects/{id}/flashcards'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/logout'].post.security[0].bearer").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/logout'].post.security[0].csrf").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/csrf'].get.parameters").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/auth/refresh'].post.security[0].refreshCookie").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/login'].post.security[0].csrfCookie").exists())
                .andExpect(jsonPath("$.components.securitySchemes.refreshCookie.name").value("refresh_token"))
                .andExpect(jsonPath("$.components.schemas.ProblemDetail").exists());
    }

    @Autowired private ObjectMapper mapper;

    @Test
    void resolvesAllSchemaReferencesAndDocumentsReviewResponses() throws Exception {
        String body = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        var api = mapper.readTree(body);
        var references = java.util.regex.Pattern.compile("\"\\$ref\"\\s*:\\s*\"#([^\"]+)\"").matcher(body);
        int checked = 0;
        while (references.find()) {
            String pointer = references.group(1);
            org.assertj.core.api.Assertions.assertThat(api.at(pointer).isMissingNode()).as(pointer).isFalse();
            checked++;
        }
        org.assertj.core.api.Assertions.assertThat(checked).isGreaterThan(0);
        String prefix = "/api/v1/decks/{deckId}/learning";
        var paths = api.get("paths");
        var planning = paths.get("/api/v1/decks/{deckId}/planning/plan");
        org.assertj.core.api.Assertions.assertThat(planning.at("/get/security/0/bearer").isMissingNode()).isFalse();
        org.assertj.core.api.Assertions.assertThat(paths.has("/api/v1/decks/{deckId}/planning/goal")).isTrue();
        var grade = paths.get(prefix + "/sessions/{sessionId}/items/{itemId}/attempts/{attemptId}").get("put");
        org.assertj.core.api.Assertions.assertThat(grade.get("responses").has("201")).isTrue();
        org.assertj.core.api.Assertions.assertThat(grade.get("responses").has("200")).isTrue();
        org.assertj.core.api.Assertions.assertThat(grade.at("/security/0/bearer").isArray()).isTrue();
        for (String endpoint : java.util.List.of("/statistics", "/reviews", "/queue", "/settings", "/sessions/{sessionId}")) {
            org.assertj.core.api.Assertions.assertThat(paths.get(prefix + endpoint).has("get")).isTrue();
        }
    }
}

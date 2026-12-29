package pl.exceptionhandled.repetitio;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import pl.exceptionhandled.repetitio.auth.application.service.AccountService;
import pl.exceptionhandled.repetitio.auth.application.service.SessionService;
import pl.exceptionhandled.repetitio.auth.domain.Credentials;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class HttpWorkflowIT {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper mapper;
    @Autowired private AccountService accounts;
    @Autowired private SessionService sessions;

    @Test
    void shouldCompleteSubjectNoteAndFlashcardHttpWorkflow() throws Exception {
        String token = token();
        String subjectId = call(post("/api/v1/subjects"), token, Map.of("name", "Biology"), 201).get("id").asText();
        String noteId = call(post("/api/v1/subjects/" + subjectId + "/notes"), token,
                Map.of("title", "Cell", "content", NoteIT.content("Mitochondria").document()), 201).get("id").asText();
        String cardId = call(post("/api/v1/subjects/" + subjectId + "/flashcards"), token,
                Map.of("question", "What?", "answer", "Cell", "sourceNoteIds", java.util.List.of(noteId)), 201).get("id").asText();
        mvc.perform(get("/api/v1/subjects/" + subjectId + "/notes").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].id").value(noteId));
        mvc.perform(get("/api/v1/notes").param("query", "mito").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        call(put("/api/v1/notes/" + noteId), token,
                Map.of("subjectId", subjectId, "title", "Updated", "content", NoteIT.content("Changed").document(), "version", 0), 200);
        call(put("/api/v1/flashcards/" + cardId), token,
                Map.of("question", "New", "answer", "New", "sourceNoteIds", java.util.List.of(), "version", 0), 200);
        call(put("/api/v1/subjects/" + subjectId), token, Map.of("name", "Updated", "version", 0), 200);
        mvc.perform(delete("/api/v1/subjects/" + subjectId).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/notes/" + noteId).header("Authorization", "Bearer " + token)).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/flashcards/" + cardId).header("Authorization", "Bearer " + token)).andExpect(status().isNotFound());
    }

    @Test
    void shouldHideOtherAccountsResourcesAndRejectMissingVersionsAndInvalidDocuments() throws Exception {
        String owner = token();
        String other = token();
        String id = call(post("/api/v1/subjects"), owner, Map.of("name", "Private"), 201).get("id").asText();
        mvc.perform(get("/api/v1/subjects/" + id).header("Authorization", "Bearer " + other))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
        call(put("/api/v1/subjects/" + id), owner, Map.of("name", "Missing version"), 400);
        call(put("/api/v1/subjects/" + id), owner, Map.of("name", "Changed", "version", 0), 200);
        call(put("/api/v1/subjects/" + id), owner, Map.of("name", "Stale", "version", 0), 409);
        call(post("/api/v1/subjects/" + id + "/notes"), owner,
                Map.of("title", "Unsafe", "content", Map.of("type", "html", "html", "<script>")), 400);
        call(post("/api/v1/subjects/" + id + "/flashcards"), other,
                Map.of("question", "Q", "answer", "A", "sourceNoteIds", java.util.List.of()), 404);
        mvc.perform(get("/api/v1/subjects").param("size", "101").header("Authorization", "Bearer " + owner))
                .andExpect(status().isBadRequest());
    }

    @Test
    void configuresOneOwnedDeckWithValidatedVersionedSettings() throws Exception {
        String owner = token();
        String other = token();
        String subject = call(post("/api/v1/subjects"), owner, Map.of("name", "Plants"), 201).get("id").asText();
        String decks = "/api/v1/subjects/" + subject + "/decks";
        String defaultId = call(get(decks), owner, Map.of(), 200).get("items").get(0).get("id").asText();
        String deck = call(post(decks), owner, Map.of("name", "Roots"), 201).get("id").asText();
        String path = "/api/v1/decks/" + deck + "/learning/settings";
        mvc.perform(get("/api/v1/learning/algorithms")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/learning/algorithms").header("Authorization", "Bearer " + owner))
                .andExpect(jsonPath("$.algorithms[1].implementationVersion").value("fsrs6-1"))
                .andExpect(jsonPath("$.ratings[0].fsrsGrade").value(1));
        var selection = Map.of("algorithm", "FSRS", "implementationVersion", "fsrs6-1",
                "parameters", Map.of("desiredRetention", 0.95), "version", 0);
        call(get(path), other, Map.of(), 404);
        call(put(path), other, selection, 404);
        call(put(path), owner, Map.of("algorithm", "FSRS", "implementationVersion", "fsrs6-1",
                "parameters", Map.of("desiredRetention", 1), "version", 0), 400);
        call(put(path), owner, Map.of("algorithm", "FSRS", "implementationVersion", "fsrs6-1",
                "parameters", Map.of(), "version", 0.9), 400);
        call(put(path), owner, selection, 200);
        call(put(path), owner, selection, 409);
        call(put(path), owner, Map.of("algorithm", "FSRS", "implementationVersion", "fsrs6-1",
                "parameters", Map.of("desiredRetention", 0.95), "version", 1), 200);
        mvc.perform(get(path).header("Authorization", "Bearer " + owner))
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.parameters.desiredRetention").value(0.95));
        mvc.perform(get("/api/v1/decks/" + defaultId + "/learning/settings").header("Authorization", "Bearer " + owner))
                .andExpect(jsonPath("$.algorithm").value("SM2")).andExpect(jsonPath("$.version").value(0));
    }

    @Test
    void gradesOnlyTheOwnedOfferAndReturnsImmutableReceipt() throws Exception {
        String owner = token();
        String other = token();
        String subject = call(post("/api/v1/subjects"), owner, Map.of("name", "Plants"), 201).get("id").asText();
        String id = call(post("/api/v1/subjects/" + subject + "/decks"), owner,
                Map.of("name", "Leaves"), 201).get("id").asText();
        String deck = "/api/v1/decks/" + id;
        call(post(deck + "/flashcards"), owner, Map.of("question", "Q", "answer", "A", "sourceNoteIds", java.util.List.of()), 201);
        String session = deck + "/learning/sessions/" + UUID.randomUUID();
        call(put(session), owner, Map.of("settingsVersion", 0.7, "limit", 1), 400);
        call(put(session), owner, Map.of("settingsVersion", 0, "limit", 1.5), 400);
        call(put(deck), owner, Map.of("version", -0.1, "name", "Invalid"), 400);
        call(put(session), owner, Map.of("settingsVersion", 0), 200);
        var offer = call(get(session), owner, Map.of(), 200).get("offer");
        String path = session + "/items/" + offer.get("itemId").asText() + "/attempts/" + offer.get("attemptId").asText();
        String key = UUID.randomUUID().toString();
        String header = "Idempotency-Key";
        var body = Map.of("rating", "GOOD");
        call(put(path), owner, body, 400);
        call(put(path).header(header, key, UUID.randomUUID().toString()), owner, body, 400);
        call(put(path).header(header, key), other, body, 404);
        call(put(path).header(header, key), owner, Map.of("rating", "WRONG"), 400);
        call(put(path).header(header, key), owner, Map.of("rating", 2), 400);
        var result = call(put(path).header(header, key), owner, body, 201);
        mvc.perform(put(session + "/completion").header("Authorization", "Bearer " + owner))
                .andExpect(status().isNoContent());
        mvc.perform(get(deck + "/learning/statistics").header("Authorization", "Bearer " + owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.all.attempts").value(1))
                .andExpect(jsonPath("$.firstAttempts.recallFraction").value(1.0));
        mvc.perform(get(deck + "/learning/reviews").header("Authorization", "Bearer " + owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].rating").value("GOOD"))
                .andExpect(jsonPath("$.items[0].retryKey").doesNotExist());
        call(get(deck + "/learning/reviews"), other, Map.of(), 404);
        var replay = call(put(path).header(header, key), owner, body, 200);
        org.assertj.core.api.Assertions.assertThat(replay).isEqualTo(result);
        org.assertj.core.api.Assertions.assertThat(result.get("progressVersion").asLong()).isOne();
        call(put(path).header(header, key), owner, Map.of("rating", "AGAIN"), 409);
        call(put(path).header(header, key), other, body, 404);
    }

    private JsonNode call(MockHttpServletRequestBuilder request, String token, Object body, int expected) throws Exception {
        var response = mvc.perform(request.header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(body)))
                .andExpect(status().is(expected)).andReturn().getResponse();
        return mapper.readTree(response.getContentAsString());
    }

    private String token() {
        var user = accounts.register(new Credentials(UUID.randomUUID() + "@example.test", "A long HTTP password!"),
                UUID.randomUUID().toString());
        return sessions.start(user.id()).accessToken();
    }

    @Test
    void exposesOnlyOwnedVersionedPlansAndBindsTiming() throws Exception {
        String owner = token();
        String other = token();
        String subject = call(post("/api/v1/subjects"), owner, Map.of("name", "Plants"), 201).get("id").asText();
        String deck = "/api/v1/decks/" + call(post("/api/v1/subjects/" + subject + "/decks"), owner,
                Map.of("name", "Leaves"), 201).get("id").asText();
        call(post(deck + "/flashcards"), owner, Map.of("question", "Q", "answer", "A", "sourceNoteIds", java.util.List.of()), 201);
        String p = deck + "/planning";
        mvc.perform(get(p + "/plan")).andExpect(status().isUnauthorized());
        for (String endpoint : new String[]{"/settings", "/plan", "/revisions"}) {
            call(get(p + endpoint), other, Map.of(), 404);
        }
        var settings = Map.of("version", 0, "paused", false, "zone", "Europe/Warsaw", "dailySeconds", 800);
        call(put(p + "/settings"), other, settings, 404);
        call(put(p + "/settings"), owner, Map.of("version", 0, "zone", "bad", "paused", false), 400);
        for (Object value : java.util.List.of(0, 1, "true", "false")) {
            call(put(p + "/settings"), owner, Map.of("version", 0, "zone", "UTC", "paused", value), 400);
        }
        call(put(p + "/settings"), owner, settings, 200);
        call(put(p + "/settings"), owner, settings, 409);
        var date = java.time.LocalDate.now(java.time.ZoneOffset.UTC).plusDays(10).toString();
        var goal = Map.of("version", 1, "action", "CREATE", "date", date);
        call(put(p + "/goal"), other, goal, 404);
        call(put(p + "/goal"), owner, Map.of("version", 1, "action", "CREATE", "date", "9999-12-31"), 400);
        var target = java.time.LocalDate.parse(date);
        for (Object value : java.util.List.of(date + "T00:00:00", "2026-02-29", target.toEpochDay(),
                java.util.List.of(target.getYear(), target.getMonthValue(), target.getDayOfMonth()))) {
            call(put(p + "/goal"), owner, Map.of("version", 1, "action", "CREATE", "date", value), 400);
        }
        call(put(p + "/goal"), owner, goal, 200);
        call(put(p + "/goal"), owner, Map.of("version", 2, "action", "CANCEL", "goalId", UUID.randomUUID()), 404);
        call(get(p + "/revisions?size=101"), owner, Map.of(), 400);
        call(get(p + "/revisions?size=1&before=2"), owner, Map.of(), 200);
        var plan = call(get(p + "/plan"), owner, Map.of(), 200);
        String id = UUID.randomUUID().toString();
        var request = Map.of("revision", plan.get("revision").asText());
        call(put(p + "/sessions/" + id), other, request, 404);
        call(put(p + "/sessions/" + id), owner, request, 200);
        String session = deck + "/learning/sessions/" + id;
        var offer = call(get(session), owner, Map.of(), 200).get("offer");
        String attempt = "/attempts/" + offer.get("attemptId").asText();
        call(put(session + attempt + "/start"), other, Map.of(), 404);
        call(put(session + attempt + "/start"), owner, Map.of(), 200);
        String path = session + "/items/" + offer.get("itemId").asText() + attempt;
        String key = UUID.randomUUID().toString();
        for (Object malformed : java.util.List.of(0.5, "1000", new java.math.BigInteger("9223372036854775808"))) {
            call(put(path).header("Idempotency-Key", key), owner, Map.of("rating", "GOOD", "activeMillis", malformed), 400);
        }
        var receipt = call(put(path).header("Idempotency-Key", key), owner,
                Map.of("rating", "GOOD", "activeMillis", -1), 201);
        org.assertj.core.api.Assertions.assertThat(receipt.at("/timing/quality").asText()).isEqualTo("IMPLAUSIBLE");
        call(put(path).header("Idempotency-Key", key), owner, Map.of("rating", "GOOD", "activeMillis", 1), 409);
    }
}

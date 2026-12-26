package pl.exceptionhandled.repetitio;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.core.io.ClassPathResource;
import org.springframework.transaction.annotation.Transactional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class SchemaIT {
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void shouldMigrateEmptyDatabaseAndEnforceNormalizedUniqueEmails() {
        String email = UUID.randomUUID() + "@example.test";
        insertUser(email);
        assertThatThrownBy(() -> insertUser(email)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insertUser("UpperCase@example.test"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM databasechangelog", Integer.class)).isEqualTo(10);
    }

    @Test
    void shouldEnforceSameSubjectSourcesAndCascadeWithoutDeletingFlashcards() {
        UUID userId = insertUser(UUID.randomUUID() + "@example.test");
        UUID subjectId = insertSubject(userId);
        UUID otherSubjectId = insertSubject(userId);
        UUID noteId = UUID.randomUUID();
        UUID flashcardId = UUID.randomUUID();
        jdbc.update("INSERT INTO notes VALUES (?, ?, 'Title', '{\"type\":\"doc\"}'::jsonb, '', now(), now(), 0)",
                noteId, subjectId);
        jdbc.update("INSERT INTO flashcards VALUES (?, ?, 'Question', 'Answer', now(), now(), 0)",
                flashcardId, subjectId);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO flashcard_sources VALUES (?, ?, ?)",
                flashcardId, noteId, otherSubjectId)).isInstanceOf(DataIntegrityViolationException.class);
        jdbc.update("INSERT INTO flashcard_sources VALUES (?, ?, ?)", flashcardId, noteId, subjectId);
        jdbc.update("DELETE FROM notes WHERE id = ?", noteId);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM flashcard_sources WHERE flashcard_id = ?",
                Integer.class, flashcardId)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM flashcards WHERE id = ?",
                Integer.class, flashcardId)).isOne();
        jdbc.update("DELETE FROM subjects WHERE id = ?", subjectId);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM flashcards WHERE id = ?",
                Integer.class, flashcardId)).isZero();
    }

    @Test
    @Transactional
    void upgradesPopulatedAndEmptySubjectsWithoutChangingCardOrSourceData() throws IOException {
        jdbc.execute("CREATE SCHEMA upgrade_test");
        jdbc.execute("SET LOCAL search_path TO upgrade_test");
        apply("001-accounts");
        apply("002-learning-materials");
        UUID owner = insertUser("legacy@example.test");
        UUID subject = insertSubject(owner);
        UUID empty = insertSubject(insertUser("other@example.test"));
        UUID card = UUID.randomUUID();
        UUID note = UUID.randomUUID();
        jdbc.update("INSERT INTO notes VALUES (?, ?, 'Title', '{}'::jsonb, '', now(), now(), 0)", note, subject);
        jdbc.update("INSERT INTO flashcards VALUES (?, ?, 'Q', 'A', now(), now(), 7)", card, subject);
        jdbc.update("INSERT INTO flashcard_sources VALUES (?, ?, ?)", card, note, subject);
        var original = jdbc.queryForMap("SELECT * FROM flashcards");
        apply("004-decks");
        assertThat(jdbc.queryForMap("SELECT * FROM flashcards")).containsAllEntriesOf(original);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM decks WHERE is_default", Integer.class)).isEqualTo(2);
        assertThat(jdbc.queryForObject("""
                SELECT s.user_id FROM flashcards f JOIN decks d ON f.deck_id=d.id
                JOIN subjects s ON s.id=d.subject_id JOIN flashcard_sources l ON l.flashcard_id=f.id
                WHERE l.note_id=? AND f.id=? AND d.is_default
                """, UUID.class, note, card)).isEqualTo(owner);
        assertThatThrownBy(() -> jdbc.update("""
                UPDATE flashcards SET deck_id=(SELECT id FROM decks WHERE subject_id=?) WHERE id=?
                """, empty, card)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @Transactional
    void separatesReviewAndLiquibasePrivilegesForTheRuntimeRole() throws IOException {
        jdbc.execute("CREATE ROLE review_test_runtime NOLOGIN");
        jdbc.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON databasechangelog, databasechangeloglock, "
                + "accepted_reviews TO review_test_runtime");
        jdbc.execute("SET LOCAL repetitio.runtime_role = 'review_test_runtime'");
        apply("009-runtime-privileges");
        for (String metadata : java.util.List.of("databasechangelog", "databasechangeloglock")) {
            assertThat(jdbc.queryForObject("SELECT has_table_privilege('review_test_runtime', ?, "
                    + "'SELECT, INSERT, UPDATE, DELETE')", Boolean.class, metadata)).isFalse();
        }
        assertThat(jdbc.queryForObject("SELECT has_table_privilege('review_test_runtime', 'accepted_reviews', "
                + "'UPDATE, DELETE')", Boolean.class)).isFalse();
        for (String allowed : java.util.List.of("SELECT", "INSERT")) {
            assertThat(jdbc.queryForObject("SELECT has_table_privilege('review_test_runtime', 'accepted_reviews', ?)",
                    Boolean.class, allowed)).isTrue();
        }
    }

    private void apply(String name) throws IOException {
        jdbc.execute(new ClassPathResource("db/changelog/changes/" + name + ".sql")
                .getContentAsString(StandardCharsets.UTF_8));
    }

    private UUID insertUser(String email) {
        UUID userId = UUID.randomUUID();
        jdbc.update("INSERT INTO users VALUES (?, ?, 'test-hash', now(), now())", userId, email);
        return userId;
    }

    private UUID insertSubject(UUID userId) {
        UUID subjectId = UUID.randomUUID();
        jdbc.update("INSERT INTO subjects VALUES (?, ?, 'Subject', now(), now(), 0)", subjectId, userId);
        return subjectId;
    }
}

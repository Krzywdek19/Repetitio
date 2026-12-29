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
        assertThat(jdbc.queryForObject("SELECT count(*) FROM databasechangelog", Integer.class)).isEqualTo(14);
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
        // Exercise the historical grants in a transaction-local pre-rename schema.
        jdbc.execute("CREATE SCHEMA grants_upgrade");
        jdbc.execute("SET LOCAL search_path TO grants_upgrade, public");
        jdbc.execute("CREATE TABLE accepted_reviews (LIKE public.review_logs)");
        jdbc.execute("CREATE TABLE learning_progress (LIKE public.review_schedules)");
        jdbc.execute("CREATE ROLE review_test_runtime NOLOGIN");
        jdbc.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON databasechangelog, databasechangeloglock, "
                + "accepted_reviews TO review_test_runtime");
        jdbc.execute("SET LOCAL repetitio.runtime_role = 'review_test_runtime'");
        apply("009-runtime-privileges");
        apply("014-review-relations");
        for (String metadata : java.util.List.of("databasechangelog", "databasechangeloglock")) {
            assertThat(jdbc.queryForObject("SELECT has_table_privilege('review_test_runtime', ?, "
                    + "'SELECT, INSERT, UPDATE, DELETE')", Boolean.class, metadata)).isFalse();
        }
        assertThat(jdbc.queryForObject("SELECT has_table_privilege('review_test_runtime', 'review_logs', "
                + "'UPDATE, DELETE')", Boolean.class)).isFalse();
        for (String allowed : java.util.List.of("SELECT", "INSERT")) {
            assertThat(jdbc.queryForObject("SELECT has_table_privilege('review_test_runtime', 'review_logs', ?)",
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

    @Test
    @Transactional
    void upgradesPopulatedLearningWithoutInventingObservations() throws IOException {
        jdbc.execute("CREATE SCHEMA learning_upgrade");
        jdbc.execute("SET LOCAL search_path TO learning_upgrade");
        for (String migration : java.util.List.of("001-accounts", "002-learning-materials", "003-refresh-sessions",
                "004-decks", "005-learning-settings", "006-study-sessions", "007-accepted-reviews",
                "008-learning-integrity", "009-runtime-privileges")) apply(migration);
        UUID subject = insertSubject(insertUser("legacy@example.test"));
        jdbc.update("INSERT INTO flashcards VALUES (gen_random_uuid(), ?, 'Q', 'A', now(), now(), 0)", subject);
        jdbc.execute("""
                INSERT INTO study_sessions
                SELECT id,gen_random_uuid(),0,'SM2','sm2-1',0.90,1,1,now(),now()+interval '24 hours',NULL FROM decks;
                INSERT INTO study_items
                SELECT s.deck_id,s.id,gen_random_uuid(),gen_random_uuid(),f.id,1,'NEW',1,now(),0,0,NULL,false,true
                FROM study_sessions s JOIN flashcards f ON f.deck_id=s.deck_id;
                INSERT INTO accepted_reviews
                SELECT deck_id,session_id,id,attempt_id,gen_random_uuid(),card_id,0,1,'GOOD','NEW',
                       now(),now()+interval '1 day',0,'SM2','sm2-1',0.90,'legacy','sm2-1','fsrs6-1',true,NULL
                FROM study_items;
                INSERT INTO learning_progress
                SELECT deck_id,card_id,sequence,reviewed_at,due_at,reviewed_at,1,'sm2-1','fsrs6-1',
                       '{"streak":1,"intervalDays":1,"easeHundredths":250}'::jsonb,
                       '{"difficulty":5,"stability":2}'::jsonb FROM accepted_reviews;
                SET CONSTRAINTS ALL IMMEDIATE;
                """);
        var before = jdbc.queryForMap("SELECT * FROM accepted_reviews");
        jdbc.execute("CREATE ROLE planning_test_runtime NOLOGIN");
        jdbc.execute("SET LOCAL repetitio.runtime_role='planning_test_runtime'");
        apply("010-planning");
        apply("011-review-timing");
        apply("012-plan-context");
        apply("013-study-evidence");
        var checkpoint = jdbc.queryForMap("SELECT * FROM learning_progress");
        var ids = jdbc.queryForMap("SELECT 'learning_progress'::regclass::oid AS schedule, "
                + "'accepted_reviews'::regclass::oid AS log");
        apply("014-review-relations");
        assertThat(jdbc.queryForMap("SELECT 'review_schedules'::regclass::oid AS schedule, "
                + "'review_logs'::regclass::oid AS log")).isEqualTo(ids);
        assertThat(jdbc.queryForMap("SELECT * FROM review_schedules")).isEqualTo(checkpoint);
        assertThat(jdbc.queryForMap("SELECT * FROM review_logs")).containsAllEntriesOf(before)
                .containsEntry("client_ms", null).containsEntry("elapsed_ms", null).containsEntry("quality", null)
                .containsEntry("preference_version", null);
        for (String right : java.util.List.of("UPDATE", "DELETE", "INSERT", "SELECT")) {
            assertThat(jdbc.queryForObject("SELECT has_table_privilege('planning_test_runtime','planning_history',?)",
                    Boolean.class, right)).isEqualTo(right.equals("INSERT") || right.equals("SELECT"));
        }
    }
}

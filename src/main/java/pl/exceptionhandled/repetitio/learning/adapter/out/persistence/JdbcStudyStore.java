package pl.exceptionhandled.repetitio.learning.adapter.out.persistence;

import java.sql.Timestamp;
import tools.jackson.databind.ObjectMapper;
import pl.exceptionhandled.repetitio.learning.application.port.in.SelectedStudy.Selection;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Collections;
import java.util.Set;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.jdbc.UncategorizedSQLException;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import pl.exceptionhandled.repetitio.learning.application.port.out.StudyStore;
import pl.exceptionhandled.repetitio.learning.domain.Schedulers.Settings;
import pl.exceptionhandled.repetitio.learning.domain.Study.Candidate;
import pl.exceptionhandled.repetitio.learning.domain.Study.Item;
import pl.exceptionhandled.repetitio.learning.domain.Study.Kind;
import pl.exceptionhandled.repetitio.learning.domain.Study.Opening;
import pl.exceptionhandled.repetitio.learning.domain.Study.Run;
import pl.exceptionhandled.repetitio.learning.domain.Study.Session;

@Repository
public class JdbcStudyStore implements StudyStore {
    private final JdbcTemplate jdbc;

    private final ObjectMapper mapper;

    public JdbcStudyStore(JdbcTemplate jdbc, ObjectMapper mapper) {
        this.mapper = mapper;
        this.jdbc = jdbc;
    }

    @Override public List<Candidate> queue(UUID user, UUID deck, Instant now, int limit) {
        return jdbc.query("""
                WITH due AS MATERIALIZED (
                    SELECT p.card_id AS id, f.version, p.sequence, p.due_at, NULL::timestamptz AS created_at
                    FROM learning_progress p JOIN flashcards f ON f.id=p.card_id AND f.deck_id=p.deck_id
                    WHERE p.deck_id=? AND p.due_at<=?
                    ORDER BY p.due_at, p.card_id LIMIT ?
                ), unseen AS (
                    SELECT f.id, f.version, NULL::bigint, NULL::timestamptz, f.created_at
                    FROM flashcards f
                    WHERE f.deck_id=? AND NOT EXISTS (
                        SELECT 1 FROM learning_progress p WHERE p.deck_id=f.deck_id AND p.card_id=f.id
                    )
                    ORDER BY f.created_at, f.id LIMIT (? - (SELECT count(*) FROM due))
                )
                SELECT q.id, q.version, q.sequence, q.due_at
                FROM (SELECT * FROM due UNION ALL SELECT * FROM unseen) q
                WHERE EXISTS (SELECT 1 FROM decks d JOIN subjects s ON s.id=d.subject_id WHERE d.id=? AND s.user_id=?)
                ORDER BY q.due_at NULLS LAST, q.created_at, q.id
                """, (rs, i) -> {
            Timestamp due = rs.getTimestamp("due_at");
            return new Candidate(rs.getObject("id", UUID.class), rs.getLong("version"), rs.getLong("sequence"),
                    due == null ? Kind.NEW : Kind.DUE, due == null ? null : due.toInstant());
        }, deck, Timestamp.from(now), limit, deck, limit, deck, user);
    }

    @Override public Optional<Session> find(Run run) {
        return jdbc.query("SELECT * FROM study_sessions WHERE deck_id=? AND id=?", (rs, i) -> {
            Timestamp completed = rs.getTimestamp("completed_at");
            return new Session(new Opening(run.sessionId(), rs.getInt("initial_limit"), rs.getInt("initial_count"),
                    rs.getLong("settings_version"), rs.getTimestamp("opened_at").toInstant(),
                    rs.getTimestamp("expires_at").toInstant()), completed == null ? null : completed.toInstant());
        }, run.deckId(), run.sessionId()).stream().findFirst();
    }

    @Override public void open(Run run, Opening opening, Settings settings) {
        jdbc.update("""
                INSERT INTO study_sessions(deck_id,id,settings_version,algorithm,revision,retention,
                    initial_limit,initial_count,opened_at,expires_at) VALUES (?,?,?,?,?,?,?,?,?,?)
                """, run.deckId(), run.sessionId(), settings.version(), settings.algorithm(),
                settings.implementationVersion(), settings.retention(), opening.limit(), opening.initialCount(),
                Timestamp.from(opening.openedAt()), Timestamp.from(opening.expiresAt()));
    }

    @Override public boolean lockSelection(UUID user, UUID deck, List<Candidate> cards) {
        // The deck lock protects progress. Authoring can independently update or delete live cards.
        String placeholders = String.join(",", Collections.nCopies(cards.size(), "?"));
        var arguments = new java.util.ArrayList<UUID>();
        arguments.add(user);
        arguments.add(deck);
        cards.forEach(card -> arguments.add(card.flashcardId()));
        try {
            var current = jdbc.query("""
                    SELECT f.id,f.version,p.sequence,p.due_at
                    FROM flashcards f JOIN subjects s ON s.id=f.subject_id
                    LEFT JOIN learning_progress p ON p.card_id=f.id AND p.deck_id=f.deck_id
                    WHERE s.user_id=? AND f.deck_id=? AND f.id IN (%s)
                    ORDER BY f.id FOR SHARE OF f NOWAIT
                    """.formatted(placeholders), (rs, i) -> {
                Timestamp due = rs.getTimestamp("due_at");
                return new Candidate(rs.getObject("id", UUID.class), rs.getLong("version"), rs.getLong("sequence"),
                        due == null ? Kind.NEW : Kind.DUE, due == null ? null : due.toInstant());
            }, arguments.toArray());
            return current.size() == cards.size() && Set.copyOf(current).equals(Set.copyOf(cards));
        } catch (UncategorizedSQLException ex) {
            if ("55P03".equals(ex.getSQLException().getSQLState())) {
                throw new CannotAcquireLockException("Selected cards busy", ex);
            }
            throw ex;
        }
    }

    @Override public String revision(Run run) {
        return jdbc.queryForObject("SELECT plan_revision FROM study_sessions WHERE deck_id=? AND id=?",
                String.class, run.deckId(), run.sessionId());
    }

    @Override public void bind(Run run, Selection selection) {
        jdbc.update("UPDATE study_sessions SET plan_revision=?, selection=?::jsonb WHERE deck_id=? AND id=?",
                selection.revision(), mapper.writeValueAsString(selection), run.deckId(), run.sessionId());
    }

    @Override public void append(Run run, Item item, int position, UUID predecessor) {
        jdbc.update("""
                INSERT INTO study_items(deck_id,session_id,id,attempt_id,card_id,position,kind,occurrence,
                    eligible_at,card_version,progress_version,predecessor) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)
                """, run.deckId(), run.sessionId(), item.itemId(), item.attemptId(), item.flashcardId(), position,
                item.kind().name(), item.occurrence(), Timestamp.from(item.eligibleAt()), item.cardVersion(),
                item.progressVersion(), predecessor);
    }

    @Override public Item head(Run run) {
        return jdbc.query("""
                SELECT * FROM study_items WHERE deck_id=? AND session_id=? AND NOT consumed ORDER BY position LIMIT 1
                """, (rs, i) -> new Item(rs.getObject("id", UUID.class), rs.getObject("attempt_id", UUID.class),
                rs.getObject("card_id", UUID.class), rs.getLong("card_version"), rs.getLong("progress_version"),
                Kind.valueOf(rs.getString("kind")), rs.getInt("occurrence"), rs.getTimestamp("eligible_at").toInstant()),
                run.deckId(), run.sessionId()).stream().findFirst().orElse(null);
    }

    @Override public Counts counts(Run run) {
        return jdbc.queryForObject("""
                SELECT count(*), count(*) FILTER (WHERE consumed), bool_or(exhausted)
                FROM study_items WHERE deck_id=? AND session_id=?
                """, (rs, i) -> new Counts(rs.getInt(1), rs.getInt(2), rs.getBoolean(3)), run.deckId(), run.sessionId());
    }

    @Override public void complete(Run run, Instant now) {
        jdbc.update("UPDATE study_sessions SET completed_at=? WHERE deck_id=? AND id=? AND completed_at IS NULL",
                Timestamp.from(now), run.deckId(), run.sessionId());
    }

    @Override public long sequence(UUID deck, UUID card) {
        return jdbc.queryForObject("""
                SELECT coalesce((SELECT sequence FROM learning_progress WHERE deck_id=? AND card_id=?),0)
                """, Long.class, deck, card);
    }
}

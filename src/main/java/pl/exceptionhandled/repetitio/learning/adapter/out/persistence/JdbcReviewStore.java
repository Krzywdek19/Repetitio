package pl.exceptionhandled.repetitio.learning.adapter.out.persistence;

import java.sql.Timestamp;
import java.time.Instant;
import pl.exceptionhandled.repetitio.learning.domain.Timing;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import pl.exceptionhandled.repetitio.learning.application.port.out.ReviewStore;
import pl.exceptionhandled.repetitio.learning.domain.Fsrs6;
import pl.exceptionhandled.repetitio.learning.domain.Progress;
import pl.exceptionhandled.repetitio.learning.domain.Rating;
import pl.exceptionhandled.repetitio.learning.domain.Review;
import pl.exceptionhandled.repetitio.learning.domain.Schedulers;
import pl.exceptionhandled.repetitio.learning.domain.Sm2;
import pl.exceptionhandled.repetitio.learning.domain.Study.Kind;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;
import tools.jackson.databind.ObjectMapper;

@Repository
public class JdbcReviewStore implements ReviewStore {
    static final RowMapper<Review> RECEIPT = (rs, i) -> new Review(
            rs.getObject("deck_id", UUID.class), rs.getObject("session_id", UUID.class),
            rs.getObject("item_id", UUID.class), rs.getObject("attempt_id", UUID.class),
            rs.getObject("card_id", UUID.class), rs.getLong("card_version"), rs.getLong("sequence"),
            Kind.valueOf(rs.getString("kind")), Rating.valueOf(rs.getString("rating")),
            rs.getTimestamp("reviewed_at").toInstant(), rs.getTimestamp("due_at").toInstant(),
            rs.getString("algorithm"), rs.getString("revision"), rs.getDouble("retention"),
            rs.getLong("settings_version"), rs.getString("policy"), rs.getString("sm2_revision"),
            rs.getString("fsrs_revision"), rs.getBoolean("sm2_applied"), rs.getObject("successor_id", UUID.class),
            rs.getString("timing_policy") == null ? null : new Timing(rs.getObject("client_ms", Long.class),
                    rs.getObject("elapsed_ms", Long.class), Timing.Quality.valueOf(rs.getString("quality")),
                    rs.getString("timing_policy")));

    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;

    public JdbcReviewStore(JdbcTemplate jdbc, ObjectMapper mapper) {
        this.jdbc = jdbc;
        this.mapper = mapper;
    }

    @Override public Optional<Review> replay(Review.Command command) {
        var matches = jdbc.query("""
                SELECT * FROM accepted_reviews WHERE deck_id=? AND (retry_key=? OR attempt_id=?)
                """, (rs, i) -> {
            Review receipt = RECEIPT.mapRow(rs, i);
            if (!command.retryKey().equals(rs.getObject("retry_key", UUID.class)) || !receipt.matches(command)) {
                throw DomainException.conflict();
            }
            return receipt;
        }, command.run().deckId(), command.retryKey(), command.attemptId());
        return matches.stream().findFirst();
    }

    @Override public Instant start(UUID deck, UUID attempt, Instant now) {
        jdbc.update("""
                UPDATE study_items SET started_at=? WHERE deck_id=? AND attempt_id=? AND started_at IS NULL
                """, Timestamp.from(now), deck, attempt);
        return started(deck, attempt);
    }

    @Override public Instant started(UUID deck, UUID attempt) {
        Timestamp value = jdbc.queryForObject("SELECT started_at FROM study_items WHERE deck_id=? AND attempt_id=?",
                Timestamp.class, deck, attempt);
        return value == null ? null : value.toInstant();
    }

    @Override public Progress load(UUID deck, UUID card) {
        return jdbc.query("""
                SELECT * FROM learning_progress WHERE deck_id=? AND card_id=? FOR UPDATE
                """, (rs, i) -> {
            if (rs.getInt("state_schema") != 1
                    || !Schedulers.SM2.implementationVersion().equals(rs.getString("sm2_revision"))
                    || !Schedulers.FSRS.implementationVersion().equals(rs.getString("fsrs_revision"))) {
                throw DomainException.conflict();
            }
            return new Progress(rs.getLong("sequence"), rs.getTimestamp("reviewed_at").toInstant(),
                    rs.getTimestamp("due_at").toInstant(), mapper.readValue(rs.getString("sm2"), Sm2.class),
                    rs.getTimestamp("sm2_anchor").toInstant(), mapper.readValue(rs.getString("fsrs"), Fsrs6.class));
        }, deck, card).stream().findFirst().orElse(null);
    }

    @Override public void record(Review r, UUID retryKey) {
        jdbc.update("""
                INSERT INTO accepted_reviews(deck_id,session_id,item_id,attempt_id,retry_key,card_id,card_version,
                    sequence,rating,kind,reviewed_at,due_at,settings_version,algorithm,revision,retention,
                    policy,sm2_revision,fsrs_revision,sm2_applied,successor_id,client_ms,elapsed_ms,quality,timing_policy)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                """, r.deckId(), r.sessionId(), r.itemId(), r.attemptId(), retryKey, r.flashcardId(), r.cardVersion(),
                r.sequence(), r.rating().name(), r.kind().name(), Timestamp.from(r.reviewedAt()),
                Timestamp.from(r.baselineDueAt()), r.settingsVersion(), r.algorithm(), r.implementationVersion(),
                r.fsrsRetention(), r.policy(), r.sm2Revision(), r.fsrsRevision(), r.sm2Applied(), r.successorId(),
                r.timing().clientMillis(), r.timing().elapsedMillis(), r.timing().quality().name(), r.timing().revision());
    }

    @Override public void project(UUID deck, UUID card, Progress p) {
        int count = jdbc.update("""
                INSERT INTO learning_progress(deck_id,card_id,sequence,reviewed_at,due_at,sm2_anchor,state_schema,
                    sm2_revision,fsrs_revision,sm2,fsrs) VALUES (?,?,?,?,?,?,1,?,?,?::jsonb,?::jsonb)
                ON CONFLICT (deck_id,card_id) DO UPDATE SET sequence=excluded.sequence, reviewed_at=excluded.reviewed_at,
                    due_at=excluded.due_at, sm2_anchor=excluded.sm2_anchor, sm2=excluded.sm2, fsrs=excluded.fsrs
                WHERE learning_progress.sequence=excluded.sequence-1
                """, deck, card, p.sequence(), Timestamp.from(p.reviewedAt()), Timestamp.from(p.dueAt()),
                Timestamp.from(p.sm2Anchor()), Schedulers.SM2.implementationVersion(), Schedulers.FSRS.implementationVersion(),
                mapper.writeValueAsString(p.sm2()), mapper.writeValueAsString(p.fsrs()));
        if (count != 1) { throw DomainException.conflict(); }
    }

    @Override public void consume(Review r, boolean exhausted) {
        if (jdbc.update("""
                UPDATE study_items SET consumed=true, exhausted=?
                WHERE deck_id=? AND session_id=? AND id=? AND attempt_id=? AND NOT consumed
                """, exhausted, r.deckId(), r.sessionId(), r.itemId(), r.attemptId()) != 1) {
            throw DomainException.conflict();
        }
    }
}

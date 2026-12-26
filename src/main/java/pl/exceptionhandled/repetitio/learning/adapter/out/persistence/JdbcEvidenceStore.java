package pl.exceptionhandled.repetitio.learning.adapter.out.persistence;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import pl.exceptionhandled.repetitio.learning.application.port.in.LearningEvidence.*;
import pl.exceptionhandled.repetitio.learning.application.port.out.EvidenceStore;
import pl.exceptionhandled.repetitio.learning.domain.Fsrs6;
import pl.exceptionhandled.repetitio.learning.domain.Schedulers;
import pl.exceptionhandled.repetitio.learning.domain.Study.Kind;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

@Repository
public class JdbcEvidenceStore implements EvidenceStore {
    private final JdbcTemplate jdbc;

    public JdbcEvidenceStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override public Snapshot read(UUID deck, Instant now, Instant dayStart, Instant horizon, Schedulers.Settings settings) {
        boolean fsrs = settings.algorithm().equals(Schedulers.FSRS.algorithm());
        var cards = jdbc.query("""
                SELECT f.id,f.version,p.sequence,p.reviewed_at,p.due_at,
                       p.sm2->>'easeHundredths' ease,p.fsrs->>'difficulty' difficulty,p.fsrs->>'stability' stability
                FROM flashcards f LEFT JOIN learning_progress p ON p.deck_id=f.deck_id AND p.card_id=f.id
                WHERE f.deck_id=? ORDER BY f.id LIMIT 50001
                """, (rs, i) -> {
            var id = rs.getObject("id", UUID.class);
            long version = rs.getLong("version");
            long sequence = rs.getLong("sequence");
            if (sequence == 0) return new Memory(id, version, 0, null, null, null, null, null);
            Instant at = rs.getTimestamp("reviewed_at").toInstant();
            Instant due = rs.getTimestamp("due_at").toInstant();
            if (!fsrs) return new Memory(id, version, sequence, at, due, rs.getInt("ease"), null, null);
            var memory = new Fsrs6(rs.getDouble("difficulty"), rs.getDouble("stability"));
            double days = Math.max(0, Duration.between(at, horizon).toDays());
            return new Memory(id, version, sequence, at, due, null, memory.difficulty(), memory.retrievability(days));
        }, deck);
        if (cards.size() > 50000) throw new DomainException(DomainException.Kind.INVALID, "Planning supports 50000 cards.");
        var samples = new ArrayList<Observation>();
        for (Kind kind : Kind.values()) {
            samples.addAll(jdbc.query("""
                    SELECT reviewed_at,client_ms FROM accepted_reviews
                    WHERE deck_id=? AND kind=? AND quality='PLAUSIBLE' AND reviewed_at<=?
                    ORDER BY reviewed_at DESC, attempt_id LIMIT 64
                    """, (rs, i) -> new Observation(kind.name(), rs.getTimestamp(1).toInstant(), rs.getLong(2)),
                    deck, kind.name(), Timestamp.from(now)).reversed());
        }
        Today today = jdbc.queryForObject("""
                SELECT coalesce(sum(client_ms) FILTER(WHERE quality='PLAUSIBLE'),0) spent,
                       count(*) FILTER(WHERE quality IS DISTINCT FROM 'PLAUSIBLE') missing,
                       (SELECT max(reviewed_at) FROM accepted_reviews WHERE deck_id=?) last_at,
                       (SELECT kind FROM accepted_reviews WHERE deck_id=? AND kind<>'PRACTICE'
                        ORDER BY reviewed_at DESC,attempt_id LIMIT 1) last_kind
                FROM accepted_reviews WHERE deck_id=? AND reviewed_at>=? AND reviewed_at<=?
                """, (rs, i) -> new Today(rs.getLong(1), rs.getLong(2),
                        rs.getTimestamp(3) == null ? null : rs.getTimestamp(3).toInstant(), rs.getString(4)),
                deck, deck, deck, Timestamp.from(dayStart), Timestamp.from(now));
        var practice = jdbc.query("""
                SELECT i.session_id,i.card_id,i.eligible_at FROM study_sessions s
                JOIN study_items i ON s.deck_id=i.deck_id AND s.id=i.session_id
                JOIN flashcards f ON f.deck_id=i.deck_id AND f.id=i.card_id AND f.version=i.card_version
                JOIN learning_progress p ON p.deck_id=i.deck_id AND p.card_id=i.card_id AND p.sequence=i.progress_version
                WHERE s.deck_id=? AND s.completed_at IS NULL AND s.expires_at>? AND s.settings_version=?
                  AND i.kind='PRACTICE' AND NOT i.consumed
                ORDER BY i.eligible_at,i.attempt_id LIMIT 50001
                """, (rs, i) -> new Practice(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class),
                        rs.getTimestamp(3).toInstant()), deck, Timestamp.from(now), settings.version());
        return new Snapshot(settings.algorithm(), settings.version(), cards, samples, today, practice);
    }
}

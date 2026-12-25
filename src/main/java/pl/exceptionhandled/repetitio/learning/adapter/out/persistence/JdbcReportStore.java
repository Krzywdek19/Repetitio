package pl.exceptionhandled.repetitio.learning.adapter.out.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import pl.exceptionhandled.repetitio.learning.application.port.out.ReportStore;
import pl.exceptionhandled.repetitio.learning.domain.LearningStatistics;
import pl.exceptionhandled.repetitio.learning.domain.LearningStatistics.Outcomes;
import pl.exceptionhandled.repetitio.learning.domain.Review;
import pl.exceptionhandled.repetitio.shared.application.PageQuery;
import pl.exceptionhandled.repetitio.shared.application.PageResult;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

@Repository
public class JdbcReportStore implements ReportStore {
    private final JdbcTemplate jdbc;

    public JdbcReportStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override public PageResult<Review> history(UUID deck, UUID card, UUID session, PageQuery page) {
        if (session != null && !jdbc.queryForObject("""
                SELECT EXISTS(SELECT 1 FROM study_sessions WHERE deck_id=? AND id=?)
                """, Boolean.class, deck, session)) {
            throw DomainException.notFound();
        }
        if (card != null && !jdbc.queryForObject("""
                SELECT EXISTS(SELECT 1 FROM flashcards WHERE deck_id=? AND id=?)
                    OR EXISTS(SELECT 1 FROM accepted_reviews WHERE deck_id=? AND card_id=?)
                """, Boolean.class, deck, card, deck, card)) {
            throw DomainException.notFound();
        }
        String filter = """
                FROM accepted_reviews WHERE deck_id=? AND (?::uuid IS NULL OR card_id=?)
                    AND (?::uuid IS NULL OR session_id=?)
                """;
        var items = jdbc.query("SELECT * " + filter + " ORDER BY reviewed_at DESC, sequence DESC, attempt_id LIMIT ? OFFSET ?",
                JdbcReviewStore.RECEIPT, deck, card, card, session, session, page.size(), page.page() * page.size());
        long count = jdbc.queryForObject("SELECT count(*) " + filter, Long.class, deck, card, card, session, session);
        return new PageResult<>(items, page.page(), page.size(), count);
    }

    @Override public LearningStatistics statistics(UUID deck, Instant now) {
        return jdbc.queryForObject("""
                WITH live AS (
                    SELECT count(*) FILTER (WHERE p.sequence IS NULL) unseen, count(p.sequence) introduced,
                        count(*) FILTER (WHERE p.due_at<=?) due
                    FROM flashcards f LEFT JOIN learning_progress p ON p.card_id=f.id AND p.deck_id=f.deck_id
                    WHERE f.deck_id=?
                ), history AS (
                    SELECT count(DISTINCT card_id) cards, count(DISTINCT (reviewed_at AT TIME ZONE 'UTC')::date) days,
                        count(*) FILTER (WHERE kind<>'PRACTICE' AND rating='AGAIN'),
                        count(*) FILTER (WHERE kind<>'PRACTICE' AND rating='HARD'),
                        count(*) FILTER (WHERE kind<>'PRACTICE' AND rating='GOOD'),
                        count(*) FILTER (WHERE kind<>'PRACTICE' AND rating='EASY'),
                        count(*) FILTER (WHERE kind='PRACTICE' AND rating='AGAIN'),
                        count(*) FILTER (WHERE kind='PRACTICE' AND rating='HARD'),
                        count(*) FILTER (WHERE kind='PRACTICE' AND rating='GOOD'),
                        count(*) FILTER (WHERE kind='PRACTICE' AND rating='EASY')
                    FROM accepted_reviews WHERE deck_id=?
                )
                SELECT * FROM live CROSS JOIN history
                """, (rs, i) -> {
            var first = outcomes(rs, 6);
            var practice = outcomes(rs, 10);
            long introduced = rs.getLong("introduced");
            long due = rs.getLong("due");
            return new LearningStatistics(now, "ALL_TIME", "UTC", rs.getLong("unseen"), introduced, due,
                    introduced - due, rs.getLong("cards"), rs.getLong("days"), null,
                    first.plus(practice), first, practice);
        }, Timestamp.from(now), deck, deck);
    }

    private Outcomes outcomes(ResultSet row, int start) throws SQLException {
        return new Outcomes(row.getLong(start), row.getLong(start + 1), row.getLong(start + 2), row.getLong(start + 3));
    }
}

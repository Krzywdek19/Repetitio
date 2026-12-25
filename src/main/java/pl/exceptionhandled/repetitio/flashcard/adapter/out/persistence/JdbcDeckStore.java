package pl.exceptionhandled.repetitio.flashcard.adapter.out.persistence;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.jdbc.UncategorizedSQLException;
import pl.exceptionhandled.repetitio.flashcard.application.port.in.DeckAccess.Content;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import pl.exceptionhandled.repetitio.flashcard.application.port.out.DeckStore;
import pl.exceptionhandled.repetitio.flashcard.domain.Deck;
import pl.exceptionhandled.repetitio.shared.application.PageQuery;
import pl.exceptionhandled.repetitio.shared.application.PageResult;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

@Repository
public class JdbcDeckStore implements DeckStore {
    private static final String OWNED = " FROM decks d JOIN subjects s ON s.id=d.subject_id WHERE s.user_id=? ";
    private static final RowMapper<Deck> ROW = (rs, i) -> new Deck(rs.getObject("id", UUID.class),
            rs.getObject("subject_id", UUID.class), rs.getString("name"), rs.getBoolean("is_default"),
            rs.getLong("version"));
    private final JdbcTemplate jdbc;

    public JdbcDeckStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override public Deck owned(UUID id, UUID owner, boolean lock) {
        if (lock) {
            // Cover all subsequent locks in this transaction even without pool-level timeouts.
            jdbc.execute("SET LOCAL lock_timeout = '3s'");
        }
        return translateLockFailure(() -> jdbc.query("SELECT d.*" + OWNED + "AND d.id=?" + (lock ? " FOR UPDATE OF d" : ""), ROW, owner, id)
                .stream().findFirst().orElseThrow(DomainException::notFound));
    }

    @Override public UUID defaultId(UUID subject, UUID owner) {
        return jdbc.query("SELECT d.*" + OWNED + "AND d.subject_id=? AND d.is_default", ROW, owner, subject)
                .stream().findFirst().orElseThrow(DomainException::notFound).id();
    }

    @Override public PageResult<Deck> list(UUID subject, UUID owner, PageQuery page) {
        String filter = OWNED + "AND d.subject_id=?";
        var items = jdbc.query("SELECT d.*" + filter + " ORDER BY d.id LIMIT ? OFFSET ?", ROW,
                owner, subject, page.size(), page.page() * page.size());
        return new PageResult<>(items, page.page(), page.size(),
                jdbc.queryForObject("SELECT count(*)" + filter, Long.class, owner, subject));
    }

    @Override public void insert(Deck deck) {
        jdbc.update("INSERT INTO decks(id, subject_id, name) VALUES (?,?,?)", deck.id(), deck.subjectId(), deck.name());
    }

    @Override public void update(Deck deck) {
        if (jdbc.update("UPDATE decks SET name=?, version=version+1 WHERE id=? AND version=?",
                deck.name(), deck.id(), deck.version() - 1) != 1) {
            throw DomainException.conflict();
        }
    }

    @Override public void delete(Deck deck) {
        jdbc.update("DELETE FROM decks WHERE id=? AND NOT is_default", deck.id());
    }

    @Override public Optional<Content> content(UUID deckId, UUID userId, UUID cardId, long version, boolean lock) {
        String sql = """
                SELECT f.question, f.answer FROM flashcards f JOIN subjects s ON s.id=f.subject_id
                WHERE f.id=? AND f.deck_id=? AND f.version=? AND s.user_id=?
                """;
        return translateLockFailure(() -> jdbc.query(sql + (lock ? " FOR UPDATE OF f" : ""),
                (rs, i) -> new Content(rs.getString(1), rs.getString(2)), cardId, deckId, version, userId)
                .stream().findFirst());
    }

    private static <T> T translateLockFailure(Supplier<T> lookup) {
        try {
            return lookup.get();
        } catch (UncategorizedSQLException ex) {
            if ("55P03".equals(ex.getSQLException().getSQLState())) {
                throw new CannotAcquireLockException("Learning resource busy", ex);
            }
            throw ex;
        }
    }
}

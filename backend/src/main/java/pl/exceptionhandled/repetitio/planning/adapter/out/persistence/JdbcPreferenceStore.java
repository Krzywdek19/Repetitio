package pl.exceptionhandled.repetitio.planning.adapter.out.persistence;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import pl.exceptionhandled.repetitio.planning.application.port.out.PreferenceStore;
import pl.exceptionhandled.repetitio.planning.domain.Preferences;
import pl.exceptionhandled.repetitio.planning.domain.Preferences.Action;
import pl.exceptionhandled.repetitio.planning.domain.Preferences.After;
import pl.exceptionhandled.repetitio.planning.domain.Preferences.Goal;
import pl.exceptionhandled.repetitio.planning.domain.Preferences.Target;

@Repository
public class JdbcPreferenceStore implements PreferenceStore {
    private final JdbcTemplate jdbc;

    public JdbcPreferenceStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override public Preferences latest(UUID deck) {
        return history(deck, Long.MAX_VALUE, 1).stream().findFirst().orElseGet(Preferences::initial);
    }

    @Override public List<Preferences> history(UUID deck, long before, int limit) {
        return jdbc.query("""
                SELECT * FROM planning_history WHERE deck_id=? AND version<? ORDER BY version DESC LIMIT ?
                """, (rs, row) -> {
            UUID id = rs.getObject("goal_id", UUID.class);
            UUID nextId = rs.getObject("next_id", UUID.class);
            Target next = nextId == null ? null : new Target(nextId, rs.getObject("next_date", LocalDate.class),
                    rs.getTimestamp("next_cutoff").toInstant());
            Goal goal = id == null ? null : new Goal(new Target(id, rs.getObject("target_date", LocalDate.class),
                    rs.getTimestamp("cutoff").toInstant()), After.valueOf(rs.getString("after_policy")), next);
            return new Preferences(rs.getLong("version"), rs.getTimestamp("effective_at").toInstant(),
                    Action.valueOf(rs.getString("action")), rs.getString("zone"),
                    rs.getObject("daily_seconds", Integer.class), rs.getBoolean("paused"), goal);
        }, deck, before, limit);
    }

    @Override public void append(UUID deck, Preferences state) {
        Goal goal = state.goal();
        Target next = goal == null ? null : goal.next();
        jdbc.update("""
                INSERT INTO planning_history(deck_id,version,effective_at,action,zone,daily_seconds,paused,
                  goal_id,target_date,cutoff,after_policy,next_id,next_date,next_cutoff)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                """, deck, state.version(), Timestamp.from(state.effectiveAt()), state.action().name(),
                state.zone(), state.dailySeconds(), state.paused(), goal == null ? null : goal.target().id(),
                goal == null ? null : goal.target().date(), goal == null ? null : Timestamp.from(goal.target().cutoff()),
                goal == null ? null : goal.after().name(), next == null ? null : next.id(),
                next == null ? null : next.date(), next == null ? null : Timestamp.from(next.cutoff()));
    }
}

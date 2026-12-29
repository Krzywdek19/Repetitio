package pl.exceptionhandled.repetitio.learning.adapter.out.persistence;

import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import pl.exceptionhandled.repetitio.learning.application.port.out.SettingsStore;
import pl.exceptionhandled.repetitio.learning.domain.Schedulers.Settings;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

@Repository
public class JdbcSettingsStore implements SettingsStore {
    private final JdbcTemplate jdbc;

    public JdbcSettingsStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override public Settings current(UUID deck) {
        return jdbc.query("SELECT * FROM learning_settings WHERE deck_id=?", (rs, i) -> {
            var target = rs.getBigDecimal("retention");
            return new Settings(rs.getString("algorithm"), rs.getString("revision"),
                    target == null ? Map.of() : Map.of("desiredRetention", target), rs.getLong("version"));
        }, deck).stream().findFirst().orElseGet(Settings::defaults);
    }

    @Override public void save(UUID deck, Settings settings) {
        int count = jdbc.update("""
                INSERT INTO learning_settings(deck_id, algorithm, revision, retention, version) VALUES (?,?,?,?,?)
                ON CONFLICT (deck_id) DO UPDATE SET algorithm=excluded.algorithm, revision=excluded.revision,
                    retention=excluded.retention, version=excluded.version
                WHERE learning_settings.version=excluded.version-1
                """, deck, settings.algorithm(), settings.implementationVersion(),
                settings.parameters().get("desiredRetention"), settings.version());
        if (count != 1) {
            throw DomainException.conflict();
        }
    }
}

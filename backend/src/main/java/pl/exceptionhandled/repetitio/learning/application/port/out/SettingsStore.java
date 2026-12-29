package pl.exceptionhandled.repetitio.learning.application.port.out;

import java.util.UUID;
import pl.exceptionhandled.repetitio.learning.domain.Schedulers.Settings;

public interface SettingsStore {
    Settings current(UUID deck);
    void save(UUID deck, Settings settings);
}

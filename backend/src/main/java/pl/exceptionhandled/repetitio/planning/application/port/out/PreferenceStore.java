package pl.exceptionhandled.repetitio.planning.application.port.out;

import java.util.List;
import java.util.UUID;
import pl.exceptionhandled.repetitio.planning.domain.Preferences;

public interface PreferenceStore {
    Preferences latest(UUID deck);
    List<Preferences> history(UUID deck, long before, int limit);
    void append(UUID deck, Preferences state);
}

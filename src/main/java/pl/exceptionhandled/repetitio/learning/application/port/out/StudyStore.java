package pl.exceptionhandled.repetitio.learning.application.port.out;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import pl.exceptionhandled.repetitio.learning.domain.Schedulers.Settings;
import pl.exceptionhandled.repetitio.learning.domain.Study.Candidate;
import pl.exceptionhandled.repetitio.learning.domain.Study.Item;
import pl.exceptionhandled.repetitio.learning.domain.Study.Opening;
import pl.exceptionhandled.repetitio.learning.domain.Study.Run;
import pl.exceptionhandled.repetitio.learning.domain.Study.Session;

public interface StudyStore {
    List<Candidate> queue(UUID user, UUID deck, Instant now, int limit);
    Optional<Session> find(Run run);
    void open(Run run, Opening opening, Settings settings);
    boolean lockSelection(UUID user, UUID deck, List<Candidate> cards);
    String revision(Run run);
    void bind(Run run, pl.exceptionhandled.repetitio.learning.application.port.in.SelectedStudy.Selection selection);
    void append(Run run, Item item, int position, UUID predecessor);
    Item head(Run run);
    Counts counts(Run run);
    void complete(Run run, Instant now);
    long sequence(UUID deck, UUID card);

    record Counts(int total, int accepted, boolean exhausted) { }
}

package pl.exceptionhandled.repetitio.planning.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import pl.exceptionhandled.repetitio.planning.domain.Preferences.Action;
import pl.exceptionhandled.repetitio.planning.domain.Preferences.After;
import pl.exceptionhandled.repetitio.planning.domain.Preferences.Change;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

import static org.assertj.core.api.Assertions.*;

class GoalTest {
    private final Instant now = Instant.parse("2026-03-28T00:00:00Z");
    private final UUID id = UUID.randomUUID();

    private Preferences settings(String zone, Instant at) {
        return Preferences.initial().change(new Change(Action.SETTINGS, null, null, null, null, zone, 120, true),
                at, id, id);
    }

    private Change create(String date) {
        return new Change(Action.CREATE, null, LocalDate.parse(date), After.CONTINUE, null, null, null, null);
    }

    @Test void localDatesUseCalendarBoundariesAndEffectiveRevisions() {
        var base = settings("Europe/Warsaw", now);
        var spring = base.change(create("2026-03-29"), now, id, id);
        var cutoff = Instant.parse("2026-03-29T22:00:00Z");
        assertThat(spring.goal().target().cutoff()).isEqualTo(cutoff);
        assertThat(spring.current(cutoff.minusNanos(1))).isEqualTo(spring);
        assertThat(spring.current(cutoff).goal()).isNull();
        assertThat(spring.current(cutoff).paused()).isTrue();
        assertThat(base.change(create("2026-10-25"), now, id, id).goal().target().cutoff())
                .isEqualTo("2026-10-25T23:00:00Z");
    }

    @Test void rejectSkippedPastAndExcessiveDates() {
        var at = Instant.parse("2011-12-29T12:00:00Z");
        for (String date : new String[]{"2011-12-30","2011-12-28","2026-12-30"}) {
            assertThatThrownBy(() -> settings("Pacific/Apia", at).change(create(date), at, id, id))
                    .isInstanceOf(DomainException.class);
        }
        assertThatThrownBy(() -> settings("+03:00", now)).isInstanceOf(DomainException.class);
    }

    @Test void preserveIdentityOnEditAndCloseOnCancel() {
        var old = Preferences.initial().change(create("2026-04-04"), now, id, id);
        var edit = old.change(new Change(Action.EDIT, id, LocalDate.parse("2026-04-05"), After.PAUSE,
                null, null, null, null), now, UUID.randomUUID(), id);
        assertThat(edit.goal().target().id()).isEqualTo(id);
        assertThat(edit.current(edit.goal().target().cutoff()).paused()).isTrue();
        var replacement = edit.change(new Change(Action.REPLACE, id, LocalDate.parse("2026-04-06"),
                After.CONTINUE, null, null, null, null), now, UUID.randomUUID(), id);
        var active = replacement.goal().target().id();
        assertThat(active).isNotEqualTo(id);
        assertThat(replacement.change(new Change(Action.CANCEL, active, null, null, null, null, null, null),
                now, id, id).goal()).isNull();
    }
}

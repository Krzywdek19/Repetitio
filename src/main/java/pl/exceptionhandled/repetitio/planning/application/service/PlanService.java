package pl.exceptionhandled.repetitio.planning.application.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import pl.exceptionhandled.repetitio.flashcard.application.port.in.DeckAccess;
import pl.exceptionhandled.repetitio.learning.application.port.in.LearningEvidence;
import pl.exceptionhandled.repetitio.learning.application.port.in.LearningEvidence.Memory;
import pl.exceptionhandled.repetitio.learning.application.port.in.SelectedStudy;
import pl.exceptionhandled.repetitio.learning.application.port.in.SelectedStudy.Selection;
import pl.exceptionhandled.repetitio.learning.application.port.in.SelectedStudy.Slot;
import pl.exceptionhandled.repetitio.planning.application.port.out.PreferenceStore;
import pl.exceptionhandled.repetitio.planning.domain.Pace;
import pl.exceptionhandled.repetitio.planning.domain.Pace.Type;
import pl.exceptionhandled.repetitio.planning.domain.Plan;
import pl.exceptionhandled.repetitio.planning.domain.Planner;

@Service
public class PlanService {
    private final DeckAccess decks;
    private final PreferenceStore preferences;
    private final LearningEvidence evidence;
    private final SelectedStudy sessions;
    private final Clock clock;

    public PlanService(DeckAccess decks, PreferenceStore preferences, LearningEvidence evidence,
                       SelectedStudy sessions, Clock clock) {
        this.decks = decks;
        this.preferences = preferences;
        this.evidence = evidence;
        this.sessions = sessions;
        this.clock = clock;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Plan get(UUID user, UUID deck) {
        decks.requireOwned(deck, user);
        return compute(user, deck, clock.instant().truncatedTo(ChronoUnit.MICROS));
    }

    public SelectedStudy.Receipt open(UUID user, UUID deck, UUID session, String revision) {
        return sessions.openSelected(user, deck, session, revision, now -> {
            Plan plan = compute(user, deck, now);
            return new Selection(plan.revision(), plan.policy(), plan.preferences().version(), plan.settingsVersion(),
                    plan.recommendations().stream().map(t -> new Slot(t.cardId(), t.version(), t.sequence(),
                            t.baselineDueAt(), t.effectiveDueAt(), t.reason())).toList());
        });
    }

    private Plan compute(UUID user, UUID deck, Instant now) {
        var state = preferences.latest(deck).current(now);
        var zone = ZoneId.of(state.zone());
        var date = now.atZone(zone).toLocalDate();
        Instant end = state.goal() == null ? date.plusDays(1).atStartOfDay(zone).toInstant() : state.goal().target().cutoff();
        var data = evidence.read(user, deck, now, date.atStartOfDay(zone).toInstant(), end);
        var estimates = new EnumMap<Type, Pace>(Type.class);
        for (Type type : Type.values()) {
            var samples = data.samples().stream().filter(s -> type.name().equals(s.kind()))
                    .map(s -> new Pace.Sample(s.at(), s.millis())).toList();
            estimates.put(type, Pace.estimate(type, samples, now));
        }
        var cards = data.cards().stream().map(m -> new Plan.Card(m.id(), m.version(), m.sequence(),
                m.reviewed(), m.due(), weakness(m))).toList();
        var practice = data.practice().stream().map(p ->
                new Plan.Practice(p.sessionId(), p.cardId(), p.eligibleAt())).toList();
        var today = data.today();
        var last = today.lastKind() == null ? null : Type.valueOf(today.lastKind());
        var hash = digest();
        update(hash, Planner.POLICY, deck, state, date, data.version(), data.algorithm(), estimates, today, practice);
        for (var card : cards) {
            update(hash, card.id(), card.version(), card.sequence(), card.due() == null ? 0 : card.due().compareTo(now) > 0 ? 1 : 2);
        }
        String revision = HexFormat.of().formatHex(hash.digest());
        return Planner.plan(new Plan.Input(now, state, revision, data.algorithm(), data.version(), cards,
                Map.copyOf(estimates), today.spent(), today.missing(), last, today.last(), practice, 50));
    }

    private static double weakness(Memory m) {
        if (m.sequence() == 0) return 0;
        if (m.targetRecall() == null) return Math.clamp((250 - m.easeHundredths()) / 60.0, 0, 1);
        return Math.max(Math.min(1, (1 - m.targetRecall()) * 5), (m.difficulty() - 1) / 9);
    }

    private static MessageDigest digest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private static void update(MessageDigest hash, Object... fields) {
        for (Object field : fields) {
            hash.update(field.toString().getBytes(StandardCharsets.UTF_8));
            hash.update((byte) 0);
        }
    }
}

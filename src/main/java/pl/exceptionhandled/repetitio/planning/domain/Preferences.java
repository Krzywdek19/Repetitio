package pl.exceptionhandled.repetitio.planning.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

public record Preferences(long version, Instant effectiveAt, Action action, String zone, Integer dailySeconds,
                          boolean paused, Goal goal) {
    public enum Action { INITIAL, SETTINGS, CREATE, EDIT, REPLACE, CANCEL, EXPIRE }
    public enum After { CONTINUE, PAUSE, NEXT_GOAL }
    public record Target(UUID id, LocalDate date, Instant cutoff) { }
    public record Goal(Target target, After after, Target next) { }
    public record Change(Action action, UUID goalId, LocalDate date, After after, LocalDate nextDate,
                         String zone, Integer dailySeconds, Boolean paused) { }

    public static Preferences initial() {
        return new Preferences(0, Instant.EPOCH, Action.INITIAL, "UTC", null, false, null);
    }

    public List<Preferences> expired(Instant now) {
        var result = new ArrayList<Preferences>();
        Preferences state = this;
        while (state.goal != null && !now.isBefore(state.goal.target.cutoff)) {
            Goal current = state.goal;
            Goal successor = current.next == null ? null : new Goal(current.next, After.CONTINUE, null);
            state = new Preferences(state.version + 1, current.target.cutoff, Action.EXPIRE, zone, dailySeconds,
                    state.paused || current.after == After.PAUSE, successor);
            result.add(state);
        }
        return List.copyOf(result);
    }

    public Preferences current(Instant now) {
        var transitions = expired(now);
        return transitions.isEmpty() ? this : transitions.getLast();
    }

    private static void require(boolean valid) {
        if (!valid) throw new DomainException(DomainException.Kind.INVALID, "Invalid planning preferences.");
    }

    private static Target target(UUID id, LocalDate date, ZoneId zone, Instant now) {
        LocalDate today = now.atZone(zone).toLocalDate();
        require(date != null && !date.isBefore(today) && !date.isAfter(today.plusDays(366))
                && date.atStartOfDay(zone).toLocalDate().equals(date));
        return new Target(id, date, date.plusDays(1).atStartOfDay(zone).toInstant());
    }

    public Preferences change(Change c, Instant now, UUID newId, UUID nextId) {
        if (now.isBefore(effectiveAt) || !expired(now).isEmpty()) throw DomainException.conflict();
        require(c.action != null && c.action != Action.INITIAL && c.action != Action.EXPIRE);
        if (c.action == Action.SETTINGS) {
            require(c.zone != null && ZoneId.getAvailableZoneIds().contains(c.zone) && c.paused != null
                    && (c.dailySeconds == null || c.dailySeconds > 0 && c.dailySeconds <= 86400)
                    && c.goalId == null && c.date == null && c.after == null && c.nextDate == null);
            Goal revised = goal;
            if (goal != null && !zone.equals(c.zone)) {
                ZoneId region = ZoneId.of(c.zone);
                revised = new Goal(target(goal.target.id, goal.target.date, region, now), goal.after,
                        goal.next == null ? null : target(goal.next.id, goal.next.date, region, now));
            }
            return new Preferences(version + 1, now, c.action, c.zone, c.dailySeconds, c.paused, revised);
        }
        require(c.zone == null && c.dailySeconds == null && c.paused == null);
        if (c.action == Action.CREATE) {
            require(c.goalId == null);
            if (goal != null) throw DomainException.conflict();
        } else if (goal == null || !goal.target.id.equals(c.goalId)) {
            throw DomainException.notFound();
        }
        Goal revised = null;
        if (c.action == Action.CANCEL) {
            require(c.date == null && c.after == null && c.nextDate == null);
        } else {
            require(c.after != null && (c.after == After.NEXT_GOAL) == (c.nextDate != null));
            ZoneId region = ZoneId.of(zone);
            Target primary = target(c.action == Action.EDIT ? c.goalId : newId, c.date, region, now);
            Target next = null;
            if (c.nextDate != null) {
                require(c.nextDate.isAfter(c.date));
                UUID id = c.action == Action.EDIT && goal.next != null ? goal.next.id : nextId;
                next = target(id, c.nextDate, region, now);
            }
            revised = new Goal(primary, c.after, next);
        }
        return new Preferences(version + 1, now, c.action, zone, dailySeconds, paused, revised);
    }
}

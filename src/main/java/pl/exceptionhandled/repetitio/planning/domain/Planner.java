package pl.exceptionhandled.repetitio.planning.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import pl.exceptionhandled.repetitio.planning.domain.Pace.Type;
import pl.exceptionhandled.repetitio.planning.domain.Plan.Card;
import pl.exceptionhandled.repetitio.planning.domain.Plan.Facts;
import pl.exceptionhandled.repetitio.planning.domain.Plan.Forecast;
import pl.exceptionhandled.repetitio.planning.domain.Plan.Input;
import pl.exceptionhandled.repetitio.planning.domain.Plan.Status;
import pl.exceptionhandled.repetitio.planning.domain.Plan.Task;

public final class Planner {
    public static final String POLICY = "hybrid-2";

    private Planner() { }

    public static double sm2Weakness(int easeHundredths) {
        if (easeHundredths < 130) throw new IllegalArgumentException("Invalid ease");
        return Math.clamp((250 - easeHundredths) / 60.0, 0, 1);
    }

    public static double fsrsWeakness(double targetRecall, double difficulty) {
        if (!(targetRecall >= 0 && targetRecall <= 1 && difficulty >= 1 && difficulty <= 10)) {
            throw new IllegalArgumentException("Invalid memory evidence");
        }
        // Anchor at the inclusive 90% boundary. (1 - 0.9) * 5 rounds below 0.5.
        double deficit = targetRecall == 0.90 ? 0.5 : Math.min(1, (1 - targetRecall) * 5);
        return Math.max(deficit, (difficulty - 1) / 9);
    }

    public static Plan plan(Input input) {
        var state = input.preferences();
        var zone = ZoneId.of(state.zone());
        var today = input.now().atZone(zone).toLocalDate();
        var target = state.goal() == null ? null : state.goal().target();
        Instant end = target == null ? today.plusDays(1).atStartOfDay(zone).toInstant() : target.cutoff();
        int days = target == null ? 1 : Math.toIntExact(1 + today.until(target.date(), ChronoUnit.DAYS));
        Instant early = target == null ? null : target.date().minusDays(2).atStartOfDay(zone).toInstant();
        var fresh = new ArrayList<Card>();
        var reviews = new ArrayList<Card>();
        var extra = new ArrayList<Card>();
        var releases = new ArrayList<Release>();
        long review = input.estimates().get(Type.DUE).millis();
        long retry = input.estimates().get(Type.PRACTICE).millis();
        for (var item : input.practice()) {
            if (item.eligibleAt().isAfter(input.now()) && item.eligibleAt().isBefore(end)) {
                releases.add(new Release(item.eligibleAt(), retry));
            }
        }
        int overdue = 0;
        int future = 0;
        for (Card card : input.cards()) {
            if (card.due() == null) {
                fresh.add(card);
            } else if (!card.due().isAfter(input.now())) {
                if (card.due().isBefore(input.now())) overdue++;
                reviews.add(card);
            } else if (card.due().isBefore(end)) {
                future++;
                releases.add(new Release(card.due(), review));
            } else if (early != null && !input.now().isBefore(early)
                    && card.reviewed().isBefore(early) && card.weakness() >= 0.5) {
                extra.add(card);
            }
        }
        fresh.sort(Comparator.comparing(Card::id));
        var weak = Comparator.comparingDouble(Card::weakness).reversed().thenComparing(Card::id);
        reviews.sort(Comparator.comparing(Card::due).thenComparing(weak));
        extra.sort(weak);
        int due = reviews.size();
        reviews.addAll(extra);
        long introduction = input.estimates().get(Type.NEW).millis();
        long practice = retry * input.practice().stream().filter(p -> p.eligibleAt().isBefore(end)).count();
        long newCost = fresh.size() * introduction;
        long reviewCost = (reviews.size() + future) * review;
        var costs = Map.of(Type.NEW, newCost, Type.DUE, reviewCost, Type.PRACTICE, practice);
        long work = newCost + reviewCost + practice;
        long daily = state.dailySeconds() == null ? Long.MAX_VALUE : 1000L * state.dailySeconds();
        long remaining = Math.max(0, daily - input.spentMillis());
        Capacity fit = state.dailySeconds() == null ? null
                : fit(input.now(), today, zone, end, remaining, daily, work, releases);
        Long capacity = fit == null ? null : fit.available();
        Long shortage = fit == null ? null : fit.shortfall();
        var reasons = new ArrayList<String>();
        boolean sparse = costs.entrySet().stream().anyMatch(e -> e.getValue() > 0
                && input.estimates().get(e.getKey()).source() != Pace.Source.RECENT);
        if (sparse) reasons.add("INSUFFICIENT_TIMING_DATA");
        if (capacity == null) reasons.add("NO_BUDGET");
        if (input.missingToday() > 0) reasons.add("PARTIAL_DAILY_TIME");
        if (state.paused()) reasons.add("PAUSED");
        if (shortage != null && shortage > 0) reasons.add("INSUFFICIENT_TIME");
        if (capacity != null && shortage > Math.max(0, work - capacity)) reasons.add("LATE_AVAILABILITY");
        if (practice > 0 && !state.paused()) reasons.add("RESUME_PRACTICE");
        if (overdue > 0) reasons.add("OVERDUE_REVIEW");
        if (input.lastReview() != null && input.lastReview().atZone(zone).toLocalDate().isBefore(today.minusDays(1))) {
            reasons.add("MISSED_STUDY_DAY");
        }
        Status status = capacity == null || sparse || state.paused() || input.missingToday() > 0
                ? Status.INSUFFICIENT_DATA : shortage > 0 ? Status.INFEASIBLE_UNDER_ASSUMPTIONS
                : work > capacity * 0.8 ? Status.AT_RISK : Status.FEASIBLE_UNDER_ASSUMPTIONS;
        var tasks = new ArrayList<Task>();
        long spent = practice;
        int n = 0;
        int r = 0;
        long needed = target == null ? fresh.size() : Math.ceilDiv(fresh.size(), days);
        while (!state.paused() && tasks.size() < input.limit() && (n < fresh.size() || r < reviews.size())) {
            boolean introduce = r == reviews.size() || n < fresh.size()
                    && preferNew(input.last(), n, r, needed * introduction, reviews.size() * review);
            long cost = introduce ? introduction : review;
            if (spent + cost > remaining && !tasks.isEmpty()) break;
            Card card = introduce ? fresh.get(n++) : reviews.get(r++);
            boolean accelerated = !introduce && r > due;
            String reason = introduce ? "NEW_MATERIAL_COVERAGE" : accelerated ? "DEADLINE_PREPARATION"
                    : card.due().isBefore(input.now()) ? "OVERDUE_REVIEW" : "DUE_REVIEW";
            tasks.add(new Task(card.id(), card.version(), card.sequence(), introduce ? Type.NEW : Type.DUE,
                    card.due(), accelerated ? early : card.due(), reason, cost));
            spent += cost;
        }
        int unmet = fresh.size() + reviews.size() - tasks.size();
        if (spent > remaining || input.spentMillis() > daily) reasons.add("BUDGET_EXCEEDED");
        if (unmet > 0) reasons.add("WORK_REMAINS");
        var facts = new Facts(fresh.size(), due, overdue, future, input.practice().size(),
                input.spentMillis(), input.missingToday());
        var forecast = new Forecast(status, days, capacity, work, costs, shortage, unmet, extra.size(), spent - practice,
                List.of("DIVISIBLE_WORK", "ONE_PASS", "NO_NEW_FAILURES", "CONSTANT_PACE", "NO_ADDITIONAL_MATERIAL"));
        return new Plan(input.now(), end, state, input.revision(), POLICY, input.algorithm(), input.settingsVersion(),
                facts, input.estimates(), forecast, List.copyOf(tasks),
                state.paused() ? List.of() : input.practice().stream().limit(50).toList(), List.copyOf(reasons));
    }

    private record Release(Instant at, long millis) { }
    private record Capacity(long available, long shortfall) { }

    // Optimistic lower bound on unmet work. Time before a release cannot pay for that release.
    private static Capacity fit(Instant now, LocalDate date, ZoneId zone, Instant end,
                                long remaining, long daily, long work, List<Release> releases) {
        releases.sort(Comparator.comparing(Release::at));
        long ready = work - releases.stream().mapToLong(Release::millis).sum();
        long available = 0;
        int index = 0;
        Instant cursor = now;
        while (cursor.isBefore(end)) {
            date = date.plusDays(1);
            Instant midnight = date.atStartOfDay(zone).toInstant();
            Instant boundary = midnight.isBefore(end) ? midnight : end;
            if (!boundary.isAfter(cursor)) continue;
            long budget = Math.min(remaining, (boundary.toEpochMilli() - cursor.toEpochMilli()));
            available += budget;
            while (index < releases.size() && releases.get(index).at().isBefore(boundary)) {
                Release release = releases.get(index++);
                long used = Math.min(ready, Math.min(budget, release.at().toEpochMilli() - cursor.toEpochMilli()));
                ready = ready - used + release.millis();
                budget -= used;
                cursor = release.at();
            }
            ready -= Math.min(ready, Math.min(budget, (boundary.toEpochMilli() - cursor.toEpochMilli())));
            remaining = daily;
            cursor = boundary;
        }
        return new Capacity(available, ready);
    }

    private static boolean preferNew(Type last, int n, int r, long newPressure, long reviewPressure) {
        // Alternate the first opportunity across short sessions and protect both queues in longer ones.
        if (n + r == 0) return last == Type.DUE;
        if (n == 0 || r == 0) return n == 0;
        return newPressure * (r + 1) > reviewPressure * (n + 1);
    }
}

package com.rndmodgames.futtoboru.autotest;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * LP-01 (D36-2): the loop probe. A pure function over the events the bot recorded: how much the human has to decide
 * in a week, how many days there is nothing to do, and where the game is too empty or too busy. Weeks run Monday to
 * Sunday; only weeks and months wholly inside the window count (all weeks when none is).
 */
public final class LoopProbe {

    /** A longest run of days with nothing to decide above this is flagged. */
    public static final int MAX_DEAD_RUN_DAYS = 14;
    /** A whole month with fewer decisions than this is flagged. */
    public static final int MIN_DECISIONS_PER_MONTH = 2;
    /** A week with more decisions than this is flagged. */
    public static final int MAX_DECISIONS_PER_WEEK = 25;

    /**
     * OFFERED: a choice the human is offered; TAKEN: he took it; INFO: a letter that only needs reading; REPLY (LP-02):
     * a letter that needed his reply when he opened it; STOP (LP-02): "Continue to next event" stopped this morning
     * ({@code type} the stop's kind).
     */
    public enum Kind { OFFERED, TAKEN, INFO, REPLY, STOP }

    /** One thing that reached the human on {@code day}; {@code type} is a short name ("draw", "teamsheet", "offer"...). */
    public record Event(LocalDate day, Kind kind, String type) {
    }

    /** A run of days with nothing to decide. */
    public record Run(LocalDate from, LocalDate to) {
        public int days() {
            return (int) (to.toEpochDay() - from.toEpochDay()) + 1;
        }
    }

    /**
     * One week: its Monday, decisions offered/taken, letters that only inform, letters that needed a reply (LP-02),
     * stops of Continue (LP-02), dead days, milliseconds played.
     */
    public record Week(LocalDate monday, int offered, int taken, int info, int reply, int stops, int deadDays,
            long millis) {
    }

    public static final class Result {
        public final List<Week> weeks = new ArrayList<>();
        public final Map<String, Integer> offeredByType = new TreeMap<>();
        /** LP-02: letters that needed a reply, by type; stops of Continue, by kind */
        public final Map<String, Integer> replyByType = new TreeMap<>();
        public final Map<String, Integer> stopsByKind = new TreeMap<>();
        public String title;
        public int days;
        public int deadDays;
        public int offered;
        public int taken;
        public int info;
        public int reply;
        public int stops;
        public Run longestDeadRun;
        public final List<String> flags = new ArrayList<>();
        public double mean;
        public int min;
        public int max;
        public Week busiest;
        public Week emptiest;

        public double deadShare() {
            return days == 0 ? 0 : deadDays / (double) days;
        }

        /** The {@code AUTOTEST loop} lines of the season (the report adds the prefix). */
        public List<String> lines() {
            List<String> out = new ArrayList<>();
            out.add(String.format(Locale.ROOT, "loop %s: %d days, %d decisions offered (%d taken), %d informational "
                    + "letters; per week mean %.1f min %d max %d; dead days %d (%.0f %%), longest dead run %s; "
                    + "%.0f ms a week", title, days, offered, taken, info, mean, min, max, deadDays,
                    100 * deadShare(),
                    longestDeadRun == null ? "none" : longestDeadRun.days() + " days " + longestDeadRun.from() + ".."
                            + longestDeadRun.to(),
                    weeks.isEmpty() ? 0.0 : weeks.stream().mapToLong(Week::millis).sum() / (double) weeks.size()));
            if (busiest != null) {
                out.add(String.format(Locale.ROOT, "loop %s: busiest week %s (%d decisions), emptiest week %s (%d)",
                        title, busiest.monday(), busiest.offered(), emptiest.monday(), emptiest.offered()));
            }
            out.add("loop " + title + ": decisions by type " + offeredByType);
            out.add("loop " + title + ": " + stops + " stops of Continue " + stopsByKind + ", " + reply
                    + " letters needed a reply " + replyByType);
            for (String f : flags) {
                out.add("loop " + title + ": WARN " + f);
            }
            return out;
        }
    }

    private LoopProbe() {
    }

    /**
     * @param title  the season's name for the lines
     * @param events everything recorded (any dates; those outside the window are ignored)
     * @param from   first day played, inclusive
     * @param to     last day played, inclusive
     * @param millis milliseconds spent on a day (missing days count 0)
     */
    public static Result analyse(String title, List<Event> events, LocalDate from, LocalDate to,
            Map<LocalDate, Long> millis) {
        Result r = new Result();
        r.title = title;
        int kinds = Kind.values().length;
        Map<LocalDate, int[]> byDay = new TreeMap<>(); // by Kind ordinal
        for (Event e : events) {
            if (e.day().isBefore(from) || e.day().isAfter(to)) {
                continue;
            }
            byDay.computeIfAbsent(e.day(), d -> new int[kinds])[e.kind().ordinal()]++;
            if (e.kind() == Kind.OFFERED) {
                r.offeredByType.merge(e.type(), 1, Integer::sum);
            } else if (e.kind() == Kind.REPLY) {
                r.replyByType.merge(e.type(), 1, Integer::sum);
            } else if (e.kind() == Kind.STOP) {
                r.stopsByKind.merge(e.type(), 1, Integer::sum);
            }
        }
        LocalDate runStart = null;
        Map<LocalDate, int[]> weekSums = new TreeMap<>(); // monday -> the five kinds, dead, days
        Map<LocalDate, Long> weekMs = new TreeMap<>();
        Map<YearMonth, int[]> months = new TreeMap<>(); // offered, days
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            int[] c = byDay.getOrDefault(d, new int[kinds]);
            r.days++;
            r.offered += c[0];
            r.taken += c[1];
            r.info += c[2];
            r.reply += c[3];
            r.stops += c[4];
            boolean dead = c[0] == 0;
            if (dead) {
                r.deadDays++;
                if (runStart == null) {
                    runStart = d;
                }
            }
            if ((!dead || d.equals(to)) && runStart != null) {
                Run run = new Run(runStart, dead ? d : d.minusDays(1));
                if (r.longestDeadRun == null || run.days() > r.longestDeadRun.days()) {
                    r.longestDeadRun = run;
                }
                runStart = null;
            }
            LocalDate monday = d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            int[] w = weekSums.computeIfAbsent(monday, k -> new int[kinds + 2]);
            for (int k = 0; k < kinds; k++) {
                w[k] += c[k];
            }
            w[kinds] += dead ? 1 : 0;
            w[kinds + 1]++;
            weekMs.merge(monday, millis.getOrDefault(d, 0L), Long::sum);
            int[] m = months.computeIfAbsent(YearMonth.from(d), k -> new int[2]);
            m[0] += c[0];
            m[1]++;
        }
        List<Week> all = new ArrayList<>();
        List<Week> whole = new ArrayList<>();
        for (Map.Entry<LocalDate, int[]> e : weekSums.entrySet()) {
            int[] w = e.getValue();
            Week week = new Week(e.getKey(), w[0], w[1], w[2], w[3], w[4], w[kinds], weekMs.get(e.getKey()));
            all.add(week);
            if (w[kinds + 1] == 7) {
                whole.add(week);
            }
        }
        r.weeks.addAll(whole.isEmpty() ? all : whole);
        if (!r.weeks.isEmpty()) {
            long sum = 0;
            r.min = Integer.MAX_VALUE;
            for (Week w : r.weeks) {
                sum += w.offered();
                r.min = Math.min(r.min, w.offered());
                r.max = Math.max(r.max, w.offered());
                if (r.busiest == null || w.offered() > r.busiest.offered()) {
                    r.busiest = w;
                }
                if (r.emptiest == null || w.offered() < r.emptiest.offered()) {
                    r.emptiest = w;
                }
            }
            r.mean = sum / (double) r.weeks.size();
        }
        if (r.longestDeadRun != null && r.longestDeadRun.days() > MAX_DEAD_RUN_DAYS) {
            r.flags.add("longest dead run " + r.longestDeadRun.days() + " days (" + r.longestDeadRun.from() + ".."
                    + r.longestDeadRun.to() + ") is over " + MAX_DEAD_RUN_DAYS);
        }
        for (Map.Entry<YearMonth, int[]> e : months.entrySet()) {
            if (e.getValue()[1] == e.getKey().lengthOfMonth() && e.getValue()[0] < MIN_DECISIONS_PER_MONTH) {
                r.flags.add("month " + e.getKey() + " has " + e.getValue()[0] + " decisions, under "
                        + MIN_DECISIONS_PER_MONTH);
            }
        }
        for (Week w : r.weeks) {
            if (w.offered() > MAX_DECISIONS_PER_WEEK) {
                r.flags.add("week of " + w.monday() + " has " + w.offered() + " decisions, over "
                        + MAX_DECISIONS_PER_WEEK);
            }
        }
        return r;
    }

    /**
     * LP-01b: days and main-button presses from the first day played to the first match of the human's club.
     *
     * @param kickOff the day of that match, null when the run never reached it
     * @param presses main-button presses (Continue, Draw, Match Preview) before that match was played
     */
    public static String firstKickOffLine(LocalDate firstDay, LocalDate kickOff, int presses) {
        if (kickOff == null) {
            return "loop first kick-off: not reached (from " + firstDay + ")";
        }
        int days = (int) (kickOff.toEpochDay() - firstDay.toEpochDay());
        return String.format(Locale.ROOT, "loop first kick-off: %d days, %d presses (%s..%s)", days, presses,
                firstDay, kickOff);
    }

    /**
     * LP-01b: decisions offered in the League weeks of {@code r} (the weeks with a League match of the human's club);
     * the season's target is a mean of 3 or more.
     */
    public static String decisionsPerWeekLine(Result r, Collection<LocalDate> leagueMatchDays) {
        List<Week> league = leagueWeeks(r, leagueMatchDays);
        if (league.isEmpty()) {
            return "loop " + r.title + ": decisions per League week: no League week";
        }
        int min = Integer.MAX_VALUE;
        int max = 0;
        long sum = 0;
        for (Week w : league) {
            sum += w.offered();
            min = Math.min(min, w.offered());
            max = Math.max(max, w.offered());
        }
        return String.format(Locale.ROOT, "loop %s: decisions per League week mean %.1f min %d max %d over %d weeks",
                r.title, sum / (double) league.size(), min, max, league.size());
    }

    /** LP-02: the weeks of {@code r} with a League match of the human's club. */
    public static List<Week> leagueWeeks(Result r, Collection<LocalDate> leagueMatchDays) {
        List<Week> league = new ArrayList<>();
        for (Week w : r.weeks) {
            LocalDate sunday = w.monday().plusDays(6);
            if (leagueMatchDays.stream().anyMatch(d -> !d.isBefore(w.monday()) && !d.isAfter(sunday))) {
                league.add(w);
            }
        }
        return league;
    }

    /**
     * LP-02: one row of the loop-probe table, over the League weeks of a run: decisions taken, stops of Continue and
     * letters that needed a reply (mean, min, max each), letters only read (mean), and the weeks with neither a stop
     * nor a decision.
     */
    public record Summary(String title, int weeks, double decisions, int minDecisions, int maxDecisions, double stops,
            int minStops, int maxStops, double reply, int minReply, int maxReply, double read, int emptyWeeks,
            int replyTotal) {

        /** The row in {@link #TABLE_HEAD}'s columns. */
        public String row() {
            return String.format(Locale.ROOT, "| %s | %d | %.1f | %d | %d | %.1f | %d-%d | %.1f | %d-%d | %.1f |",
                    title, weeks, decisions, minDecisions, maxDecisions, stops, minStops, maxStops, reply, minReply,
                    maxReply, read);
        }
    }

    /** LP-02: the head of the table {@link Summary#row()} fills. */
    public static final List<String> TABLE_HEAD = List.of(
            "| Preset | League weeks | Decisions mean | min | max | Stops mean | Stops min-max | Reply letters mean "
                    + "| Reply min-max | Read-only letters mean |",
            "|---|---|---|---|---|---|---|---|---|---|");

    /** LP-02: the League weeks of {@code r} as one table row titled {@code title}. */
    public static Summary summary(String title, Result r, Collection<LocalDate> leagueMatchDays) {
        List<Week> league = leagueWeeks(r, leagueMatchDays);
        if (league.isEmpty()) {
            return new Summary(title, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
        }
        int n = league.size();
        int minD = Integer.MAX_VALUE;
        int maxD = 0;
        int minS = Integer.MAX_VALUE;
        int maxS = 0;
        int minR = Integer.MAX_VALUE;
        int maxR = 0;
        long d = 0;
        long s = 0;
        long rep = 0;
        long read = 0;
        int empty = 0;
        for (Week w : league) {
            d += w.taken();
            s += w.stops();
            rep += w.reply();
            read += w.info();
            minD = Math.min(minD, w.taken());
            maxD = Math.max(maxD, w.taken());
            minS = Math.min(minS, w.stops());
            maxS = Math.max(maxS, w.stops());
            minR = Math.min(minR, w.reply());
            maxR = Math.max(maxR, w.reply());
            if (w.taken() == 0 && w.stops() == 0) {
                empty++;
            }
        }
        return new Summary(title, n, d / (double) n, minD, maxD, s / (double) n, minS, maxS, rep / (double) n, minR,
                maxR, read / (double) n, empty, (int) rep);
    }
}

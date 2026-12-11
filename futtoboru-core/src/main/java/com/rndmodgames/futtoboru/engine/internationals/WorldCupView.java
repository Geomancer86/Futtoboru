package com.rndmodgames.futtoboru.engine.internationals;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * H-14c (D82 Q-10): what the World Cup screen shows on a given day, a pure function of the tournament and the game's
 * day. Only matches before today are results (never the future); the later ones are fixtures with day and venue, and a
 * knockout tie names its sides only once the round before it is over.
 */
public final class WorldCupView {

    /** One match line: both countries (null while a knockout tie is not yet known), the score when played. */
    public record Line(String id, String stage, LocalDate date, String venue, String home, String away, boolean played,
            int homeGoals, int awayGoals, boolean extraTime, boolean replay, boolean lots, String winner) {
    }

    /** A group: its table on the day and its matches. */
    public record Group(String name, List<Tournament.Row> table, List<Line> lines) {
    }

    /** A knockout round: the stage key and its matches. */
    public record Stage(String stage, List<Line> lines) {
    }

    private final List<Group> groups = new ArrayList<>();
    private final java.util.Set<String> secondGroups = new java.util.LinkedHashSet<>();

    /** NAT-FMT: true for a group of a later group stage (a second group stage), not of the first. */
    public boolean secondStageGroup(String name) {
        return secondGroups.contains(name);
    }
    private final List<Stage> stages = new ArrayList<>();
    private String winner;
    private String runnerUp;
    private LocalDate opens;

    public List<Group> groups() {
        return groups;
    }

    public List<Stage> stages() {
        return stages;
    }

    /** The champions, null until the final is played. */
    public String winner() {
        return winner;
    }

    public String runnerUp() {
        return runnerUp;
    }

    public LocalDate opens() {
        return opens;
    }

    /** True once any match has been played. */
    public boolean started() {
        for (Group g : groups) {
            for (Line l : g.lines()) {
                if (l.played()) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Placeholder (D30): the screen is offered from this many days before the opening match until a year after it ends. */
    static final int OFFERED_DAYS = 365;

    /** Is the tournament part of the career on this day (data in the game, and its year is near): the screen's door. */
    public static boolean offered(Tournament.Result r, LocalDate today) {
        if (r == null || today == null) {
            return false;
        }
        LocalDate last = r.closes();
        return !today.isBefore(r.opens().minusDays(OFFERED_DAYS)) && !today.isAfter(last.plusDays(OFFERED_DAYS));
    }

    /**
     * The view of a tournament on {@code today}. NAT-08: a saved edition holds only the matches played so far; a
     * fixture not played yet is a line with its day and venue, its sides once the round before it is over.
     */
    public static WorldCupView of(Tournament.Result r, LocalDate today) {
        WorldCupView v = new WorldCupView();
        if (r == null) {
            return v;
        }
        v.opens = r.opens();
        for (Tournament.Fixture f : r.schedule()) {
            if (Tournament.groupLike(f.stage()) && !"group".equals(f.stage())) {
                v.secondGroups.add(f.group());
            }
        }
        Map<String, Boolean> stageDone = new LinkedHashMap<>();
        for (Tournament.Fixture f : r.schedule()) {
            Tournament.Played p = r.played(f.id());
            stageDone.merge(f.stage(), p != null && f.date().isBefore(today), (a, b) -> a && b);
        }
        for (Map.Entry<String, List<Tournament.Row>> g : r.tables().entrySet()) {
            List<Line> lines = new ArrayList<>();
            Map<String, int[]> acc = new LinkedHashMap<>();
            List<String> order = new ArrayList<>();
            for (Tournament.Row row : g.getValue()) {
                order.add(row.country());
                acc.put(row.country(), new int[6]);
            }
            for (Tournament.Fixture f : r.schedule()) {
                if (!Tournament.groupLike(f.stage()) || !g.getKey().equals(f.group())) {
                    continue;
                }
                Tournament.Played p = r.played(f.id());
                if (p == null) {
                    lines.add(unplayed(f, r.side(f, true), r.side(f, false)));
                    continue;
                }
                boolean done = f.date().isBefore(today);
                lines.add(line(p, done, true));
                if (done) {
                    tally(acc, p.home(), p.homeGoals(), p.awayGoals());
                    tally(acc, p.away(), p.awayGoals(), p.homeGoals());
                }
            }
            List<Tournament.Row> rows = new ArrayList<>();
            acc.forEach((c, a) -> rows.add(new Tournament.Row(c, a[0], a[1], a[2], a[3], a[4], a[5], a[1] * 2 + a[2])));
            if (rows.stream().allMatch(x -> x.played() == rows.size() - 1)) { // the final table, with the tie-breaks the tournament used
                rows.sort(Comparator.comparingInt(x -> order.indexOf(x.country())));
            } else {
                rows.sort(Comparator.comparingInt(Tournament.Row::points).reversed()
                        .thenComparing(Comparator.comparingDouble(Tournament.Row::goalAverage).reversed())
                        .thenComparingInt(x -> order.indexOf(x.country())));
            }
            v.groups.add(new Group(g.getKey(), rows, lines));
        }
        List<String> order = new ArrayList<>(); // the stages in the order of their days
        for (Tournament.Fixture f : r.schedule()) {
            if (!order.contains(f.stage())) {
                order.add(f.stage());
            }
        }
        for (String stage : order) {
            if (Tournament.groupLike(stage)) {
                continue; // a group stage is shown as group cards
            }
            int at = order.indexOf(stage);
            if ("final".equals(stage) && at > 0 && "third-place".equals(order.get(at - 1))) {
                at--; // the final follows the round before the third-place match
            }
            boolean known = at > 0 && Boolean.TRUE.equals(stageDone.get(order.get(at - 1)));
            List<Line> lines = new ArrayList<>();
            for (Tournament.Fixture f : r.schedule()) {
                if (!stage.equals(f.stage())) {
                    continue;
                }
                Tournament.Played p = r.played(f.id());
                if (p == null) {
                    lines.add(known ? unplayed(f, r.side(f, true), r.side(f, false)) : unplayed(f, null, null));
                    continue;
                }
                boolean done = f.date().isBefore(today);
                lines.add(line(p, done, known || done));
            }
            if (!lines.isEmpty()) {
                v.stages.add(new Stage(stage, lines));
            }
        }
        for (Tournament.Played p : r.stage("final")) {
            if (p.fixture().date().isBefore(today)) {
                v.winner = r.winner();
                v.runnerUp = r.runnerUp();
            }
        }
        return v;
    }

    private static Line unplayed(Tournament.Fixture f, String home, String away) {
        return new Line(f.id(), f.stage(), f.date(), f.venue(), home, away, false, 0, 0, false, false, false, null);
    }

    private static Line line(Tournament.Played p, boolean played, boolean sides) {
        Tournament.Fixture f = p.fixture();
        return new Line(f.id(), f.stage(), f.date(), f.venue(), sides ? p.home() : null, sides ? p.away() : null, played,
                played ? p.homeEt() : 0, played ? p.awayEt() : 0, played && p.extraTime(), played && p.replay(),
                played && p.lots(), played ? p.winner() : null);
    }

    private static void tally(Map<String, int[]> acc, String c, int gf, int ga) {
        int[] a = acc.computeIfAbsent(c, k -> new int[6]);
        a[0]++;
        a[gf > ga ? 1 : gf == ga ? 2 : 3]++;
        a[4] += gf;
        a[5] += ga;
    }
}

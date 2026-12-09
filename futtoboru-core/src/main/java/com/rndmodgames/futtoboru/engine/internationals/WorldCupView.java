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
    public record Group(String name, List<WorldCup1966.Row> table, List<Line> lines) {
    }

    /** A knockout round: the stage key and its matches. */
    public record Stage(String stage, List<Line> lines) {
    }

    private final List<Group> groups = new ArrayList<>();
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
    public static boolean offered(WorldCup1966.Result r, LocalDate today) {
        if (r == null || today == null) {
            return false;
        }
        LocalDate last = r.matches().get(r.matches().size() - 1).fixture().date();
        return !today.isBefore(r.opens().minusDays(OFFERED_DAYS)) && !today.isAfter(last.plusDays(OFFERED_DAYS));
    }

    public static WorldCupView of(WorldCup1966.Result r, LocalDate today) {
        WorldCupView v = new WorldCupView();
        if (r == null) {
            return v;
        }
        v.opens = r.opens();
        Map<String, Boolean> stageDone = new LinkedHashMap<>();
        for (WorldCup1966.Played p : r.matches()) {
            stageDone.merge(p.fixture().stage(), p.fixture().date().isBefore(today), (a, b) -> a && b);
        }
        for (Map.Entry<String, List<WorldCup1966.Row>> g : r.tables().entrySet()) {
            List<Line> lines = new ArrayList<>();
            Map<String, int[]> acc = new LinkedHashMap<>();
            List<String> order = new ArrayList<>();
            for (WorldCup1966.Row row : g.getValue()) {
                order.add(row.country());
                acc.put(row.country(), new int[6]);
            }
            for (WorldCup1966.Played p : r.stage("group")) {
                if (!g.getKey().equals(p.fixture().group())) {
                    continue;
                }
                boolean done = p.fixture().date().isBefore(today);
                lines.add(line(p, done, true));
                if (done) {
                    tally(acc, p.home(), p.homeGoals(), p.awayGoals());
                    tally(acc, p.away(), p.awayGoals(), p.homeGoals());
                }
            }
            List<WorldCup1966.Row> rows = new ArrayList<>();
            acc.forEach((c, a) -> rows.add(new WorldCup1966.Row(c, a[0], a[1], a[2], a[3], a[4], a[5], a[1] * 2 + a[2])));
            if (rows.stream().allMatch(x -> x.played() == 3)) { // the final table, with the tie-breaks the tournament used
                rows.sort(Comparator.comparingInt(x -> order.indexOf(x.country())));
            } else {
                rows.sort(Comparator.comparingInt(WorldCup1966.Row::points).reversed()
                        .thenComparing(Comparator.comparingDouble(WorldCup1966.Row::goalAverage).reversed())
                        .thenComparingInt(x -> order.indexOf(x.country())));
            }
            v.groups.add(new Group(g.getKey(), rows, lines));
        }
        for (String stage : new String[] { "quarter-final", "semi-final", "third-place", "final" }) {
            String before = "third-place".equals(stage) || "final".equals(stage) ? "semi-final"
                    : "semi-final".equals(stage) ? "quarter-final" : "group";
            boolean known = Boolean.TRUE.equals(stageDone.get(before));
            List<Line> lines = new ArrayList<>();
            for (WorldCup1966.Played p : r.stage(stage)) {
                boolean done = p.fixture().date().isBefore(today);
                lines.add(line(p, done, known || done));
            }
            if (!lines.isEmpty()) {
                v.stages.add(new Stage(stage, lines));
            }
        }
        for (WorldCup1966.Played p : r.stage("final")) {
            if (p.fixture().date().isBefore(today)) {
                v.winner = r.winner();
                v.runnerUp = r.runnerUp();
            }
        }
        return v;
    }

    private static Line line(WorldCup1966.Played p, boolean played, boolean sides) {
        WorldCup1966.Fixture f = p.fixture();
        return new Line(f.id(), f.stage(), f.date(), f.venue(), sides ? p.home() : null, sides ? p.away() : null, played,
                played ? p.homeEt() : 0, played ? p.awayEt() : 0, played && p.extraTime(), played && p.replay(),
                played && p.lots(), played ? p.winner() : null);
    }

    private static void tally(Map<String, int[]> acc, String c, int gf, int ga) {
        int[] a = acc.get(c);
        a[0]++;
        a[gf > ga ? 1 : gf == ga ? 2 : 3]++;
        a[4] += gf;
        a[5] += ga;
    }
}

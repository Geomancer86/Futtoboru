package com.rndmodgames.futtoboru.engine.internationals;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.system.data.NationalData;

/**
 * NAT-10 (D88): the table of a round-robin international tournament (the Home Championship, any body's by its
 * {@code format} data) from the matches played before the game's day. Points a win and the tie-breaks come from the
 * competition's dated {@code format} block on the day the edition opens (the record's own {@code pointsForWin} and
 * {@code tieBreaks} when no block covers it); a draw is one point. Without a goal tie-break in the rules, sides level on
 * points are level, and when the edition is over level leaders share the title. A play-off of level leaders (NAT66C-01b)
 * counts for no points: its winner is first. No tournament, country or year is
 * named here (D80).
 */
public final class RoundRobinTable {

    /** The tie-break tokens that rank level sides by goals. */
    static final String GOAL_DIFFERENCE = "goal-difference";
    static final String GOAL_AVERAGE = "goal-average";

    /** One table line: its place (1 = top), and whether it is a leader of a finished edition that shares the title. */
    public record Line(int place, Tournament.Row row, boolean shared) {
    }

    private final List<Line> lines;
    private final boolean complete;
    private final int pointsForWin;
    private final List<String> tieBreaks;

    private RoundRobinTable(List<Line> lines, boolean complete, int pointsForWin, List<String> tieBreaks) {
        this.lines = lines;
        this.complete = complete;
        this.pointsForWin = pointsForWin;
        this.tieBreaks = tieBreaks;
    }

    public List<Line> lines() {
        return lines;
    }

    /** True once every match of the edition is played (before the game's day). */
    public boolean complete() {
        return complete;
    }

    public int pointsForWin() {
        return pointsForWin;
    }

    public List<String> tieBreaks() {
        return tieBreaks;
    }

    /** True when the rules rank sides level on points by goals (else they are level). */
    public boolean goalsDecide() {
        return tieBreaks.contains(GOAL_DIFFERENCE) || tieBreaks.contains(GOAL_AVERAGE);
    }

    /** The title holders of a finished edition: one side, or several when the rules share it; empty until it is over. */
    public List<String> champions() {
        List<String> out = new ArrayList<>();
        if (!complete) {
            return out;
        }
        for (Line l : lines) {
            if (l.place() == 1) {
                out.add(l.row().country());
            }
        }
        return out;
    }

    /** True when the finished edition's title is shared. */
    public boolean sharedTitle() {
        return champions().size() > 1;
    }

    /** The table of {@code r} on {@code today}: only matches played before that day count. */
    public static RoundRobinTable of(Tournament.Result r, LocalDate today) {
        int win = r.meta() == null ? 2 : r.meta().pointsForWin();
        List<String> breaks = r.meta() == null || r.meta().tieBreaks() == null ? List.of() : r.meta().tieBreaks();
        if (r.meta() != null) {
            for (NationalData.Block b : r.meta().format()) {
                LocalDate on = r.opens();
                if (!on.isBefore(b.from()) && (b.until() == null || on.isBefore(b.until()))) {
                    win = b.fields().getInt("pointsForWin", win);
                    JsonValue t = b.fields().get("tieBreaks");
                    if (t != null && t.isArray()) {
                        List<String> list = new ArrayList<>();
                        for (JsonValue x = t.child; x != null; x = x.next) {
                            list.add(x.asString());
                        }
                        breaks = list;
                    }
                }
            }
        }
        Map<String, int[]> acc = new LinkedHashMap<>();
        for (Tournament.Fixture f : r.schedule()) {
            if (!Tournament.groupLike(f.stage())) {
                continue; // NAT66C-01b: a play-off is no match of the table
            }
            if (f.home() != null) {
                acc.computeIfAbsent(f.home(), k -> new int[6]);
            }
            if (f.away() != null) {
                acc.computeIfAbsent(f.away(), k -> new int[6]);
            }
        }
        int done = 0;
        String decided = null; // the winner of the leaders' play-off
        for (Tournament.Fixture f : r.schedule()) {
            Tournament.Played p = r.played(f.id());
            if (p == null || today == null || !f.date().isBefore(today)) {
                continue;
            }
            done++;
            if (!Tournament.groupLike(f.stage())) {
                decided = p.winner();
                continue;
            }
            Tournament.tally(acc, p.home(), p.homeGoals(), p.awayGoals());
            Tournament.tally(acc, p.away(), p.awayGoals(), p.homeGoals());
        }
        final int pts = win;
        List<Tournament.Row> rows = new ArrayList<>();
        acc.forEach((c, a) -> rows.add(new Tournament.Row(c, a[0], a[1], a[2], a[3], a[4], a[5], a[1] * pts + a[2])));
        final boolean diff = breaks.contains(GOAL_DIFFERENCE);
        final boolean avg = breaks.contains(GOAL_AVERAGE);
        Comparator<Tournament.Row> order = Comparator.comparingInt(Tournament.Row::points).reversed();
        if (decided != null) {
            final String first = decided;
            order = order.thenComparing(x -> first.equals(x.country()) ? 0 : 1);
        }
        if (diff) {
            order = order.thenComparing(Comparator.comparingInt((Tournament.Row x) -> x.goalsFor() - x.goalsAgainst())
                    .reversed());
        } else if (avg) {
            order = order.thenComparing(Comparator.comparingDouble(Tournament.Row::goalAverage).reversed());
        }
        rows.sort(order.thenComparing(Tournament.Row::country));
        boolean complete = !r.schedule().isEmpty() && done == r.schedule().size();
        List<Line> lines = new ArrayList<>();
        Tournament.Row top = rows.isEmpty() ? null : rows.get(0);
        int place = 0;
        Tournament.Row prev = null;
        for (int i = 0; i < rows.size(); i++) {
            Tournament.Row row = rows.get(i);
            if (prev == null || order.compare(prev, row) != 0) {
                place = i + 1;
            }
            lines.add(new Line(place, row, false));
            prev = row;
        }
        long leaders = lines.stream().filter(l -> l.place() == 1).count();
        if (complete && leaders > 1 && top != null) {
            List<Line> marked = new ArrayList<>();
            for (Line l : lines) {
                marked.add(l.place() == 1 ? new Line(1, l.row(), true) : l);
            }
            lines = marked;
        }
        return new RoundRobinTable(lines, complete, win, breaks);
    }
}

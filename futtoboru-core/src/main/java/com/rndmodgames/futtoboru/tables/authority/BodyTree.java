package com.rndmodgames.futtoboru.tables.authority;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;

/**
 * GBH-05: the governing bodies as a tree on one date, from {@link LivingHistoryData} alone (no game, no screen): each
 * body under the parent it had that day, the powers it holds that day, and its next yearly meeting. Bodies that are
 * not yet founded or already dissolved are left out, or kept and marked when {@code showHidden}.
 */
public final class BodyTree {

    /** One row of the tree; {@code depth} 0 = a root (no parent that day, or the parent is not shown). */
    public record Node(Body body, int depth, boolean alive, String parentId, List<String> powers,
            LocalDate nextMeeting) {

        /** True when the body is not yet founded on the date. */
        public boolean notYetFounded(LocalDate date) {
            return date.isBefore(body.from());
        }
    }

    private BodyTree() {
    }

    /** The visible bodies as of {@code date}, parents first, children after their parent in file order. */
    public static List<Node> build(LivingHistoryData data, LocalDate date, boolean showHidden) {
        return build(data, date, showHidden, null);
    }

    /**
     * ARG67R-06: as {@link #build(LivingHistoryData, LocalDate, boolean)}, the career's country first: a body whose
     * subtree holds a body of {@code homeCountry} comes before its siblings that do not (file order otherwise).
     */
    public static List<Node> build(LivingHistoryData data, LocalDate date, boolean showHidden, String homeCountry) {
        List<Body> shown = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (Body b : data.bodies()) {
            if (showHidden || b.alive(date)) {
                shown.add(b);
                ids.add(b.id());
            }
        }
        if (homeCountry != null) {
            final List<Body> all = shown;
            List<Body> ranked = new ArrayList<>(shown);
            ranked.sort(java.util.Comparator.comparingInt(b -> holdsHome(b, all, date, homeCountry, 0) ? 0 : 1));
            shown = ranked;
        }
        List<Node> out = new ArrayList<>();
        Set<String> done = new HashSet<>();
        for (Body b : shown) {
            String parent = b.parentOn(date);
            if (parent == null || !ids.contains(parent) || parent.equals(b.id())) {
                add(b, 0, shown, date, out, done);
            }
        }
        for (Body b : shown) { // a parent cycle in bad data: never lose a body
            if (!done.contains(b.id())) {
                add(b, 0, shown, date, out, done);
            }
        }
        return out;
    }

    private static boolean holdsHome(Body b, List<Body> shown, LocalDate date, String home, int depth) {
        if (home.equals(b.country())) {
            return true;
        }
        if (depth > 8) {
            return false;
        }
        for (Body c : shown) {
            if (b.id().equals(c.parentOn(date)) && !c.id().equals(b.id()) && holdsHome(c, shown, date, home, depth + 1)) {
                return true;
            }
        }
        return false;
    }

    private static void add(Body b, int depth, List<Body> shown, LocalDate date, List<Node> out, Set<String> done) {
        if (!done.add(b.id())) {
            return;
        }
        out.add(new Node(b, depth, b.alive(date), b.parentOn(date), b.powersOn(date), nextMeeting(b, date)));
        for (Body c : shown) {
            if (b.id().equals(c.parentOn(date))) {
                add(c, depth + 1, shown, date, out, done);
            }
        }
    }

    /** The body's next yearly meeting on or after {@code date} (while it exists), or null (no yearly meeting, or dissolved first). */
    public static LocalDate nextMeeting(Body b, LocalDate date) {
        if (!b.meets()) {
            return null;
        }
        int year = date.getYear();
        LocalDate m = b.meeting(year);
        while (m.isBefore(date) || m.isBefore(b.from())) {
            m = b.meeting(++year);
        }
        return b.dissolved() != null && !m.isBefore(b.dissolved()) ? null : m;
    }

    /** The majority overrides of the powers held today ({@code power} in the body's order), each with its share. */
    public static List<String> overriddenPowers(Body b, List<String> heldToday) {
        List<String> out = new ArrayList<>();
        for (String p : heldToday) {
            if (b.majorityByPower().containsKey(p) && b.majority(p) != b.majority()) {
                out.add(p);
            }
        }
        return out;
    }
}

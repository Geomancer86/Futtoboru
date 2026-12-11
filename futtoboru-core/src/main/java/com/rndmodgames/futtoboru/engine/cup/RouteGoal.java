package com.rndmodgames.futtoboru.engine.cup;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.engine.cup.Qualification.Edge;
import com.rndmodgames.futtoboru.engine.cup.Qualification.Outcomes;
import com.rndmodgames.futtoboru.engine.cup.Qualification.Rule;

/**
 * ARG67-10 (D85, D80): the route a club takes to a higher competition, read from the qualification graph: which row
 * (target and season), which edge (a league place, a group win, a play-off) and what it needs of the club. Pure: the
 * game's board ({@code RouteGoals}) sets the objective from {@link #pick} at the season's start and judges it with
 * {@link #judge} when the target's entry is made. No competition id or year is named here: the rows say all of it.
 */
public final class RouteGoal {

    /**
     * The objective: the target the club reaches, the edge's {@code source}, the competition it is read from
     * ({@code via}: the league or the earlier stage), the worst place that still counts ({@code place}, 0: none),
     * whether the place is read in each zone of the table, and the stage ({@code GW}: the group's winner). ARG67-22:
     * {@code season} is a place edge's league season ({@link Qualification#PREVIOUS}: the season before the target's).
     */
    public record Goal(String target, String source, String via, int place, boolean perSection, String stage,
            String season) {

        public Goal(String target, String source, String via, int place, boolean perSection, String stage) {
            this(target, source, via, place, perSection, stage, null);
        }

        /** ARG67-22: true when the place is read in the league's season before the target's (already played) */
        public boolean previousSeason() {
            return Qualification.PREVIOUS.equals(season);
        }
    }

    /** How a club's route ended: in the target or not, and the edge that named it. */
    public record Outcome(boolean qualified, Edge edge) {
    }

    private RouteGoal() {
    }

    /**
     * The objective of a club for a season: the row (closed ones only: every other club enters unasked) with an edge
     * that can name this club, else null. A place edge counts only when the club's target place ({@code targetPlace},
     * null: unknown) can reach it. Rows are read in target order; the first one wins.
     *
     * @param league the data id of the league the club plays in (null: none)
     * @param entered the competitions the club is already entered in by a named list ({@link #enteredBy})
     */
    public static Goal pick(List<Rule> rules, String clubDataId, String league, Set<String> entered,
            Integer targetPlace) {
        return pick(rules, clubDataId, league, entered, targetPlace, false);
    }

    /**
     * The same; ARG67-22: {@code previous} also reads a place edge of the league's season before the target's (a road
     * to explain), which a season's objective never is (that table is already played).
     */
    public static Goal pick(List<Rule> rules, String clubDataId, String league, Set<String> entered,
            Integer targetPlace, boolean previous) {
        Set<String> in = new HashSet<>(entered != null ? entered : Set.<String>of());
        if (league != null) {
            in.add(league);
        }
        Rule[] sorted = rules.stream().filter(Rule::closed).sorted(Comparator.comparing(Rule::to)).toArray(Rule[]::new);
        for (Rule r : sorted) {
            for (Edge e : r.edges()) {
                if (!previous && Qualification.PREVIOUS.equals(e.season())) {
                    continue;
                }
                Goal g = goal(r.to(), e, clubDataId, in, targetPlace, r.from());
                if (g != null) {
                    return g;
                }
            }
        }
        return null;
    }

    /** The competitions a club is entered in by a named list ({@code INVITATION} / {@code NOMINEE}) in these rows. */
    public static Set<String> enteredBy(List<Rule> rules, String clubDataId) {
        Set<String> out = new HashSet<>();
        for (Rule r : rules) {
            for (Edge e : r.edges()) {
                if ((Qualification.INVITATION.equals(e.source()) || Qualification.NOMINEE.equals(e.source()))
                        && e.clubs() != null && e.clubs().contains(clubDataId)) {
                    out.add(r.to());
                }
            }
        }
        return out;
    }

    private static Goal goal(String target, Edge e, String club, Set<String> in, Integer targetPlace, int year) {
        String src = e.source();
        if (src == null || e.fill()) {
            return null;
        }
        String comp = e.competition();
        switch (src) {
        case Qualification.LEAGUE_PLACE:
        case Qualification.CHAMPION:
        case Qualification.RUNNER_UP:
            if (comp == null || !in.contains(comp)) {
                return null;
            }
            int worst = Qualification.CHAMPION.equals(src) ? 1 : Qualification.RUNNER_UP.equals(src) ? 2 : 0;
            for (int p : e.places() != null ? e.places() : List.<Integer>of()) {
                worst = Math.max(worst, p);
            }
            if (worst <= 0 || targetPlace != null && targetPlace > worst) {
                return null; // a table place the club's own target could not reach: not its aim
            }
            return new Goal(target, src, comp, worst, e.perSection(), null, e.season());
        case Qualification.STAGE:
            return comp != null && in.contains(comp) && e.stage() != null
                    ? new Goal(target, src, comp, 0, false, e.stage()) : null;
        case Qualification.PLAYOFF:
            if (Qualification.miniPlayoff(e)) { // ARG67-23: the clubs of the mini-tournament's league aim at its places
                MiniTournament m = MiniTournament.at(comp, Qualification.miniSeason(e, year));
                return m != null && m.league() != null && in.contains(m.league())
                        ? new Goal(target, src, comp, m.places(), false, e.stage(), e.season()) : null;
            }
            return e.clubs() != null && e.clubs().contains(club) ? new Goal(target, src, null, 0, false, null) : null;
        default:
            return null; // FIXED: a place by right is no aim; the rest name no route of a club's own
        }
    }

    /**
     * How the route ended for a club: resolves the target's row against what the world holds and reads the club's
     * pick (the edge that named it), or not.
     */
    public static Outcome judge(Rule rule, Outcomes world, int year, Long clubId) {
        return judge(Qualification.resolve(rule, world, year, id -> true, 0), clubId);
    }

    /** The same, from an entry already resolved. */
    public static Outcome judge(Qualification.Result result, Long clubId) {
        Edge e = clubId != null ? result.picks().get(clubId) : null;
        return new Outcome(e != null, e);
    }
}

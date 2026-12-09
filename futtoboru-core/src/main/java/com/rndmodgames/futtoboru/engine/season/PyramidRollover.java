package com.rndmodgames.futtoboru.engine.season;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.rndmodgames.futtoboru.engine.era.PostwarRules;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;

/**
 * C2-18c (D73, COMPETITIONS_V2 §3): the membership of a pyramid's levels after a season, from its {@code auto} links,
 * on the country's own calendar. Argentina's 1965-66 seasons are calendar years: the season starting in 1965 ends in
 * December 1965 and the next one is "1966" ({@link #nextSeasonLabel}); the moves are made at that year end.
 * <p>
 * A link may promote without relegating (the Argentine seasons of 1965 and 1966: the Primera Division grew from 18 to
 * 20 clubs and nobody went down): its {@code up} count goes up and its {@code down} list is empty, which
 * {@link PyramidSeason#autoMoves} (an exchange) does not do. A link with both counts moves each count (equal counts: the
 * exchange it always was; ER66-06c: Argentina 1969 sends one down and nobody up, 1970 three down and one up). Pure
 * functions over the tables; the caller applies the result (AI digest and the player's world alike, D31).
 */
public final class PyramidRollover {

    private PyramidRollover() {
    }

    /** The label of the season after the one starting in {@code year} on this country's calendar ("1966"; "1965-66"). */
    public static String nextSeasonLabel(int year, String countryDataId) {
        return SeasonCalendar.forSeason(year + 1, countryDataId).label();
    }

    /**
     * The members of every level for the season after the one starting in {@code year}.
     *
     * @param pyramidId the pyramid
     * @param year      the start year of the season that ended
     * @param tables    each level's final table, top first, by level number
     * @return each level's members: those that stay in table order, then the arrivals (promoted before relegated)
     */
    public static <T> Map<Integer, List<T>> next(String pyramidId, int year, Map<Integer, List<T>> tables) {
        return next(Pyramids.links(pyramidId), year, tables);
    }

    public static <T> Map<Integer, List<T>> next(List<PyramidSeason.Link> links, int year, Map<Integer, List<T>> tables) {
        return next(links, year, tables, null);
    }

    /**
     * ARGD-12: what the era says about going down when a link's {@code down} holds an {@code averages} mechanism (the
     * Argentine promedios): {@code relegation} NONE suspends it (1964-66: the system stayed in force, nobody went
     * down), AVERAGES applies it, PLACES takes the mechanism's count off the bottom places (null: nobody); {@code seasons}
     * is the era's {@code league.averageSeasons} (null: the mechanism's); {@code history} is a club's seasons at the
     * level, the season just played first (null: no averaging, the bottom places go).
     */
    public record Rules<T>(PostwarRules.Relegation relegation, Integer seasons,
            Function<T, List<PyramidSeason.SeasonRecord>> history) {
    }

    public static <T> Map<Integer, List<T>> next(List<PyramidSeason.Link> links, int year, Map<Integer, List<T>> tables,
            Rules<T> rules) {
        Map<Integer, List<T>> out = new LinkedHashMap<>();
        Map<Integer, List<T>> arrivals = new LinkedHashMap<>();
        Map<Integer, List<T>> leaving = new LinkedHashMap<>();
        for (Map.Entry<Integer, List<T>> e : tables.entrySet()) {
            arrivals.put(e.getKey(), new ArrayList<>());
            leaving.put(e.getKey(), new ArrayList<>());
        }
        for (PyramidSeason.Link l : links) {
            if (l.upper() == null || l.lower() == null || !l.holdsIn(year) || l.closed()
                    || (l.up("auto") == null && l.down("auto") == null && l.down("averages") == null)
                    || !tables.containsKey(l.upper())
                    || !tables.containsKey(l.lower())) {
                continue;
            }
            List<T> upper = tables.get(l.upper());
            List<T> lower = tables.get(l.lower());
            int ups = Math.min(PyramidSeason.count(l.up("auto"), 1), lower.size());
            int downs = Math.min(PyramidSeason.count(l.down("auto"), 1), upper.size() / 2);
            // ER66-06c: the counts move apart when the data says so (Argentina 1969: one down, nobody up; 1970: three
            // down, one up); every older link has equal counts, an exchange as before
            for (int i = 0; i < ups; i++) {
                leaving.get(l.lower()).add(lower.get(i));
                arrivals.get(l.upper()).add(lower.get(i));
            }
            List<T> goingDown = new ArrayList<>();
            if (l.down("auto") != null) {
                for (int i = 0; i < downs; i++) {
                    goingDown.add(upper.get(upper.size() - 1 - i));
                }
            } else if (l.down("averages") != null) {
                goingDown = averagesDown(l.down("averages"), upper, rules);
            }
            for (T row : goingDown) {
                leaving.get(l.upper()).add(row);
                arrivals.get(l.lower()).add(row);
            }
        }
        for (Map.Entry<Integer, List<T>> e : tables.entrySet()) {
            List<T> members = new ArrayList<>();
            for (T t : e.getValue()) {
                if (!leaving.get(e.getKey()).contains(t)) {
                    members.add(t);
                }
            }
            members.addAll(arrivals.get(e.getKey()));
            out.put(e.getKey(), members);
        }
        return out;
    }

    /** ARGD-12: the clubs an {@code averages} mechanism sends down under the era's word (none while NONE). */
    private static <T> List<T> averagesDown(PyramidSeason.Mechanism m, List<T> upper, Rules<T> rules) {
        PostwarRules.Relegation word = rules != null ? rules.relegation() : null;
        if (word == null || word == PostwarRules.Relegation.NONE) {
            return new ArrayList<>(); // no era word, or the era suspends going down: nobody moves
        }
        if (word == PostwarRules.Relegation.AVERAGES && rules.history() != null) {
            return PyramidSeason.averagesRelegated(m, upper, rules.history(), rules.seasons());
        }
        int n = Math.min(PyramidSeason.count(m, 1), upper.size() / 2);
        List<T> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(upper.get(upper.size() - 1 - i));
        }
        return out;
    }
}

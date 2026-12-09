package com.rndmodgames.futtoboru.engine.season;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
        Map<Integer, List<T>> out = new LinkedHashMap<>();
        Map<Integer, List<T>> arrivals = new LinkedHashMap<>();
        Map<Integer, List<T>> leaving = new LinkedHashMap<>();
        for (Map.Entry<Integer, List<T>> e : tables.entrySet()) {
            arrivals.put(e.getKey(), new ArrayList<>());
            leaving.put(e.getKey(), new ArrayList<>());
        }
        for (PyramidSeason.Link l : links) {
            if (l.upper() == null || l.lower() == null || !l.holdsIn(year) || l.closed()
                    || (l.up("auto") == null && l.down("auto") == null) || !tables.containsKey(l.upper())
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
            if (l.down("auto") != null) {
                for (int i = 0; i < downs; i++) {
                    T row = upper.get(upper.size() - 1 - i);
                    leaving.get(l.upper()).add(row);
                    arrivals.get(l.lower()).add(row);
                }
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
}

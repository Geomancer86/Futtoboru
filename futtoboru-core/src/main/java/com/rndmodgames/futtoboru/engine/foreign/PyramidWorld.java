package com.rndmodgames.futtoboru.engine.foreign;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.engine.season.PyramidRollover;
import com.rndmodgames.futtoboru.engine.season.Pyramids;

/**
 * C2-18d (D73): the digest's pyramid rollover. The background leagues of the manifest that name a {@code pyramid} level
 * (Argentina's Primera and Primera B, C, D) change members at the end of their calendar year through
 * {@link PyramidRollover} over the final tables of every level: the sourced 1965 and 1966 links promote clubs and
 * relegate none, so the Primera grows from 18 to 20. Pure functions of the seed, league and year, as
 * {@link ForeignLeagues} is.
 */
public final class PyramidWorld {

    private PyramidWorld() {
    }

    /**
     * The members of every level of a pyramid for the season after {@code year}: each level's final table of the season
     * starting in {@code year} (a title decided outside the table, the manifest's {@code titles}, first), rolled over
     * by the pyramid's links. Only the levels already running in {@code year} are in the result.
     *
     * @return level number to the club ids, those that stay in table order then the arrivals
     */
    public static Map<Integer, List<String>> rollover(String pyramidId, long seed, int year) {
        Map<Integer, List<String>> tables = new LinkedHashMap<>();
        for (ForeignLeagueManifest.Entry e : ForeignLeagues.pyramidLevels(pyramidId)) {
            if (e.firstYear() <= year) {
                tables.put(e.pyramid().level(), table(e, seed, year));
            }
        }
        return PyramidRollover.next(Pyramids.linksWithoutLoading(pyramidId), year, tables);
    }

    /** @return the clubs of a level's final table, best first, the title-holder of the manifest at the head */
    static List<String> table(ForeignLeagueManifest.Entry e, long seed, int year) {
        ForeignLeagues.Season s = ForeignLeagues.season(e.id(), seed, year);
        List<String> out = new ArrayList<>();
        for (ForeignLeagues.Row r : s.finalRows()) {
            out.add(r.club());
        }
        for (String c : s.clubs()) {
            if (!out.contains(c)) {
                out.add(c);
            }
        }
        String title = e.pyramid().titles().get(year);
        if (title != null && out.remove(title)) {
            out.add(0, title);
        }
        return out;
    }
}

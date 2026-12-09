package com.rndmodgames.futtoboru.engine.temporal;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.LongFunction;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;

/**
 * E-06: where a {@link Match#getOccasion()} comes from. A ground opening is a club's first home league match of the
 * season in which its ground opened (the ground's {@code opened} year, grounds.json, equals the season's start year);
 * a gala is an exhibition night ({@link ExhibitionArranger#attach}). Pure data, no random draws, so schedules and the
 * state hash do not move; a match without an occasion (and every older save) keeps {@code null}.
 */
public final class Occasions {

    public static final String GROUND_OPENING = "ground-opening";
    public static final String GALA = "gala";

    private Occasions() {
    }

    /** Marks the first dated home match of each club whose ground opened in {@code seasonStartYear}; returns the count. */
    public static int stampGroundOpenings(List<Match> matches, LongFunction<Club> clubs, int seasonStartYear) {
        Set<Long> done = new HashSet<>();
        int n = 0;
        List<Match> byDate = matches.stream()
                .filter(m -> m.getMatchDateTime() != null && m.getHomeClubId() != null)
                .sorted(java.util.Comparator.comparing(Match::getMatchDateTime)).toList();
        for (Match m : byDate) {
            Club home = clubs.apply(m.getHomeClubId());
            if (home == null || home.getStadium() == null || home.getStadium().getBuiltYear() == null
                    || home.getStadium().getBuiltYear() != seasonStartYear || !done.add(m.getHomeClubId())) {
                continue;
            }
            if (m.getOccasion() == null) {
                m.setOccasion(GROUND_OPENING);
                n++;
            }
        }
        return n;
    }
}

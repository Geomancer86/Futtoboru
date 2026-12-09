package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.FoundedLeague;

/**
 * PLAY65-01: a league the data founded before a career's start is built from its founders only within
 * {@link LeagueFoundingDay#FOUNDING_REACH_YEARS}: the earlier starts keep theirs, a 1965-66 start builds no Third
 * Division North (1921), Southern League (1894) or Irish League (1890) beside its pack's divisions.
 */
class FoundingReachTests {

    private static final LocalDateTime START_1892 = LocalDateTime.of(1892, 4, 1, 4, 0);
    private static final LocalDateTime START_1925 = LocalDateTime.of(1925, 4, 1, 4, 0);
    private static final LocalDateTime START_1965 = LocalDateTime.of(1965, 4, 1, 4, 0);

    private static FoundedLeague founded(String id, int year, int month, int day) {
        return new FoundedLeague(id, "england", LocalDateTime.of(year, month, day, 0, 0), List.of());
    }

    @Test
    void theEarlierStartsKeepTheirFoundedLeagues() {
        assertTrue(LeagueFoundingDay.withinReach(founded("scottish-league", 1890, 4, 30), START_1892));
        assertTrue(LeagueFoundingDay.withinReach(founded("irish-league", 1890, 3, 14), START_1925));
        assertTrue(LeagueFoundingDay.withinReach(founded("southern-league", 1894, 6, 1), START_1925));
    }

    @Test
    void a1965StartBuildsNoLeagueFromFoundersOfAnotherAge() {
        assertFalse(LeagueFoundingDay.withinReach(founded("football-league-third-north", 1921, 6, 1), START_1965));
        assertFalse(LeagueFoundingDay.withinReach(founded("southern-league", 1894, 6, 1), START_1965));
        assertFalse(LeagueFoundingDay.withinReach(founded("irish-league", 1890, 3, 14), START_1965));
    }
}

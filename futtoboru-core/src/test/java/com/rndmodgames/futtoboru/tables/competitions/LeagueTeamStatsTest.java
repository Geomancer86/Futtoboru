package com.rndmodgames.futtoboru.tables.competitions;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.tables.competitions.LeagueTeamStats.Col;

/** GP-08b: three matches (one fully counted, one with no record, one goals only) summed per club; "-" where unrecorded. */
class LeagueTeamStatsTest {

    @Test
    void sumsThreeMatchesAndLeavesUnrecordedStatsUnknown() {
        Club a = LeagueStatsDataTest.club(1, "Alpha", 101, "Adams");
        Club b = LeagueStatsDataTest.club(2, "Beta", 201, "Brown");
        Club c = LeagueStatsDataTest.club(3, "Gamma", 301, "Green");
        League l = new League();
        l.setLeagueClubs(new ArrayList<>(List.of(a, b, c)));
        // m1: Alpha 2-0 Beta, fully counted (T4 form: home values then away values, -1 = not counted)
        LeagueStatsDataTest.play(10, 0, a, b, 2, 0, 3000, List.of(101L, 101L));
        a.getPlayedMatches().get(0).setStats("T4:60,2,10,5,4,-1,3,-1,-1,2,-1,100,-1,-1,-1,-1,-1,-1,-1,"
                + "40,0,4,1,1,-1,5,-1,-1,3,-1,80,-1,-1,-1,-1,-1,-1,-1");
        // m2: Beta 1-1 Alpha, nothing stored
        LeagueStatsDataTest.play(11, 7, b, a, 1, 1, 2000, List.of(201L));
        // m3: Gamma 0-3 Alpha, goals only (an instant result)
        LeagueStatsDataTest.play(12, 14, c, a, 0, 3, 1000, List.of());
        c.getPlayedMatches().get(0).setStats(MatchStats.instant(0, 3).encode());
        a.getPlayedMatches().get(2).setAwayScorerIds(new ArrayList<>(List.of(101L, 101L, 101L)));

        List<LeagueTeamStats.Row> rows = LeagueTeamStats.of(l, LeagueStatsDataTest.TODAY);
        LeagueTeamStats.Row ra = rows.get(0);
        LeagueTeamStats.Row rb = rows.get(1);
        LeagueTeamStats.Row rc = rows.get(2);

        assertEquals(3, ra.value(Col.PLAYED));
        assertEquals(6, ra.value(Col.GOALS_FOR));
        assertEquals(1, ra.value(Col.GOALS_AGAINST));
        assertEquals(2, ra.value(Col.CLEAN_SHEETS));
        assertEquals(10, ra.value(Col.SHOTS), "only m1 counted shots");
        assertEquals(60, ra.value(Col.POSSESSION));
        assertEquals(100, ra.value(Col.PASSES));
        assertEquals(3, ra.value(Col.FOULS));
        assertEquals("-", ra.text(Col.CAUTIONS), "cautions are never stored");
        assertEquals(5, ra.topScorerGoals());

        assertEquals(1, rb.value(Col.GOALS_FOR));
        assertEquals(3, rb.value(Col.GOALS_AGAINST));
        assertEquals(0, rb.value(Col.CLEAN_SHEETS));
        assertEquals(3, rb.value(Col.SAVES));
        assertEquals(5, rb.value(Col.FOULS));

        assertEquals(1, rc.value(Col.PLAYED));
        assertEquals(0, rc.value(Col.GOALS_FOR));
        assertEquals(LeagueTeamStats.UNKNOWN, rc.value(Col.SHOTS), "a goals-only match counted no shots");
        assertEquals("-", rc.text(Col.SHOTS));
        assertEquals("-", rc.text(Col.POSSESSION));
        assertEquals("-", rc.text(Col.CORNERS));
        assertEquals(null, rc.topScorer());

        List<LeagueTeamStats.Row> bySaves = LeagueTeamStats.sorted(rows, Col.SAVES);
        assertEquals("Beta", bySaves.get(0).club().getName());
        assertEquals("Gamma", bySaves.get(2).club().getName(), "unknown sorts last");
    }
}

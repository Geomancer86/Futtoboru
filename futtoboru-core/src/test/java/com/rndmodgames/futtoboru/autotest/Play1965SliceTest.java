package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.season.Leagues;

/**
 * PLAY65-01: "the first playable Saturday in August 1965" and the weeks after. A 1965-66 career (Liverpool, seed
 * 1965) from its 1 April 1965 start, day by day to 30 September 1965 ({@link Career1965}): no exception or stall, the
 * League clubs play every dated fixture and the tables add up, the Charity Shield, League Cup rounds 1 and 2, the
 * Scottish League Cup sections (Scottish League clubs only) are played on their days, the FA Cup plays its first two
 * qualifying rounds in the background (FA-QUAL65: 4 and 18 September, non-League clubs), the laws and opt-in letters reach
 * the desk, AI clubs move in the market (D31) and every balance stays a finite number.
 */
@Tag("slow")
class Play1965SliceTest extends BaseTest {

    static final LocalDate LAST = LocalDate.of(1965, 9, 30);
    static Career1965 run;

    @BeforeAll
    static void play() {
        run = Career1965.start();
        assertEquals(LocalDate.of(1965, 4, 1), run.today(), "the career starts on 1 April 1965");
        run.playTo(LAST);
        System.out.println(run.report());
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    @Test
    void theSliceRunsWithoutAnExceptionOrAStall() {
        assertTrue(run.problems.isEmpty(), run.problems.toString());
        assertEquals(LAST.plusDays(1), run.today());
    }

    @Test
    void everyLeagueClubPlaysItsDatedFixtures() {
        assertEquals(List.of(), run.unplayedLeagueFixtures(LAST));
        List<String> idle = new ArrayList<>();
        for (League league : Leagues.all(run.game)) {
            if (league.getLeagueClubs() == null || league.getLeagueClubs().isEmpty()) {
                continue;
            }
            for (Club c : league.getLeagueClubs()) {
                // Scotland's League opens on 25 August, around the SLC's days; the Second Division's 19 rest in turn
                if (leagueMatches(c) < 3) {
                    idle.add(league.getName() + ": " + c.getName() + " " + leagueMatches(c));
                }
            }
        }
        assertEquals(List.of(), idle, "every League club has played its August and September fixtures");
        GameInvariants.tables("seed 1965, " + run.today(), run.game);
    }

    private static int leagueMatches(Club c) {
        int n = 0;
        for (Match m : c.getPlayedMatches()) {
            if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                    && !m.getMatchDateTime().toLocalDate().isBefore(LocalDate.of(1965, 8, 1))) {
                n++;
            }
        }
        return n;
    }

    @Test
    void theEarlyCupsArePlayedOnTheirDays() {
        assertEquals(1, run.played("fa-charity-shield"), "the Charity Shield: " + run.report());
        assertEquals(LocalDate.of(1965, 8, 14), run.firstPlayed.get("fa-charity-shield"));
        assertTrue(run.played("football-league-cup") >= 19, "League Cup round 1 (38 clubs) and round 2: "
                + run.playedByCompetition.get("football-league-cup"));
        assertTrue(run.playedByCompetition.get("football-league-cup").size() >= 2, "rounds 1 and 2 of the League Cup: "
                + run.playedByCompetition.get("football-league-cup"));
        // eight sections of four home and away (12 matches each) and one of five playing once (10)
        assertEquals(106, run.playedByCompetition.get("scottish-league-cup").getOrDefault("?", 0),
                "the nine Scottish League Cup sections: " + run.playedByCompetition.get("scottish-league-cup"));
        assertEquals(LocalDate.of(1965, 8, 14), run.firstPlayed.get("scottish-league-cup"));
        // FA-QUAL65 (re-pinned 0 -> 64 + replays): the FA Cup opens on 21 August and plays its first two qualifying
        // rounds in the background on 4 and 18 September (32 ties each, non-League clubs only)
        java.util.Map<String, Integer> fa = run.playedByCompetition.getOrDefault("fa-cup", java.util.Map.of());
        assertTrue(fa.getOrDefault("1", 0) >= 32 && fa.getOrDefault("2", 0) >= 32 && !fa.containsKey("3"),
                "FA Cup Q1 and Q2 by 30 September: " + fa);
        assertEquals(LocalDate.of(1965, 9, 4), run.firstPlayed.get("fa-cup"));
    }

    @Test
    void theCupsKeepToTheirOwnClubs() {
        List<String> strays = new ArrayList<>();
        java.util.Set<Long> leagueCup = new java.util.HashSet<>();
        for (Club c : run.game.getAllClubs()) {
            for (Match m : c.getPlayedMatches()) {
                String cup = m.getCompetitionId() == null ? null : cupDataId(m.getCompetitionId());
                if ("scottish-league-cup".equals(cup) && (c.getCountry() == null
                        || !"scotland".equals(c.getCountry().getDataId()))) {
                    strays.add(c.getName());
                }
                if ("football-league-cup".equals(cup)) {
                    leagueCup.add(c.getId());
                }
            }
        }
        assertEquals(List.of(), strays.stream().distinct().toList(),
                "PLAY65-01: only Scottish League clubs in the Scottish League Cup");
        assertTrue(leagueCup.size() <= 83, "83 clubs entered the League Cup, not " + leagueCup.size());
    }

    private static String cupDataId(Long id) {
        for (com.rndmodgames.futtoboru.data.Competition c : run.game.getAllCups()) {
            if (id.equals(c.getId())) {
                return c.getDataId();
            }
        }
        return null;
    }

    @Test
    void theLawsAndOptInLettersReachTheDesk() {
        assertTrue(run.lawsLetter(), "the Laws of 1965-66 letter (START65-13)");
        assertTrue(run.optInLetter(), "the League Cup opt-in letter (START65-12)");
    }

    @Test
    void aiClubsMoveInTheMarket() {
        assertFalse(run.aiContractMoves().isEmpty(), "an AI club signs a man or gives a new contract (D31)");
    }
}

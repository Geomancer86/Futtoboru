package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;

/**
 * GATE65-01: a 1965-66 career ({@link Career1965}, seed 1965) from 1 April to 30 September 1965: every club (the
 * player's and the AI's, D31) that played a League match at home books a gate; the away club of a cup tie at a home
 * ground is paid its share of the gate after expenses.
 */
@Tag("slow")
class Gate65SliceTest extends BaseTest {

    static Career1965 run;

    @BeforeAll
    static void play() {
        run = Career1965.start();
        run.playTo(LocalDate.of(1965, 9, 30));
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    private static MatchIncome entry(Club club, Match m) {
        for (MatchIncome i : club.getMatchIncomes()) {
            if (m.getId().equals(i.getMatchId())) {
                return i;
            }
        }
        return null;
    }

    @Test
    void everyClubThatPlayedAtHomeInTheLeagueBookedAGate() {
        List<String> missing = new ArrayList<>();
        int homes = 0;
        for (Club c : run.game.getAllClubs()) {
            for (Match m : c.getPlayedMatches()) {
                if (m.getMatchType() == null || m.getMatchType() != Match.LEAGUE_MATCH
                        || !c.getId().equals(m.getHomeClubId())
                        || m.getMatchDateTime().toLocalDate().isBefore(LocalDate.of(1965, 8, 1))) {
                    continue;
                }
                homes++;
                MatchIncome i = entry(c, m);
                if (i == null || i.getTicketRevenue().signum() <= 0) {
                    missing.add(c.getName() + " " + m.getMatchDateTime().toLocalDate());
                }
            }
        }
        assertTrue(homes > 100, "home League matches played: " + homes);
        assertEquals(List.of(), missing.size() > 10 ? missing.subList(0, 10) : missing,
                "home League matches without gate income: " + missing.size() + " of " + homes);
    }

    @Test
    void theAwayClubOfACupTieIsPaidItsShare() {
        int tested = 0;
        List<String> unpaid = new ArrayList<>();
        for (Club home : run.game.getAllClubs()) {
            for (Match m : home.getPlayedMatches()) {
                if (m.getMatchType() == null || m.getMatchType() != Match.CUP_MATCH
                        || !home.getId().equals(m.getHomeClubId()) || m.isContinental()) {
                    continue;
                }
                MatchIncome h = entry(home, m);
                if (h == null || h.getLeagueLevy().signum() <= 0) {
                    continue; // neutral ground, charity or the like: no home-ground rule ran
                }
                tested++;
                Club away = run.game.getAllClubs().stream().filter(c -> c.getId().equals(m.getAwayClubId()))
                        .findFirst().orElseThrow();
                MatchIncome a = entry(away, m);
                if (a == null || a.getVisitorsShare().signum() <= 0) {
                    unpaid.add(home.getName() + " v " + away.getName());
                }
            }
        }
        assertTrue(tested > 0, "cup ties at a home ground by 30 Sep 1965");
        assertEquals(List.of(), unpaid);
    }
}

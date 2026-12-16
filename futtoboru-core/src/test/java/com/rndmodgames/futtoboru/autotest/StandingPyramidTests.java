package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-STANDING65 (D31): a club's standing ("leading", "middling", "small") is its size among every club of its
 * country's pyramid, not only its own division: Liverpool 1965-66 sat 13th of 22 by size in Division One and got
 * "small" (a wage band topping out at 25 pounds); a small Division Four club still does; 1888 stays as it was.
 */
@Tag("slow") // D111: 8 s, over the 2 s of a per-merge test
class StandingPyramidTests extends BaseTest {

    private static double size(Club c) {
        return (c.getStadium() != null && c.getStadium().getCapacity() != null ? c.getStadium().getCapacity() : 0)
                + 20.0 * BookMoney.balancePounds(c).doubleValue();
    }

    @Test
    void liverpool1965IsNoSmallClubAndADivisionFourClubIs() {
        Career1965 run = Career1965.start();
        try {
            SaveGame game = run.game;
            Club own = game.getCurrentClub();
            LocalDate day = LocalDate.of(1965, 8, 10);
            String standing = CommitteeManager.standingNow(game, own);
            System.out.println("STANDING65 " + own.getName() + " " + standing + " max "
                    + DatabaseLoader.getInstance().getRecruitmentData().band(standing, day).weeklyMax());
            assertNotEquals("small", standing, "Liverpool is a Division One club");
            Club smallest = null;
            for (League l : Leagues.all(game)) {
                if (Leagues.levelOf(game, l) == 4 && l.getLeagueClubs() != null) {
                    for (Club c : l.getLeagueClubs()) {
                        if (smallest == null || size(c) < size(smallest)) {
                            smallest = c;
                        }
                    }
                }
            }
            System.out.println("STANDING65 smallest div4 " + smallest.getName() + " "
                    + CommitteeManager.standingNow(game, smallest));
            assertEquals("small", CommitteeManager.standingNow(game, smallest));
        } finally {
            Career1965.finish();
        }
    }

    @Test
    void the1888LeagueKeepsItsThirds() {
        com.rndmodgames.futtoboru.engine.EngineTestWorld world = new com.rndmodgames.futtoboru.engine.EngineTestWorld(
                new com.rndmodgames.futtoboru.game.Futtoboru(1888L), 12);
        world.league.setDataId("football-league");
        world.league.setLevel(1);
        SaveGame game = world.game;
        for (int i = 0; i < world.clubs.size(); i++) {
            world.club(i).setClubBalance(java.math.BigDecimal.valueOf(10 + 7 * i));
        }
        League league = world.league;
        int n = league.getLeagueClubs().size();
        for (Club c : league.getLeagueClubs()) {
            int rank = 1;
            for (Club o : league.getLeagueClubs()) {
                if (o != c && size(o) > size(c)) {
                    rank++;
                }
            }
            String old = rank * 3 <= n ? "leading" : rank * 3 <= 2 * n ? "middling" : "small";
            assertEquals(old, CommitteeManager.standingNow(game, c), c.getName());
        }
    }
}

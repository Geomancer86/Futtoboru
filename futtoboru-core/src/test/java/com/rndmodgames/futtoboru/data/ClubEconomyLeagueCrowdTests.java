package com.rndmodgames.futtoboru.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.DatabaseLoader;

/** CAL-GATE65b: the League crowd curve on members' money; a club with neither curve nor crowd keeps the ground's share. */
class ClubEconomyLeagueCrowdTests extends com.rndmodgames.futtoboru.BaseTest {

    @Test
    void curveFollowsMembersMoneyAndLevelAndIsOffWithoutData() {
        ClubEconomy none = ClubEconomy.defaults("league");
        assertEquals(0, none.leagueCrowd(BigDecimal.valueOf(50000), 1), "no curve: the older rule stands");

        ClubEconomy e = ClubEconomy.defaults("league");
        e.setLeagueCrowd(2.0, 0.5, new double[] { 1.0, 0.5 });
        assertEquals(200, e.leagueCrowd(BigDecimal.valueOf(10000), 1), 1e-9);
        assertEquals(100, e.leagueCrowd(BigDecimal.valueOf(10000), 2), 1e-9);
        assertEquals(200, e.leagueCrowd(BigDecimal.valueOf(10000), 3), 1e-9, "past the list: factor 1");
        assertEquals(0, e.leagueCrowd(null, 1), "a club without members' money keeps the older rule");

        Club c = new Club();
        c.setSubscriptions(BigDecimal.valueOf(10000));
        assertEquals(200, e.forClub(c).leagueCrowd(c.getSubscriptions(), 1), 1e-9, "the club's copy keeps the curve");
    }

    @Test
    void the1888LeagueClubDrawsItsOwnCrowdAndNoCurveWithoutMembersMoney() {
        ClubEconomy old = ClubEconomy.forStanding(DatabaseLoader.getInstance().getEconomies(1888, false), "league");
        // CAL-GATE88: the row switches on the own-crowd rule; no 1888 club has members' money, so the curve adds nothing
        Club c = new Club();
        assertEquals(0, old.leagueCrowdOf(c, 1), 1e-9, "no crowd of its own: the ground's share stands");
        c.setLeagueCrowdAverage(4000);
        assertEquals(4000, old.leagueCrowdOf(c, 1), 1e-9, "a founder draws its own following");
    }

    @Test
    void the1965OtherRowCarriesTheScottishCurveAndStays1888Flat() {
        ClubEconomy other = ClubEconomy.forStanding(DatabaseLoader.getInstance().getEconomies(1965, false), "other");
        // CAL-GATE65c: Rangers' members' money (26,200 pounds) draws a big crowd, a tiny Second Division club a small one
        double big = other.leagueCrowd(BigDecimal.valueOf(26200), 1);
        double small = other.leagueCrowd(BigDecimal.valueOf(2900), 2);
        org.junit.jupiter.api.Assertions.assertTrue(big > 10000 && big < 30000, "Rangers-size crowd: " + big);
        org.junit.jupiter.api.Assertions.assertTrue(small > 1000 && small < 4000, "Berwick-size crowd: " + small);
        ClubEconomy old = ClubEconomy.forStanding(DatabaseLoader.getInstance().getEconomies(1890, false), "other");
        assertEquals(0, old.leagueCrowd(BigDecimal.valueOf(26200), 1), "1890: the Scottish gates stay on the older rule");
    }
}

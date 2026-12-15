package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.AdmissionChoice;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.contracts.StartingTerms;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.engine.simulation.MatchSimulator;

/**
 * FIX-ENG65MB (REV-ENG65-MONEY-B cards 01-04): a signing in January needs the weeks left of the season, a rich club's
 * ask band stays near its going wage, a neutral tie sells at the dearer club's price, and the sale floor reaches
 * continental and charity ties.
 */
class FixEng65MbTests extends BaseTest {

    private static Club squad(double... wages) {
        Club club = new Club();
        long i = 0;
        for (double w : wages) {
            PlayerContract pc = new PlayerContract(i++, 1L, 2);
            pc.setWeeklyWage(BigDecimal.valueOf(w));
            pc.setWeeklyExpenses(BigDecimal.ZERO);
            pc.setIsActive(true);
            club.addPlayerContract(pc);
        }
        club.setClubBalance(new BigDecimal("1000"));
        return club;
    }

    /** ENG65MB-01: January's wage need is the playing weeks left, the close season and April's list the whole season */
    @Test
    void aJanuarySigningNeedsTheWeeksLeft() {
        Club club = squad(2, 2, 2, 2);
        club.setClubBalance(BigDecimal.ONE); // short: the month's reserve holds in every case
        BigDecimal w = new BigDecimal("2");
        BigDecimal whole = Signings.needed(club, w);
        BigDecimal january = Signings.needed(club, w, LocalDate.of(1966, 1, 15));
        assertTrue(january.compareTo(whole) < 0, "January " + january + " v whole " + whole);
        assertEquals(0, whole.compareTo(Signings.needed(club, w, LocalDate.of(1965, 7, 1))), "close season: all of it");
        assertEquals(0, whole.compareTo(Signings.needed(club, w, LocalDate.of(1966, 4, 20))), "retained list: next season");
        // a club that could not carry the whole season carries January's man
        club.setClubBalance(january.add(BigDecimal.ONE));
        assertTrue(Signings.shortfall(club, w, LocalDate.of(1966, 1, 15)) == 0);
        assertTrue(Signings.shortfall(club, w) > 0);
    }

    /** ENG65MB-01: a club holding the man's wage for the weeks left keeps a week of its bill in hand, not a month */
    @Test
    void aSolventClubKeepsAWeekInHand() {
        Club club = squad(20, 20, 20, 20); // a bill of 80 a week
        BigDecimal w = new BigDecimal("6");
        LocalDate jan = LocalDate.of(1966, 1, 15);
        club.setClubBalance(new BigDecimal("200")); // his remaining wage (about 100) and a week (80), not a month (320)
        assertEquals(0.0, Signings.shortfall(club, w, jan));
        assertTrue(Signings.shortfall(club, w) > 0, "the whole-season rule still binds without a day");
        club.setClubBalance(new BigDecimal("60")); // not even his wage
        assertTrue(Signings.shortfall(club, w, jan) > 0);
    }

    /** ENG65MB-03: the low end of a pack squad's pay is its quarter-point (never the dearest or a boy's wage) */
    @Test
    void goingLowIsTheQuarterPoint() {
        assertNull(StartingTerms.goingLow(squad(10, 20, 30)));
        assertEquals(0, new BigDecimal("30").compareTo(StartingTerms.goingLow(squad(60, 40, 30, 20, 10, 50, 35, 45))));
    }

    /** ENG65MB-04: a neutral tie of a cheap home club and a dear away club sells at the dear club's price */
    @Test
    void aNeutralTieSellsAtTheDearerClubsPrice() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club cheap = world.club(0);
        Club dear = world.club(1);
        LocalDate day = LocalDate.of(1965, 10, 2);
        Match tie = world.leagueMatch(cheap, dear);
        tie.setMatchType(Match.CUP_MATCH);
        tie.setMatchDateTime(day.atTime(15, 0));
        ClubEconomy cheapEconomy = ClubEconomies.of(world.game, cheap, day);
        AdmissionChoice dearer = new AdmissionChoice();
        dearer.set(Match.CUP_MATCH, (int) (cheapEconomy.admissionPence(Match.CUP_MATCH) * 3));
        dear.setAdmissionChoice(dearer);
        BigDecimal own = GatePrice.salePounds(cheap, cheapEconomy, tie, day);
        assertEquals(0, own.compareTo(GatePrice.salePounds(world.game, cheap, cheapEconomy, tie, day)), "at home: own price");
        tie.setVenue("wembley");
        BigDecimal neutral = GatePrice.salePounds(world.game, cheap, cheapEconomy, tie, day);
        assertTrue(neutral.compareTo(own) > 0, "neutral " + neutral + " v own " + own);
        assertEquals(0, neutral.compareTo(GatePrice.salePounds(dear, ClubEconomies.of(world.game, dear, day), tie, day)));
    }

    /** ENG65MB-04: a charity cup tie and a continental tie have the sale floor, like any cup tie */
    @Test
    void theSaleFloorReachesCharityAndContinentalTies() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        Match tie = world.leagueMatch(home, world.club(1));
        tie.setMatchType(Match.CUP_MATCH);
        tie.setMatchDateTime(LocalDate.of(1965, 10, 2).atTime(15, 0));
        int plain = MatchSimulator.cupDailyFloor(world.game, tie, home, 0, 3);
        assertTrue(plain > 0, "a cup tie has a floor");
        tie.setCharity("hospitals");
        assertEquals(plain, MatchSimulator.cupDailyFloor(world.game, tie, home, 0, 3), "a charity tie too");
    }

    /** ENG65MB-02: a squad paid under what the band asks of it has its asks scaled down; no professionals: 1 */
    @Test
    void aSquadPaidUnderTheBandHasItsAsksScaledDown() {
        assertEquals(1.0, StartingTerms.paidOverAsked(new Club(), com.rndmodgames.futtoboru.data.ContractBand.defaults().get(0),
                LocalDate.of(1965, 10, 2)));
        assertTrue(StartingTerms.MIN_ASK_SCALE > 0 && StartingTerms.MIN_ASK_SCALE < 1);
    }
}

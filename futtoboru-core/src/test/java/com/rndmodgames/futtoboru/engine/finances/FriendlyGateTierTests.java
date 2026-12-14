package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Currency;
import com.rndmodgames.futtoboru.data.FriendlyTerms;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;

/**
 * FIX-FRGATE (D85, D31): why a January 1967 Argentine friendly takes about m$n 30 a head against a m$n 80 League
 * admission: it is a rule (the friendly is charged the League's dated m$n 80, then the visitors take their agreed 50% share or guarantee off the gate), not a slip.
 * The 1967 table has no row of its own: 1966's m$n 80 is carried forward.
 */
class FriendlyGateTierTests extends BaseTest {

    private static final LocalDate DAY = LocalDate.of(1967, 1, 14);

    @AfterEach
    void clear() {
        BookMoney.useDay(null);
    }

    private static Club argentine(Club club) {
        Country c = new Country();
        c.setDataId("argentina");
        c.setCurrency(new Currency("m$n", "ARS", new BigDecimal("11.45"), null));
        club.setCountry(c);
        club.setBookCurrency("ars-mn");
        return club;
    }

    /** the 1967 economy.json "league" row: the 1888-89 ladder carried over (League 4, friendly 3, steps 2-6) */
    private static ClubEconomy carriedOver() {
        ClubEconomy e = ClubEconomy.defaults("league");
        e.setLeagueAdmissionPence(4);
        e.setCupAdmissionPence(4);
        e.setFriendlyAdmissionPence(3);
        e.setAdmissionSteps(new double[] { 2, 3, 4, 6 });
        return e;
    }

    @Test
    void the1967TableCarries1966sPriceAndAFriendlyPaysTheLeagueFloor() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = argentine(world.club(0));
        Match league = world.leagueMatch(home, world.club(1));
        league.setMatchDateTime(DAY.atTime(17, 0));
        Match friendly = world.leagueMatch(home, world.club(1));
        friendly.setMatchType(Match.FRIENDLY_MATCH);
        friendly.setMatchDateTime(DAY.atTime(17, 0));
        ClubEconomy economy = carriedOver();
        BookMoney.useDay(DAY);
        BigDecimal leaguePrice = BookMoney.toBooks(home, GatePrice.tablePounds(home, economy, league, DAY));
        BigDecimal friendlyPrice = BookMoney.toBooks(home, GatePrice.tablePounds(home, economy, friendly, DAY));
        assertEquals(0, new BigDecimal("80").compareTo(leaguePrice.setScale(0, java.math.RoundingMode.HALF_UP)),
                "the 1966 row, carried through January 1967");
        assertEquals(0, new BigDecimal("80").compareTo(friendlyPrice.setScale(0, java.math.RoundingMode.HALF_UP)), "got " + friendlyPrice
                + ": the friendly tier (3/4 = 60) is floored at the League's dated price");
        // and the visitors then take their share (G-13, 50%) off the gate: about m$n 40 a head (less on a bigger agreed share) stays at home
        BigDecimal gate = friendlyPrice.multiply(new BigDecimal(1000));
        BigDecimal take = new FriendlyTerms(0, 50).take(gate);
        assertEquals(0, gate.divide(new BigDecimal(2)).compareTo(take));
    }

    @Test
    void theGateLineSaysAFriendlyHasItsOwnTier() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = argentine(world.club(0));
        Match friendly = world.leagueMatch(home, world.club(1));
        friendly.setMatchType(Match.FRIENDLY_MATCH);
        friendly.setMatchDateTime(LocalDateTime.of(1967, 1, 14, 17, 0));
        assertEquals("", GateNote.priceWhy(home, friendly), "no price charged yet");
        friendly.setAdmissionCharged(new BigDecimal("0.125"));
        String why = GateNote.priceWhy(home, friendly);
        assertFalse(why.isEmpty());
        assertTrue(why.contains("friendly"), why);
    }
}

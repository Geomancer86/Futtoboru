package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.simulation.DarkStops;

/**
 * FIX-UNPLAYED90 (D31): the daily side check takes a fixture voided for bad light and rearranged (ENG-DARKSTOP) as
 * legitimately unplayed on its day (Grimsby Town v Newcastle West End, 29 Nov 1890, seed 1888, replayed 1 Dec), and
 * still flags a match simply left in the lists.
 */
class DarkVoidInvariantTests {

    private static final LocalDate DAY = LocalDate.of(1890, 11, 29);

    private static Match voided() {
        Match m = new Match();
        m.setIsPlayed(false);
        m.setMatchDateTime(LocalDate.of(1890, 12, 1).atTime(15, 0));
        m.setPostponedFrom(DAY.atTime(15, 0));
        m.setPostponedWhy(DarkStops.WHY);
        m.setDarkVoids(1);
        m.setDarkVoidMinute(78);
        return m;
    }

    @Test
    void aFixtureVoidedForBadLightAndRearrangedIsNotLeftUnplayed() {
        assertTrue(GameInvariants.voidedForDarkness(voided(), DAY));
    }

    @Test
    void theJourneyToAVoidedMatchIsAnExplainedPayment() {
        com.rndmodgames.futtoboru.data.Club away = new com.rndmodgames.futtoboru.data.Club();
        away.setId(7L);
        Match m = voided();
        m.setAwayClubId(7L);
        m.setHomeClubId(8L);
        away.getScheduledMatches().add(m);
        com.rndmodgames.futtoboru.data.ClubExpenses fare = new com.rndmodgames.futtoboru.data.ClubExpenses();
        fare.setPeriodStart(DAY.atTime(15, 0));
        fare.setPeriodEnd(DAY.atTime(15, 0));
        fare.setOtherExpenses(new java.math.BigDecimal("10.5"));
        assertTrue(GameInvariants.travelOrFamousFriendly(away, fare));
        fare.setPeriodStart(DAY.plusDays(3).atTime(15, 0));
        assertFalse(GameInvariants.travelOrFamousFriendly(away, fare));
    }

    @Test
    void aMatchStillOnItsDayOrNeverVoidedIsFlagged() {
        Match onDay = voided();
        onDay.setMatchDateTime(DAY.atTime(15, 0));
        assertFalse(GameInvariants.voidedForDarkness(onDay, DAY));
        Match frost = voided();
        frost.setPostponedWhy("frost");
        frost.setDarkVoids(null);
        frost.setDarkVoidMinute(null);
        assertFalse(GameInvariants.voidedForDarkness(frost, DAY));
    }
}

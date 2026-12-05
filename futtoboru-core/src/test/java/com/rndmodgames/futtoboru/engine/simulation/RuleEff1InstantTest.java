package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.injuries.MatchInjuries;

/**
 * RULE-EFF1 on the instant result (Classic): pushing a penalty offence from 1893 gives a few more kicks; dangerous play
 * a foul from 1892 a few fewer knocks. The other 1889-1893 laws have nothing to act on there (no appeals, restarts,
 * pitch or ball; a kick is one draw with no rebound): see the era events' notes.
 */
class RuleEff1InstantTest {

    @Test
    void pushingRaisesTheChanceOfAKickFrom1893() {
        double before = PenaltyKicks.awardPerHalf(LocalDate.of(1893, 8, 31), "football-league");
        double after = PenaltyKicks.awardPerHalf(LocalDate.of(1893, 9, 1), "football-league");
        assertEquals(PenaltyKicks.AWARD_PER_HALF, before, 1e-12, "1892-93: the 1891 offences only");
        assertEquals(PenaltyKicks.AWARD_PER_HALF * (1 + PenaltyKicks.PUSHING_SHARE), after, 1e-12);
        assertTrue(after > before);
        assertEquals(PenaltyKicks.AWARD_PER_HALF, PenaltyKicks.awardPerHalf(null, null), 1e-12);
    }

    @Test
    void dangerousPlayCutsKnocksFrom1892() {
        assertEquals(1.0, MatchInjuries.lawKnockFactor(LocalDate.of(1892, 8, 31)), 1e-12);
        assertEquals(MatchInjuries.DANGEROUS_PLAY_KNOCK_FACTOR, MatchInjuries.lawKnockFactor(LocalDate.of(1892, 9, 1)),
                1e-12);
        assertEquals(1.0, MatchInjuries.lawKnockFactor(null), 1e-12);
        assertTrue(MatchInjuries.DANGEROUS_PLAY_KNOCK_FACTOR < 1);
    }
}

package com.rndmodgames.futtoboru.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/** TAC-LAB-01a: the lab's paired noise band, dominance rule, CAL-66 label and club-set parsing (no matches played). */
class TacticsLabStatsTest {

    @Test
    void pairedBandNeedsTwoRoundsAndShrinksWithAgreement() {
        assertEquals(Double.POSITIVE_INFINITY, TacticsLab.band(new double[] { 3 }));
        assertEquals(0.0, TacticsLab.band(new double[] { 1, 1, 1, 1 }), 1e-12);
        assertTrue(TacticsLab.band(new double[] { 3, -3, 3, -3 }) > 2.0);
    }

    @Test
    void dominantOnlyWhenEveryOpponentIsBeatenBeyondTheBand() {
        double[] clear = { 2, 2, 3, 2 };
        double[] lucky = { 3, -3, 3, -2 };
        assertTrue(TacticsLab.dominant(List.of(clear, clear)));
        assertFalse(TacticsLab.dominant(List.of(clear, lucky)), "one side holds it within the noise");
        assertFalse(TacticsLab.dominant(List.of(clear, new double[] { 3 })), "one round proves nothing");
        assertFalse(TacticsLab.dominant(List.of()));
    }

    @Test
    void calibratedOnlyInsideTheCal66Band() {
        double[] england1965 = TacticsLab.bandFor("england", 1965);
        assertNotNull(england1965);
        assertNull(TacticsLab.bandFor("england", 1888), "no CAL-66 band before 1965");
        TacticsLab.Eval in = eval(100, 315, 53, 22);
        assertEquals(TacticsLab.CALIBRATED, TacticsLab.calibration(in, england1965));
        assertEquals(TacticsLab.UNCALIBRATED, TacticsLab.calibration(eval(100, 500, 53, 22), england1965));
        assertEquals(TacticsLab.UNCALIBRATED, TacticsLab.calibration(in, null));
    }

    @Test
    void clubListDropsAllAndBlanks() {
        assertEquals(List.of(), TacticsLab.Config.clubList("ALL"));
        assertEquals(List.of(), TacticsLab.Config.clubList(" "));
        assertEquals(List.of("Everton", "Stoke"), TacticsLab.Config.clubList("Everton, ,Stoke"));
    }

    private static TacticsLab.Eval eval(int matches, int goals, int homeWins, int draws) {
        TacticsLab.Eval e = new TacticsLab.Eval("b", null, 2);
        e.matches = matches;
        e.goals = goals;
        e.homeWins = homeWins;
        e.draws = draws;
        return e;
    }
}

package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.InstantMatchEngine;

/**
 * CAL-ET: extra time follows the match's own scoring rate for thirty minutes (the dated era rows), not a flat 30 %
 * one-goal coin per side (which left ~58 % of ties level).
 */
class ExtraTimeRateTests {

    /** P(both sides score the same) for two Poisson sides. */
    private static double levelChance(double a, double b) {
        double sum = 0;
        double pa = Math.exp(-a);
        double pb = Math.exp(-b);
        for (int k = 0; k < 20; k++) {
            sum += pa * pb;
            pa *= a / (k + 1);
            pb *= b / (k + 1);
        }
        return sum;
    }

    /** The share of level 0-0 matches still level after extra time on {@code day}, over {@code n} seeded ties. */
    private static double stillLevel(LocalDate day, int n) {
        RandomSource root = RandomSource.seeded(1965L);
        int level = 0;
        for (int i = 0; i < n; i++) {
            Match m = new Match();
            m.setId((long) i + 1);
            m.setHomeGoals(0);
            m.setAwayGoals(0);
            m.setMatchDateTime(day.atTime(15, 0));
            CupBracketManager.playExtraTime(null, m, root);
            assertTrue(Boolean.TRUE.equals(m.getExtraTime()));
            if (m.getHomeGoals().equals(m.getAwayGoals())) {
                level++;
            }
        }
        return (double) level / n;
    }

    @Test
    void postWarExtraTimeIsAThirdOfTheEraRate() {
        LocalDate day = LocalDate.of(1966, 1, 22);
        double[] et = InstantMatchEngine.levelMeans(day, null, null, 30, false);
        double[] full = InstantMatchEngine.levelMeans(day, null, null, 90, false);
        assertEquals((full[0] + full[1]) / 3, et[0] + et[1], 1e-9);
        assertTrue(et[0] > et[1], "the home side keeps its edge");
        double[] neutral = InstantMatchEngine.levelMeans(day, null, null, 30, true);
        assertEquals(neutral[0], neutral[1], 1e-9);
        // ~2.9 goals a game in ninety minutes, about one in thirty
        assertTrue(et[0] + et[1] > 0.8 && et[0] + et[1] < 1.2, "post-war extra time goals " + (et[0] + et[1]));
    }

    @Test
    void replayShareAfterExtraTimeFollowsTheScoringRate() {
        LocalDate day = LocalDate.of(1966, 1, 22);
        double[] et = InstantMatchEngine.levelMeans(day, null, null, 30, false);
        double expected = levelChance(et[0], et[1]);
        double share = stillLevel(day, 20000);
        assertEquals(expected, share, 0.015, "still level after extra time");
        assertTrue(share < 0.52, "the flat 30 % coin left ~58 % level; now " + share);
    }

    @Test
    void anEighteenEightiesDayPlaysTheEngineOwnRate() {
        LocalDate day = LocalDate.of(1889, 3, 30);
        double[] et = InstantMatchEngine.levelMeans(day, null, null, 30, false);
        // CAL-00: 2.1 a side away, home edge 1.18, no era row and no law factor before 1898
        assertEquals(2.1 * 1.18 / 3, et[0], 1e-9);
        assertEquals(2.1 / 3, et[1], 1e-9);
        double share = stillLevel(day, 20000);
        assertEquals(levelChance(et[0], et[1]), share, 0.015);
    }

    @Test
    void extraTimeIsSeeded() {
        Match a = new Match();
        Match b = new Match();
        for (Match m : new Match[] { a, b }) {
            m.setId(42L);
            m.setHomeGoals(1);
            m.setAwayGoals(1);
            m.setMatchDateTime(LocalDateTime.of(1966, 1, 22, 15, 0));
        }
        CupBracketManager.playExtraTime(null, a, RandomSource.seeded(9L));
        CupBracketManager.playExtraTime(null, b, RandomSource.seeded(9L));
        assertEquals(a.getHomeGoals(), b.getHomeGoals());
        assertEquals(a.getAwayGoals(), b.getAwayGoals());
    }
}

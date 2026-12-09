package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Player;

/**
 * RES-02: match fitness. A man who played lately is match fit; days without a game (inside the season) cost it down to
 * a floor; a man short of it pays more condition for a match; a game puts it back.
 */
class MatchFitnessTests {

    private static final LocalDate DAY = LocalDate.of(1888, 11, 17);

    private static Player lastPlayed(LocalDate day) {
        Player p = new Player();
        p.setLastGameOn(day != null ? day.atStartOfDay() : null);
        return p;
    }

    @Test
    void aManWhoPlayedLatelyIsMatchFit() {
        assertEquals(100, MatchFitness.of(lastPlayed(DAY.minusDays(7)), DAY));
        assertEquals(100, MatchFitness.of(lastPlayed(DAY.minusDays(MatchFitness.SHARP_DAYS)), DAY));
        assertEquals(1.0, MatchFitness.matchCostFactor(lastPlayed(DAY.minusDays(7)), DAY));
        assertEquals("match_fitness_5", MatchFitness.wordKey(100));
    }

    @Test
    void daysWithoutAGameCostItDownToTheFloor() {
        double fourteen = MatchFitness.of(lastPlayed(DAY.minusDays(14)), DAY);
        double thirty = MatchFitness.of(lastPlayed(DAY.minusDays(30)), DAY);
        assertEquals(100 - MatchFitness.RUST_PER_DAY * 4, fourteen, 1e-9);
        assertTrue(thirty < fourteen);
        assertEquals(MatchFitness.FLOOR, MatchFitness.of(lastPlayed(DAY.minusDays(70)), DAY));
        assertEquals(1 + MatchFitness.RUST_COST, MatchFitness.matchCostFactor(lastPlayed(DAY.minusDays(70)), DAY),
                1e-9);
        double mid = MatchFitness.matchCostFactor(lastPlayed(DAY.minusDays(20)), DAY);
        assertTrue(mid > 1 && mid < 1 + MatchFitness.RUST_COST, "in between: " + mid);
        assertEquals("match_fitness_1", MatchFitness.wordKey(MatchFitness.FLOOR));
    }

    @Test
    void onlyTheSeasonCountsAndNoHistoryIsFit() {
        assertEquals(100, MatchFitness.of(lastPlayed(null), DAY), "no game on record: taken as fit");
        assertEquals(0, MatchFitness.daysWithoutGame(lastPlayed(null), DAY));
        // a man whose last game was in April counts from 1 September only
        assertEquals(10, MatchFitness.daysWithoutGame(lastPlayed(LocalDate.of(1889, 4, 20)),
                LocalDate.of(1889, 9, 11)));
        assertEquals(0, MatchFitness.daysWithoutGame(lastPlayed(LocalDate.of(1889, 4, 20)),
                LocalDate.of(1889, 7, 1)), "the summer counts nothing");
        assertNull(MatchFitness.seasonStart(LocalDate.of(1889, 6, 1)));
        assertEquals(LocalDate.of(1888, 9, 1), MatchFitness.seasonStart(LocalDate.of(1889, 2, 1)));
    }

    @Test
    void aGamePutsItBack() {
        Player p = lastPlayed(DAY.minusDays(40));
        assertTrue(MatchFitness.of(p, DAY) < 100);
        MatchFitness.played(p, DAY);
        assertEquals(DAY.atStartOfDay(), p.getLastGameOn());
        assertEquals(100, MatchFitness.of(p, DAY.plusDays(7)));
        // stars and words follow the same cuts (D46)
        assertTrue(MatchFitness.stars(100).hi() >= MatchFitness.stars(MatchFitness.FLOOR).hi());
    }
}

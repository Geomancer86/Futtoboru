package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.report.MatchWhy;

/** MOR-03: the eleven's spirits as a small side factor of the instant result, and the why it gives. */
class SpiritsResultTests {

    private static final int SEEDS = 1000;

    private static Club home() {
        return MatchEngineContractTests.club(1, 100, 13);
    }

    private static Club away() {
        return MatchEngineContractTests.club(2, 200, 12);
    }

    private static MatchFixture fixture(String key, Club home, Club away) {
        return new MatchFixture(key, home, away, LocalDateTime.of(1888, 9, 8, 15, 30), MatchWeather.DRY, false,
                MatchEngineContractTests.sheet(home), MatchEngineContractTests.sheet(away), List.of(), List.of(),
                InjuryRules.current());
    }

    private static RandomSource stream(int seed) {
        return RandomSource.seeded(seed).fork("match:m" + seed);
    }

    private static void setSpirits(Club club, Double spirits) {
        for (Player p : club.getPlayers()) {
            p.setSpirits(spirits);
        }
    }

    private static List<Player> men(double... spirits) {
        List<Player> out = new ArrayList<>();
        for (double s : spirits) {
            Player p = new Player();
            p.setSpirits(s);
            out.add(p);
        }
        return out;
    }

    /** home and away goals over the sample with the home eleven at {@code homeSpirits} */
    private static int[] goals(Double homeSpirits) {
        Club home = home();
        Club away = away();
        setSpirits(home, homeSpirits);
        InstantMatchEngine engine = new InstantMatchEngine();
        int[] g = new int[2];
        for (int seed = 0; seed < SEEDS; seed++) {
            MatchOutcome o = engine.play(fixture("m" + seed, home, away), stream(seed));
            g[0] += o.homeGoals();
            g[1] += o.awayGoals();
        }
        return g;
    }

    @Test
    void theFactorIsExactlyOneAtLevelAndMovesBothWays() {
        assertEquals(1.0, Spirits.sideFactor(men(50, 50, 50)));
        assertEquals(1.0, Spirits.sideFactor(men(30, 70)), "a mean at level is neutral");
        assertEquals(1.0, Spirits.sideFactor(List.of(new Player())), "no spirits saved reads level");
        assertEquals(1.0, Spirits.sideFactor(List.of()));
        assertTrue(Spirits.sideFactor(men(20, 20)) < 1.0);
        assertTrue(Spirits.sideFactor(men(80, 80)) > 1.0);
        assertEquals(1.03, Spirits.sideFactor(men(80)), 1e-9, "placeholder: 30 over level is 3%");
        assertEquals(0.97, Spirits.sideFactor(men(20)), 1e-9);
    }

    @Test
    void levelSpiritsAreBitIdenticalToNoneSaved() {
        InstantMatchEngine engine = new InstantMatchEngine();
        Club h0 = home();
        Club a0 = away();
        Club h1 = home();
        Club a1 = away();
        setSpirits(h1, 50.0);
        setSpirits(a1, 50.0);
        for (int seed = 0; seed < 300; seed++) {
            MatchOutcome base = engine.play(fixture("m" + seed, h0, a0), stream(seed));
            MatchOutcome level = engine.play(fixture("m" + seed, h1, a1), stream(seed));
            assertEquals(base.homeGoals(), level.homeGoals());
            assertEquals(base.awayGoals(), level.awayGoals());
            assertEquals(base.halfTime(), level.halfTime());
            assertEquals(base.homeScorerIds(), level.homeScorerIds());
            assertEquals(base.awayScorerIds(), level.awayScorerIds());
        }
    }

    @Test
    void lowSpiritsLowerAndHighRaiseTheSide() {
        int[] level = goals(null);
        int[] low = goals(10.0);
        int[] high = goals(90.0);
        assertTrue(low[0] < level[0] && low[1] > level[1], "low: fewer for, more against " + low[0] + "-" + low[1]
                + " vs " + level[0] + "-" + level[1]);
        assertTrue(high[0] > level[0] && high[1] < level[1], "high: more for, fewer against " + high[0] + "-"
                + high[1] + " vs " + level[0] + "-" + level[1]);
        // small: under a tenth of the goals either way at the far ends of the scale
        assertTrue(Math.abs(high[0] - level[0]) < level[0] / 10, "a small factor " + high[0] + " vs " + level[0]);
    }

    @Test
    void theWhyAppearsOnlyPastItsThresholds() {
        assertEquals(-1, Spirits.why(men(34.9, 34.9)));
        assertEquals(0, Spirits.why(men(35, 35)));
        assertEquals(0, Spirits.why(men(50)));
        assertEquals(0, Spirits.why(men(79.9)));
        assertEquals(1, Spirits.why(men(80, 80)));
        assertEquals(0, Spirits.why(List.of()));

        MatchWhy.Side even = new MatchWhy.Side(null, false, TeamShape.TWO_THREE_FIVE, List.of());
        MatchWhy.Side low = new MatchWhy.Side(null, false, TeamShape.TWO_THREE_FIVE, List.of(), -1);
        MatchWhy.Side high = new MatchWhy.Side(null, false, TeamShape.TWO_THREE_FIVE, List.of(), 1);
        assertEquals(List.of(MatchWhy.LOW_SPIRITS), MatchWhy.causes(low, even));
        assertEquals(List.of(MatchWhy.GOOD_HEART), MatchWhy.causes(high, even));
        assertFalse(MatchWhy.causes(even, low).contains(MatchWhy.LOW_SPIRITS));
        assertTrue(MatchWhy.causes(even, even).isEmpty());
        assertNotNull(MatchWhy.line(List.of(MatchWhy.LOW_SPIRITS), id -> null));
        assertNotNull(MatchWhy.line(List.of(MatchWhy.GOOD_HEART), id -> null));
    }
}

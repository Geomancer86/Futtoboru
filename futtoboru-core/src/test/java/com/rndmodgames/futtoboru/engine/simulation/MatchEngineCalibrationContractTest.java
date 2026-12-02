package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * CAL-00 / D36-3: both engines land inside the E-20 bands of the real 1888-89 season (4.45 goals a game, home / draw /
 * away 59 / 17 / 24) on the real pairings with generated squads ({@link MatchEngineCalibration}). The real scores are
 * the reference only, in test code (D17).
 */
class MatchEngineCalibrationContractTest extends BaseTest {

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static void assertInsideBands(MatchEngineCalibration.Report r) {
        System.out.println(r);
        assertTrue(r.misses().isEmpty(), "outside the E-20 bands " + r.misses() + ": " + r);
        assertTrue(r.strongerWinPct() > 55, "the stronger side must win more often: " + r);
    }

    @Test
    void instantResultLandsInsideTheBands() throws Exception {
        assertInsideBands(MatchEngineCalibration.run(new InstantMatchEngine(), 1888, 12));
    }

    /**
     * The ECS engine takes about a second a match; a full season once, on Jenkins. E-19d: the adapter plays a result
     * nobody watches, so this is the data's low-rate {@code unwatched} clock with its own tuning.
     */
    @Test
    @Tag("slow")
    void ecsAdapterLandsInsideTheBands() throws Exception {
        assertInsideBands(MatchEngineCalibration.run(new EcsMatchEngineAdapter(), 1888, 1));
    }

    /** E-19d: the watched clock (30 Hz, the reference) lands inside the bands too. */
    @Test
    @Tag("slow")
    void ecsWatchedClockLandsInsideTheBands() throws Exception {
        assertInsideBands(MatchEngineCalibration.run(
                new EcsMatchEngineAdapter(new com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine(),
                        TickProfiles.full()), 1888, 1));
    }
}

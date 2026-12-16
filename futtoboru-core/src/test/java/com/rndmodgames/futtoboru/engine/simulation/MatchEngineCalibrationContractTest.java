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
@Tag("slow") // D111: 24 s, over the 2 s of a per-merge test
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
     * TAC-08 / TAC-CAL: the same fixtures with familiarity and cohesion as a season grows them from a new game's start
     * (each club seeded at its first match, read at kick-off, learnt after it): still inside the bands.
     */
    @Test
    void instantResultWithFamiliarityAndCohesionLandsInsideTheBands() throws Exception {
        MatchEngineCalibration.Report season = MatchEngineCalibration.runSeason(new InstantMatchEngine(), 1888, 12);
        System.out.println("TAC-CAL instant, readings grown over the season: " + season);
        assertInsideBands(season);
    }

    /** MATCH-02: every captain an AI captain, choosing his word at the interval by the score: still inside the bands. */
    @Test
    void instantResultWithAiIntervalWordsLandsInsideTheBands() throws Exception {
        assertInsideBands(MatchEngineCalibration.run(new InstantMatchEngine(IntervalWords.AI), 1888, 12));
    }

    /**
     * MOR-03: spirits spread the worst way for the bands: the stronger the club, the higher its men's spirits (30 for
     * the weakest club up to 85 for the strongest, each man a seeded few points either side): still inside the bands.
     */
    @Test
    void instantResultWithSpiritsSpreadLandsInsideTheBands() throws Exception {
        assertInsideBands(MatchEngineCalibration.run(new InstantMatchEngine(), 1888, 12, clubs -> {
            java.util.List<com.rndmodgames.futtoboru.data.Club> byStrength = new java.util.ArrayList<>(clubs);
            byStrength.sort(java.util.Comparator.comparingDouble(MatchEngineCalibrationContractTest::squadLevel)
                    .thenComparing(c -> c.getId()));
            com.rndmodgames.futtoboru.engine.random.RandomSource rng =
                    com.rndmodgames.futtoboru.engine.random.RandomSource.seeded(1888).fork("spirits");
            for (int i = 0; i < byStrength.size(); i++) {
                double mean = 30 + 55.0 * i / Math.max(1, byStrength.size() - 1);
                for (com.rndmodgames.futtoboru.data.Player p : byStrength.get(i).getPlayers()) {
                    if (p != null) {
                        p.setSpirits(Math.max(0, Math.min(100, mean + (rng.nextDouble() - 0.5) * 10)));
                    }
                }
            }
        }));
    }

    private static double squadLevel(com.rndmodgames.futtoboru.data.Club club) {
        java.util.List<com.rndmodgames.futtoboru.data.Player> fit =
                com.rndmodgames.futtoboru.engine.team.TeamSheets.available(club);
        com.rndmodgames.futtoboru.data.TeamSheet sheet = com.rndmodgames.futtoboru.engine.team.TeamSelector
                .bestSheet(club.getId(), fit, java.util.Map.of());
        com.rndmodgames.futtoboru.engine.team.TeamStrength s = com.rndmodgames.futtoboru.engine.team.TeamStrength
                .of(sheet, com.rndmodgames.futtoboru.engine.team.TeamSheets.squadById(club));
        return s.attack() + s.defence();
    }

    /**
     * ECS-WIND: the ECS cases play one season of pairings on each of these seeds (4 x 132 = 528 matches, pooled), so
     * the draw share's standard error is about 1.7 points against its +-4 band; one season alone (3.5) let a single
     * tick of noise flip it. The matches of a seed run on the harness's pool.
     */
    static final long[] ECS_SEEDS = { 1888, 1889, 1890, 1891 };

    /**
     * FIX-CAL-SIGHT: the season-grown case plays eight seasons (1056 matches). Each match there feeds the books of every
     * later one, so any change to play reshuffles the rest of the season: over four seasons the home share moved by
     * about 2.2 points (one SD) between engine variants that leave the plain, paired case unchanged (ENG-SIGHT-c's dusk
     * adaptation: plain 59.1 -> 58.3, season seeds 1888-91 59.8 -> 64.6, seeds 1892-95 59.5 -> 60.8), so one draw of
     * noise flipped the 5-point home band. Same bands, half the variance.
     */
    static final long[] ECS_SEASON_SEEDS = { 1888, 1889, 1890, 1891, 1892, 1893, 1894, 1895 };

    private static void assertInsideBands(MatchEngineCalibration.Pooled p) {
        System.out.println(p);
        assertInsideBands(p.pooled());
    }

    /**
     * The ECS engine takes about a second a match; four seasons once, on Jenkins. E-19d: the adapter plays a result
     * nobody watches, so this is the data's low-rate {@code unwatched} clock with its own tuning.
     */
    @Test
    @Tag("slow")
    void ecsAdapterLandsInsideTheBands() throws Exception {
        assertInsideBands(MatchEngineCalibration.runSeeds(new EcsMatchEngineAdapter(), ECS_SEEDS, 1));
    }

    /**
     * TAC-08 / TAC-CAL (slow, about 23 min for eight seasons: a date's matches run together, the dates one after
     * another): the ECS seasons with familiarity and cohesion grown match by match, each seed one season in date order
     * ({@link #ECS_SEASON_SEEDS}): still inside the bands.
     */
    @Test
    @Tag("slow")
    void ecsAdapterWithFamiliarityAndCohesionLandsInsideTheBands() throws Exception {
        MatchEngineCalibration.Pooled p = MatchEngineCalibration.runSeedsSeason(new EcsMatchEngineAdapter(),
                ECS_SEASON_SEEDS, 1);
        System.out.println("TAC-CAL ECS, readings grown over the season: " + p);
        assertInsideBands(p);
    }

    /**
     * E-19d: the watched clock lands inside the bands too. CAL-WATCHED: the data's own {@code watched} profile with
     * its tuning (30 Hz, AI 7.5 Hz as the unwatched clock), not the engine's 10 Hz reference clock.
     */
    @Test
    @Tag("slow")
    void ecsWatchedClockLandsInsideTheBands() throws Exception {
        assertInsideBands(MatchEngineCalibration.runSeeds(
                new EcsMatchEngineAdapter(new com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine(),
                        TickProfiles.loadDefault().watchedEverywhere()), ECS_SEEDS, 1));
    }
}

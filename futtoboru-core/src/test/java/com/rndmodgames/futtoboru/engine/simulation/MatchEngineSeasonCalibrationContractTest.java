package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentLinkedQueue;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * CAL-E (D57 Q-V7, FUT-04 History M5: a 1.0 gate): the ECS engine inside per-season bands for 1889-90 to 1892-93, as
 * {@link MatchEngineCalibrationContractTest} holds 1888-89. Each season plays its own real League pairings on their
 * own dates (so the era of that day sets the Laws, ball and kit: the 1891 penalty kick, referee and linesmen, nets),
 * with the clubs' core squads; a pairing with a club the core data does not hold yet (Sunderland, Darwen, Newton Heath)
 * is left out. The targets are the real seasons ({@code docs/data/results_*.csv}, reference data in test code only,
 * D17); {@link #targetsMatchTheReferenceResults} recomputes them from the files.
 *
 * <p>Tolerances are wider than 1888-89's because one real season of 132-240 matches is itself noisy (goals a game
 * moved 4.45, 4.63, 4.20, 4.27, 3.90 and draws 16.7, 17.4, 12.1, 12.6, 19.2 % with no law that explains the swings): about
 * two standard errors of the real season and the 4-seed run together, so goals +-0.40, home / draw / away +-7 points,
 * 0-0 +-2.5 points. Wins by five or more are held to the 1888-93 pool (11.5 % of 818 matches, +-6 points), not to one
 * season: a season's share hangs on one or two very weak clubs (1889-90: 18.2 %) whose form that season the core
 * squads do not hold.
 *
 * <p>Placeholder rows (D30, no source in the repo yet): penalty kicks a match (from 1891; the instant result's
 * placeholder rate is about 0.24) must stay in 0.05-0.5, and sendings-off are printed only (very rare in the era; research
 * is sourcing both).
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class MatchEngineSeasonCalibrationContractTest extends BaseTest {

    /** One season's real figures (goals a game, home / draw / away %, 0-0 %, wins by five or more %). */
    record SeasonBand(String season, double goals, double home, double draw, double away, double zeroZero,
            double blowouts) {
    }

    static final double GOALS_TOL = 0.40;
    static final double RESULT_TOL = 7;
    static final double ZERO_ZERO_TOL = 2.5;
    static final double BLOWOUT_TOL = 6;
    /** Wins by five or more in the five real seasons 1888-89 to 1892-93 (First Division), %. */
    static final double BLOWOUTS_1888_93 = 11.5;

    /** The real seasons (League; 1892-93 First Division), from the results files. */
    static final List<SeasonBand> BANDS = List.of(
            new SeasonBand("1889-90", 4.63, 56.1, 17.4, 26.5, 0.8, 18.2),
            new SeasonBand("1890-91", 4.20, 62.1, 12.1, 25.8, 3.0, 12.9),
            new SeasonBand("1891-92", 4.27, 62.6, 12.6, 24.7, 0.5, 9.3),
            new SeasonBand("1892-93_first", 3.90, 57.9, 19.2, 22.9, 2.1, 10.8));

    /** placeholder (D30): penalty kicks a match from 1891 until research gives a band. */
    static final double PENALTIES_MIN = 0.05;
    static final double PENALTIES_MAX = 0.5;

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    static SeasonBand band(String season) {
        return BANDS.stream().filter(b -> b.season().equals(season)).findFirst().orElseThrow();
    }

    /** Fast: the targets above are the figures of the results files. */
    @Test
    void targetsMatchTheReferenceResults() throws Exception {
        List<int[]> pool = new ArrayList<>();
        for (EcsCalibrationHarness.Pairing p : EcsCalibrationHarness.readPairings()) {
            pool.add(new int[] { p.homeGoals(), p.awayGoals() });
        }
        for (SeasonBand b : BANDS) {
            targetsMatch(b.season());
            for (EcsCalibrationHarness.Pairing p : EcsCalibrationHarness.readPairings(b.season())) {
                pool.add(new int[] { p.homeGoals(), p.awayGoals() });
            }
        }
        assertEquals(818, pool.size());
        assertEquals(BLOWOUTS_1888_93, MatchEngineCalibration.summarise(pool, 0).blowoutPct(), 0.05, "1888-93 pool");
    }

    private static void targetsMatch(String season) throws Exception {
        List<int[]> real = new ArrayList<>();
        for (EcsCalibrationHarness.Pairing p : EcsCalibrationHarness.readPairings(season)) {
            real.add(new int[] { p.homeGoals(), p.awayGoals() });
        }
        MatchEngineCalibration.Report r = MatchEngineCalibration.summarise(real, 0);
        SeasonBand b = band(season);
        assertEquals(b.goals(), r.goals(), 0.005, season + " goals");
        assertEquals(b.home(), r.homePct(), 0.05, season + " home");
        assertEquals(b.draw(), r.drawPct(), 0.05, season + " draw");
        assertEquals(b.away(), r.awayPct(), 0.05, season + " away");
        assertEquals(b.zeroZero(), r.zeroZeroPct(), 0.05, season + " 0-0");
        assertEquals(b.blowouts(), r.blowoutPct(), 0.05, season + " blowouts");
    }

    /** The adapter, keeping each outcome for the penalty and sending-off rows. */
    static final class Recording implements MatchEngine {
        private final MatchEngine inner = new EcsMatchEngineAdapter();
        final ConcurrentLinkedQueue<MatchOutcome> outcomes = new ConcurrentLinkedQueue<>();

        @Override
        public String id() {
            return inner.id();
        }

        @Override
        public MatchOutcome play(MatchFixture fixture, RandomSource rng) {
            MatchOutcome o = inner.play(fixture, rng);
            outcomes.add(o);
            return o;
        }

        double penaltiesPerMatch() {
            return outcomes.stream().mapToInt(o -> o.penalties() == null ? 0 : o.penalties().size()).average()
                    .orElse(0);
        }

        double penaltiesScoredPerMatch() {
            return outcomes.stream().mapToLong(o -> o.penalties() == null ? 0
                    : o.penalties().stream().filter(k -> k.result() == PenaltyKicks.Result.SCORED).count())
                    .average().orElse(0);
        }

        double sendingsOffPerMatch() {
            return outcomes.stream().mapToInt(
                    o -> o.eventLog() == null ? 0 : MatchEventLog.decode(o.eventLog()).count(MatchEventType.SENDING_OFF))
                    .average().orElse(0);
        }
    }

    /** About 500 ECS matches a season (four seeds), about 2,000 over the four (3 h 16 min): tag `long` (SPD-01): out of every tier but -Plong (TOSHIBA). */
    /** Quick daily variant (CAL-DAILY): 40 pairings of 1889-90, one seed; a loose sanity band, the full bands are tag calibration. */
    @Test
    @Tag("slow")
    void ecsQuickSeasonContractStaysSane() throws Exception {
        Recording engine = new Recording();
        List<EcsCalibrationHarness.Pairing> some = EcsCalibrationHarness.readPairings("1889-90").subList(0, 40);
        MatchEngineCalibration.Report r = MatchEngineCalibration.runSeeds(engine,
                new long[] { MatchEngineCalibrationContractTest.ECS_SEEDS[0] }, 1, some).pooled();
        SeasonBand b = band("1889-90");
        assertEquals(b.goals(), r.goals(), 1.2, "goals/game " + r);
        assertEquals(0, engine.penaltiesPerMatch(), 0, "no penalty kicks before 1891");
    }

    @Test
    @Tag("long")
    void ecs1889to90LandsInsideItsBands() throws Exception {
        assertInsideSeasonBands("1889-90");
    }

    @Test
    @Tag("long")
    void ecs1890to91LandsInsideItsBands() throws Exception {
        assertInsideSeasonBands("1890-91");
    }

    @Test
    @Tag("long")
    void ecs1891to92LandsInsideItsBands() throws Exception {
        assertInsideSeasonBands("1891-92");
    }

    @Test
    @Tag("long")
    void ecs1892to93LandsInsideItsBands() throws Exception {
        assertInsideSeasonBands("1892-93_first");
    }

    /** SPD-01: ECS matches per season: -Dfuttoboru.cal.matches=N, else 2,000 on Saturday and 500 Mon-Fri. */
    static int matchesPerSeason() {
        Integer set = Integer.getInteger("futtoboru.cal.matches");
        if (set != null) {
            return set;
        }
        return java.time.LocalDate.now().getDayOfWeek() == java.time.DayOfWeek.SATURDAY ? 2000 : 500;
    }

    private static void assertInsideSeasonBands(String season) throws Exception {
        Recording engine = new Recording();
        long[] seeds = MatchEngineCalibrationContractTest.ECS_SEEDS;
        List<EcsCalibrationHarness.Pairing> pairings = EcsCalibrationHarness.readPairings(season);
        int wanted = matchesPerSeason();
        int repeats = Math.max(1, wanted / Math.max(1, pairings.size() * seeds.length));
        if (wanted < pairings.size() * seeds.length) {
            pairings = pairings.subList(0, Math.max(1, wanted / seeds.length));
        }
        MatchEngineCalibration.Pooled p = MatchEngineCalibration.runSeeds(engine, seeds, repeats, pairings);
        MatchEngineCalibration.Report r = p.pooled();
        SeasonBand b = band(season);
        String line = String.format(Locale.ROOT,
                "CAL-E %s: %s%n  real %.2f goals, H/D/A %.1f/%.1f/%.1f, 0-0 %.1f%%, won by 5+ %.1f%%;"
                        + " penalties %.2f a match (%.2f scored), sendings-off %.3f a match",
                season, p, b.goals(), b.home(), b.draw(), b.away(), b.zeroZero(), b.blowouts(),
                engine.penaltiesPerMatch(), engine.penaltiesScoredPerMatch(), engine.sendingsOffPerMatch());
        System.out.println(line);
        List<String> misses = new ArrayList<>();
        check(misses, "goals/game", r.goals(), b.goals(), GOALS_TOL);
        check(misses, "home win %", r.homePct(), b.home(), RESULT_TOL);
        check(misses, "draw %", r.drawPct(), b.draw(), RESULT_TOL);
        check(misses, "away win %", r.awayPct(), b.away(), RESULT_TOL);
        check(misses, "0-0 %", r.zeroZeroPct(), b.zeroZero(), ZERO_ZERO_TOL);
        check(misses, "won by 5+ %", r.blowoutPct(), BLOWOUTS_1888_93, BLOWOUT_TOL);
        boolean penalties = season.compareTo("1891") >= 0;
        double pens = engine.penaltiesPerMatch();
        if (penalties && (pens < PENALTIES_MIN || pens > PENALTIES_MAX)) {
            misses.add("penalties a match (placeholder band)");
        }
        if (!penalties && pens > 0) {
            misses.add("penalty kicks before 1891");
        }
        assertTrue(misses.isEmpty(), "outside the " + season + " bands " + misses + ": " + line);
        assertTrue(r.strongerWinPct() > 55, "the stronger side must win more often: " + line);
    }

    private static void check(List<String> misses, String name, double value, double target, double tol) {
        if (Math.abs(value - target) > tol) {
            misses.add(name);
        }
    }
}

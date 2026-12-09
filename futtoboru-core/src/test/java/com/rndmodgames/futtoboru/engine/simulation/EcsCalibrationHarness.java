package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSelector;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchResult;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;

/**
 * E-20 calibration harness (docs/design/MATCH_ENGINE_ECS.md §7): plays the 132 real 1888-89 league pairings (home,
 * away, date from {@code docs/data/results_1888-89.csv}, reference data only, D17) on the ECS engine through
 * {@link EcsMatchEngineAdapter}'s input, with the clubs' real squads, their committee's best sheets and the seeded
 * weather of the ground and day and the G-02 men hurt in the match (as {@link MatchSimulator} rolls them), once per
 * seed; matches run on a thread pool (a result depends only on its fork).
 * Prints goals per game, home and away goals, H/D/A, 0-0s, the score histogram and its distance to the real one,
 * injuries, offsides, fouls, corners and goal kicks per match. Prints only: the acceptance bands are the
 * calibration's job, not a gate. E-19d: plays at the data's {@code unwatched} tick profile (what a result nobody
 * watches runs at) unless {@code -Dfuttoboru.calibration.profile=watched}; {@code set=} overrides come on top.
 *
 * <pre>
 * mvnw -pl futtoboru-core test -Dtest=EcsCalibrationHarness -Dfuttoboru.calibration=true -Dsurefire.failIfNoSpecifiedTests=false
 *      [-Dfuttoboru.calibration.seeds=1888,1889] [-Dfuttoboru.calibration.matches=132] [-Dfuttoboru.calibration.threads=16]
 *      [-Dfuttoboru.calibration.set=ai.wShot=1.2;body.injuryRiskAtDouble=0.005]   (PhysicsParams overrides, for tuning)
 *      [-Dfuttoboru.calibration.profile=watched|unwatched]   (tick profile from engine/ticks.json, default unwatched)
 * </pre>
 */
@Tag("slow")
@EnabledIfSystemProperty(named = "futtoboru.calibration", matches = "true")
class EcsCalibrationHarness extends BaseTest {

    private static final String NL = System.lineSeparator();

    /** One real pairing of 1888-89 with its real score (the score is only compared, never fed in). */
    record Pairing(LocalDate date, String home, String away, int homeGoals, int awayGoals) {
    }

    /** What one simulated match gives the statistics. */
    record Played(int home, int away, int injuries, int off, int passengers, int offsides, int fouls, int corners,
            int goalKicks, int shots, int onTarget, int saves, double maxOverlapM, double meanOverlapM,
            long overlapTicks, long fallbacks, long droppedContacts, int largestPile, long ticks, int passes,
            int passesFound, int freeKicks, int tackles) {

        Played(int home, int away, int injuries, int off, int passengers, int offsides, int fouls, int corners,
                int goalKicks) {
            this(home, away, injuries, off, passengers, offsides, fouls, corners, goalKicks, 0, 0, 0, 0, 0, 0, 0, 0,
                    0, 0, 0, 0, 0, 0);
        }
    }

    /** CAL-MEN1: B-16 fouls given by kind over the run (trips, pushes, outfield handballs). */
    private static final java.util.concurrent.atomic.LongAdder TRIPS = new java.util.concurrent.atomic.LongAdder();
    private static final java.util.concurrent.atomic.LongAdder PUSHES = new java.util.concurrent.atomic.LongAdder();
    private static final java.util.concurrent.atomic.LongAdder HANDBALLS = new java.util.concurrent.atomic.LongAdder();
    /**
     * ENG-FIX1: B-11 headers and aerial duels, and the GOAP plans made / come off by plan id
     * ({@code FootballActions.PLAN_*}, index 0 unused) over the run.
     */
    private static final java.util.concurrent.atomic.LongAdder HEADERS = new java.util.concurrent.atomic.LongAdder();
    private static final java.util.concurrent.atomic.LongAdder DUELS = new java.util.concurrent.atomic.LongAdder();
    private static final java.util.concurrent.atomic.LongAdder[] PLANS_MADE = adders(5);
    private static final java.util.concurrent.atomic.LongAdder[] PLANS_DONE = adders(5);

    private static java.util.concurrent.atomic.LongAdder[] adders(int n) {
        java.util.concurrent.atomic.LongAdder[] a = new java.util.concurrent.atomic.LongAdder[n];
        for (int k = 0; k < n; k++) {
            a[k] = new java.util.concurrent.atomic.LongAdder();
        }
        return a;
    }

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void playTheRealPairingsAndPrintTheStatistics() throws Exception {
        List<Pairing> real = readPairings();
        int limit = Integer.getInteger("futtoboru.calibration.matches", real.size());
        int threads = Integer.getInteger("futtoboru.calibration.threads",
                Math.max(1, Runtime.getRuntime().availableProcessors() / 2));
        TickProfiles ticks = TickProfiles.loadDefault();
        com.rndmodgames.futtoboru.match.ecs.TickProfile profile = "watched".equals(
                System.getProperty("futtoboru.calibration.profile", "unwatched")) ? ticks.watched() : ticks.unwatched(null);
        PhysicsParams params = overrides(ticks.apply(new PhysicsParams(), profile),
                System.getProperty("futtoboru.calibration.set", ""));
        EcsMatchEngine engine = new EcsMatchEngine(params);
        List<Played> all = new ArrayList<>();
        long start = System.currentTimeMillis();
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            for (String s : System.getProperty("futtoboru.calibration.seeds", "1888").split(",")) {
                long seed = Long.parseLong(s.trim());
                all.addAll(season(seed, real.subList(0, Math.min(limit, real.size())), engine, pool));
            }
        } finally {
            pool.shutdown();
        }
        long ms = System.currentTimeMillis() - start;
        System.out.println(report(all, real, ms, threads, "profile " + engine.tickProfile() + "; "
                + System.getProperty("futtoboru.calibration.set", "")));
        double n = Math.max(1, all.size());
        System.out.println(String.format(Locale.ROOT, "B-16 fouls given/match: trips %.2f, pushes %.2f, handballs %.2f",
                TRIPS.sum() / n, PUSHES.sum() / n, HANDBALLS.sum() / n));
        System.out.println(String.format(Locale.ROOT, "B-11/GOAP per match: headers %.2f, aerial duels %.2f; plans "
                + "made/done: turn-pass %.2f/%.2f, one-two %.2f/%.2f, channel-cross %.2f/%.2f, cut-back %.2f/%.2f",
                HEADERS.sum() / n, DUELS.sum() / n, PLANS_MADE[1].sum() / n, PLANS_DONE[1].sum() / n,
                PLANS_MADE[2].sum() / n, PLANS_DONE[2].sum() / n, PLANS_MADE[3].sum() / n, PLANS_DONE[3].sum() / n,
                PLANS_MADE[4].sum() / n, PLANS_DONE[4].sum() / n));
        assertTrue(!all.isEmpty());
    }

    /** One season of the real pairings on {@code seed}: squads and attributes as a new game makes them. */
    private static List<Played> season(long seed, List<Pairing> pairings, EcsMatchEngine engine, ExecutorService pool)
            throws Exception {
        DatabaseLoader.load(GameData.loadDefault(), RandomSource.seeded(seed));
        RandomSource root = RandomSource.seeded(seed);
        Map<String, Club> clubs = new HashMap<>();
        PlayerAttributeGenerator attributes = new PlayerAttributeGenerator();
        for (Pairing p : pairings) {
            for (String id : new String[] { p.home(), p.away() }) {
                clubs.computeIfAbsent(id, k -> {
                    Club c = DatabaseLoader.getInstance().getClubByDataId(k);
                    if (c == null) {
                        throw new IllegalStateException("no club " + k);
                    }
                    for (Player player : c.getPlayers()) {
                        if (player != null && player.getPerson() != null && player.getAcceleration() == null) {
                            attributes.generatePlayerAttributes(player, player.getPerson(),
                                    p.date().atStartOfDay(), root.fork("attributes:" + player.getPerson().getId()));
                        }
                    }
                    return c;
                });
            }
        }
        Map<String, TeamSheet> sheets = new HashMap<>();
        for (Map.Entry<String, Club> e : clubs.entrySet()) {
            sheets.put(e.getKey(), TeamSelector.bestSheet(e.getValue().getId(), TeamSheets.available(e.getValue()),
                    null));
        }
        List<Future<Played>> futures = new ArrayList<>();
        for (Pairing p : pairings) {
            Club home = clubs.get(p.home());
            Club away = clubs.get(p.away());
            String key = "cal:" + p.date() + ":" + p.home() + "-" + p.away();
            MatchWeather weather = MatchWeather.of(root, p.date(), MatchWeather.groundOf(home));
            // G-02 men hurt in the match, rolled as MatchSimulator does (the adapter weakens them, E-17)
            com.rndmodgames.futtoboru.engine.injuries.InjuryRules rules =
                    com.rndmodgames.futtoboru.engine.injuries.InjuryRules.current();
            RandomSource hurt = root.fork("injuries:" + key);
            MatchFixture f = new MatchFixture(key, home, away, p.date().atTime(15, 30), weather, false,
                    sheets.get(p.home()), sheets.get(p.away()),
                    com.rndmodgames.futtoboru.engine.injuries.MatchInjuries.roll(
                            InstantMatchEngine.onField(sheets.get(p.home()), home), rules, hurt.fork("home")),
                    com.rndmodgames.futtoboru.engine.injuries.MatchInjuries.roll(
                            InstantMatchEngine.onField(sheets.get(p.away()), away), rules, hurt.fork("away")),
                    rules);
            EcsMatchEngineAdapter.Eleven h = EcsMatchEngineAdapter.Eleven.of(f.homeSheet(), home, f);
            EcsMatchEngineAdapter.Eleven a = EcsMatchEngineAdapter.Eleven.of(f.awaySheet(), away, f);
            RandomSource rng = root.fork("match:" + key);
            java.util.concurrent.Callable<Played> job = () -> {
                int[] inj = new int[3];
                // ECS-WIND: the day's wind and the game's toss, as the adapter plays it
                EcsMatchEngine.Live live = engine.start(
                        EcsMatchEngineAdapter.input(f, h, a, EcsMatchEngineAdapter.tossOf(f, rng)), rng);
                com.rndmodgames.futtoboru.match.ecs.laws.LawsSystem laws = live.world().engine()
                        .getSystem(com.rndmodgames.futtoboru.match.ecs.laws.LawsSystem.class);
                live.world().engine().getSystem(com.rndmodgames.futtoboru.match.ecs.body.ContactSystem.class)
                        .countOverlaps(true); // PERF-1: the A-11 counters are opt-in
                int gk = 0;
                while (!live.finished()) {
                    live.tick();
                    for (int j = 0; j < laws.recordCount(); j++) {
                        com.rndmodgames.futtoboru.match.ecs.laws.LawRecord lr = laws.record(j);
                        if (lr.type == com.rndmodgames.futtoboru.match.ecs.laws.LawRecord.OUT_OF_PLAY
                                && lr.restartType == com.rndmodgames.futtoboru.match.ecs.pitch.RestartType.GOAL_KICK
                                        .ordinal()) {
                            gk++;
                        }
                    }
                }
                Family injured = com.rndmodgames.futtoboru.match.ecs.Families.all(InjuryComponent.class);
                for (Entity e : live.world().engine().getEntitiesFor(injured)) {
                    InjuryComponent c = e.getComponent(InjuryComponent.class);
                    inj[0] += c.count;
                    inj[1] += c.isOff() ? 1 : 0;
                    inj[2] += c.state == InjuryComponent.PASSENGER ? 1 : 0;
                }
                TRIPS.add(laws.tripsGiven());
                PUSHES.add(laws.pushesGiven());
                HANDBALLS.add(laws.handballsGiven());
                com.rndmodgames.futtoboru.match.ecs.action.ActionSystem as = live.world().engine()
                        .getSystem(com.rndmodgames.futtoboru.match.ecs.action.ActionSystem.class);
                HEADERS.add(as.headers());
                DUELS.add(as.aerialDuels());
                for (Entity e : live.world().engine().getEntitiesFor(com.rndmodgames.futtoboru.match.ecs.Families
                        .all(com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent.class))) {
                    com.rndmodgames.futtoboru.match.ecs.ai.plan.PlanBoard b = e.getComponent(
                            com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent.class).board;
                    for (int k = 1; k < 5; k++) {
                        PLANS_MADE[k].add(b.madeBy[k]);
                        PLANS_DONE[k].add(b.done[k]);
                    }
                }
                EcsMatchResult r = live.result();
                com.rndmodgames.futtoboru.engine.report.MatchStats st =
                        com.rndmodgames.futtoboru.engine.report.MatchStats.decode(r.stats());
                int corners = st.value(com.rndmodgames.futtoboru.engine.report.MatchStats.Row.CORNERS, true)
                        + st.value(com.rndmodgames.futtoboru.engine.report.MatchStats.Row.CORNERS, false);
                int shots = both(st, com.rndmodgames.futtoboru.engine.report.MatchStats.Row.SHOTS);
                int onTarget = both(st, com.rndmodgames.futtoboru.engine.report.MatchStats.Row.ON_TARGET);
                int saves = both(st, com.rndmodgames.futtoboru.engine.report.MatchStats.Row.SAVES);
                // A-11 counters
                com.rndmodgames.futtoboru.match.ecs.body.ContactSystem cs = live.world().engine()
                        .getSystem(com.rndmodgames.futtoboru.match.ecs.body.ContactSystem.class);
                long ticks = Math.max(1, r.ticks());
                return new Played(r.homeGoals(), r.awayGoals(), inj[0], inj[1], inj[2], r.offsides(), r.fouls(),
                        corners, gk, shots, onTarget, saves, cs.maxResidualOverlapM(), cs.residualOverlapSumM() / ticks,
                        cs.residualOverlapTicks(), cs.broadPhaseFallbacks(), cs.droppedContacts(), cs.largestPile(),
                        ticks, both(st, com.rndmodgames.futtoboru.engine.report.MatchStats.Row.PASSES),
                        both(st, com.rndmodgames.futtoboru.engine.report.MatchStats.Row.PASSES_FOUND),
                        both(st, com.rndmodgames.futtoboru.engine.report.MatchStats.Row.FREE_KICKS),
                        both(st, com.rndmodgames.futtoboru.engine.report.MatchStats.Row.TACKLES));
            };
            futures.add(pool.submit(job));
        }
        List<Played> out = new ArrayList<>();
        for (Future<Played> fu : futures) {
            out.add(fu.get());
        }
        return out;
    }

    private static int both(com.rndmodgames.futtoboru.engine.report.MatchStats st,
            com.rndmodgames.futtoboru.engine.report.MatchStats.Row row) {
        return st.value(row, true) + st.value(row, false);
    }

    /**
     * FUT-03 shot-and-save: the share of matches the stronger side wins, stronger by the real 1888-89 final points
     * (2 a win, reference data in test code only, D17); pairings of equal points are left out. {@code null} scores:
     * the real ones.
     */
    static double strongerWinPercent(List<Pairing> real, List<Played> sim) {
        Map<String, Integer> pts = new HashMap<>();
        for (Pairing p : real) {
            pts.merge(p.home(), p.homeGoals() > p.awayGoals() ? 2 : p.homeGoals() == p.awayGoals() ? 1 : 0,
                    Integer::sum);
            pts.merge(p.away(), p.awayGoals() > p.homeGoals() ? 2 : p.homeGoals() == p.awayGoals() ? 1 : 0,
                    Integer::sum);
        }
        int n = 0;
        int won = 0;
        int count = sim == null ? real.size() : Math.min(real.size(), sim.size());
        for (int k = 0; k < count; k++) {
            Pairing p = real.get(k);
            int h = sim == null ? p.homeGoals() : sim.get(k).home();
            int a = sim == null ? p.awayGoals() : sim.get(k).away();
            int ph = pts.getOrDefault(p.home(), 0);
            int pa = pts.getOrDefault(p.away(), 0);
            if (ph == pa) {
                continue;
            }
            n++;
            won += ph > pa ? (h > a ? 1 : 0) : (a > h ? 1 : 0);
        }
        return n == 0 ? 0 : 100.0 * won / n;
    }

    static String report(List<Played> sim, List<Pairing> real, long ms, int threads, String set) {
        int n = sim.size();
        double[] s = stats(sim.stream().map(p -> new int[] { p.home(), p.away() }).toList());
        double[] r = stats(real.stream().map(p -> new int[] { p.homeGoals(), p.awayGoals() }).toList());
        Map<String, Integer> simHist = histogram(sim.stream().map(p -> new int[] { p.home(), p.away() }).toList());
        Map<String, Integer> realHist = histogram(real.stream().map(p -> new int[] { p.homeGoals(), p.awayGoals() })
                .toList());
        double tv = 0;
        java.util.Set<String> keys = new java.util.TreeSet<>(simHist.keySet());
        keys.addAll(realHist.keySet());
        for (String k : keys) {
            tv += Math.abs(simHist.getOrDefault(k, 0) / (double) n - realHist.getOrDefault(k, 0) / (double) real.size());
        }
        tv /= 2;
        // total goals per match 0..9, 10+ (the shape the bands mean; a 132-match score grid is too sparse to compare)
        double[] gs = new double[11];
        double[] gr = new double[11];
        sim.forEach(p -> gs[Math.min(10, p.home() + p.away())] += 1.0 / n);
        real.forEach(p -> gr[Math.min(10, p.homeGoals() + p.awayGoals())] += 1.0 / real.size());
        double tvGoals = 0;
        for (int i = 0; i < gs.length; i++) {
            tvGoals += Math.abs(gs[i] - gr[i]) / 2;
        }
        double inj = 0;
        double off = 0;
        double pas = 0;
        double offs = 0;
        double fouls = 0;
        double corners = 0;
        double goalKicks = 0;
        int cornersMin = Integer.MAX_VALUE;
        int cornersMax = 0;
        for (Played p : sim) {
            corners += p.corners();
            goalKicks += p.goalKicks();
            cornersMin = Math.min(cornersMin, p.corners());
            cornersMax = Math.max(cornersMax, p.corners());
            inj += p.injuries();
            off += p.off();
            pas += p.passengers();
            offs += p.offsides();
            fouls += p.fouls();
        }
        StringBuilder b = new StringBuilder();
        b.append(String.format(Locale.ROOT, "E-20 calibration: N=%d matches, %d threads, %.0f s (%.0f ms CPU-ish per match)"
                + "  set=[%s]%n", n, threads, ms / 1000.0, ms * (double) threads / Math.max(1, n), set));
        b.append(String.format(Locale.ROOT, "%-22s %8s %8s%n", "", "ECS", "1888-89"));
        String[] names = { "goals/game", "home goals", "away goals", "home win %", "draw %", "away win %",
            "0-0 per 132", "margin (abs)" };
        for (int i = 0; i < names.length; i++) {
            b.append(String.format(Locale.ROOT, "%-22s %8.2f %8.2f%n", names[i], s[i], r[i]));
        }
        b.append(String.format(Locale.ROOT, "%-22s %8.3f%n", "goals hist TV dist", tvGoals));
        b.append(String.format(Locale.ROOT, "%-22s %8.3f%n", "score grid TV dist", tv));
        StringBuilder gl = new StringBuilder("total goals 0..10+ %: ECS");
        for (double v : gs) {
            gl.append(String.format(Locale.ROOT, " %4.1f", v * 100));
        }
        gl.append("   real");
        for (double v : gr) {
            gl.append(String.format(Locale.ROOT, " %4.1f", v * 100));
        }
        b.append(gl).append(NL);
        b.append(String.format(Locale.ROOT, "%-22s %8.2f%n", "injuries/match", inj / n));
        b.append(String.format(Locale.ROOT, "%-22s %8.2f%n", "carried off/match", off / n));
        b.append(String.format(Locale.ROOT, "%-22s %8.2f%n", "passengers/match", pas / n));
        b.append(String.format(Locale.ROOT, "%-22s %8.2f%n", "offsides/match", offs / n));
        b.append(String.format(Locale.ROOT, "%-22s %8.2f%n", "fouls/match", fouls / n));
        b.append(String.format(Locale.ROOT, "%-22s %8.2f   (min %d, max %d; band 2-16)%n", "corners/match", corners / n,
                cornersMin, cornersMax));
        b.append(String.format(Locale.ROOT, "%-22s %8.2f   (band 10-40)%n", "goal kicks/match", goalKicks / n));
        double shots = 0;
        double onTarget = 0;
        double saves = 0;
        double maxOverlap = 0;
        double meanOverlap = 0;
        double overlapTicks = 0;
        double fallbacks = 0;
        double droppedC = 0;
        int pile = 0;
        double ticks = 0;
        for (Played p : sim) {
            shots += p.shots();
            onTarget += p.onTarget();
            saves += p.saves();
            maxOverlap = Math.max(maxOverlap, p.maxOverlapM());
            meanOverlap += p.meanOverlapM();
            overlapTicks += p.overlapTicks();
            fallbacks += p.fallbacks();
            droppedC += p.droppedContacts();
            pile = Math.max(pile, p.largestPile());
            ticks += p.ticks();
        }
        // stronger side over the seasons played: the pairings repeat per seed in order
        List<Played> firstSeason = sim.subList(0, Math.min(sim.size(), real.size()));
        double strongerSum = 0;
        int seasons = 0;
        for (int from = 0; from + real.size() <= sim.size(); from += real.size()) {
            strongerSum += strongerWinPercent(real, sim.subList(from, from + real.size()));
            seasons++;
        }
        double stronger = seasons > 0 ? strongerSum / seasons : strongerWinPercent(real, firstSeason);
        b.append(String.format(Locale.ROOT, "%-22s %8.1f %8.1f   (real: stronger by the real final points)%n",
                "stronger side wins %", stronger, strongerWinPercent(real, null)));
        b.append(String.format(Locale.ROOT, "%-22s %8.2f%n", "shots/match", shots / n));
        b.append(String.format(Locale.ROOT, "%-22s %8.1f%n", "shots on target %", 100 * onTarget / Math.max(1, shots)));
        b.append(String.format(Locale.ROOT, "%-22s %8.1f   (saves / (saves + goals))%n", "save %",
                100 * saves / Math.max(1, saves + s[0] * n)));
        b.append(String.format(Locale.ROOT, "%-22s %8.1f%n", "goals per shot %", 100 * s[0] * n / Math.max(1, shots)));
        // ENG-MEN1 (FUT-03 "between men"): passes, completion, free kicks and balls won off a dribbler
        double passes = 0;
        double found = 0;
        double freeKicks = 0;
        double tackles = 0;
        for (Played p : sim) {
            passes += p.passes();
            found += p.passesFound();
            freeKicks += p.freeKicks();
            tackles += p.tackles();
        }
        b.append(String.format(Locale.ROOT, "%-22s %8.1f%n", "passes/match", passes / n));
        b.append(String.format(Locale.ROOT, "%-22s %8.1f%n", "pass completion %", 100 * found / Math.max(1, passes)));
        b.append(String.format(Locale.ROOT, "%-22s %8.2f%n", "free kicks/match", freeKicks / n));
        b.append(String.format(Locale.ROOT, "%-22s %8.2f%n", "tackles/match", tackles / n));
        b.append(String.format(Locale.ROOT, "A-11 contacts: max overlap %.3f m, mean worst overlap %.4f m/tick, "
                + "ticks > 1 cm %.2f %%, broad-phase fallbacks %.1f/match, dropped %.2f/match, largest pile %d%n",
                maxOverlap, meanOverlap / n, 100 * overlapTicks / Math.max(1, ticks), fallbacks / n, droppedC / n,
                pile));
        b.append("most common scores ECS: ").append(top(simHist, 8)).append(NL);
        b.append("most common scores real: ").append(top(realHist, 8)).append(NL);
        return b.toString();
    }

    /** goals/game, home, away, H %, D %, A %, 0-0 per 132, mean absolute margin. */
    private static double[] stats(List<int[]> scores) {
        double n = Math.max(1, scores.size());
        double h = 0;
        double a = 0;
        double hw = 0;
        double d = 0;
        double aw = 0;
        double nil = 0;
        double margin = 0;
        for (int[] x : scores) {
            h += x[0];
            a += x[1];
            hw += x[0] > x[1] ? 1 : 0;
            d += x[0] == x[1] ? 1 : 0;
            aw += x[0] < x[1] ? 1 : 0;
            nil += x[0] == 0 && x[1] == 0 ? 1 : 0;
            margin += Math.abs(x[0] - x[1]);
        }
        return new double[] { (h + a) / n, h / n, a / n, 100 * hw / n, 100 * d / n, 100 * aw / n, 132 * nil / n,
            margin / n };
    }

    private static Map<String, Integer> histogram(List<int[]> scores) {
        Map<String, Integer> m = new TreeMap<>();
        for (int[] x : scores) {
            m.merge(Math.min(x[0], 7) + "-" + Math.min(x[1], 7), 1, Integer::sum);
        }
        return m;
    }

    private static String top(Map<String, Integer> hist, int k) {
        int total = hist.values().stream().mapToInt(Integer::intValue).sum();
        StringBuilder b = new StringBuilder();
        hist.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder())
                .thenComparing(Map.Entry.comparingByKey())).limit(k)
                .forEach(e -> b.append(String.format(Locale.ROOT, "%s %.0f%%  ", e.getKey(),
                        100.0 * e.getValue() / total)));
        return b.toString().trim();
    }

    static List<Pairing> readPairings() throws IOException {
        return readPairings("1888-89");
    }

    /**
     * CAL-E: the real pairings of one season's results file {@code docs/data/results_<season>.csv} (for example
     * {@code 1891-92} or {@code 1892-93_first}); reference data, test code only (D17).
     */
    static List<Pairing> readPairings(String season) throws IOException {
        Path csv = Path.of("../docs/data/results_" + season + ".csv");
        if (!Files.exists(csv)) {
            csv = Path.of("docs/data/results_" + season + ".csv");
        }
        List<Pairing> out = new ArrayList<>();
        List<String> lines = Files.readAllLines(csv, StandardCharsets.UTF_8);
        for (String line : lines.subList(1, lines.size())) {
            String[] c = line.split(",");
            if (c.length < 5 || c[3].isBlank()) {
                continue;
            }
            out.add(new Pairing(LocalDate.parse(c[0]), c[1], c[2], Integer.parseInt(c[3]), Integer.parseInt(c[4])));
        }
        return out;
    }

    /** Applies {@code path=value;path=value} to public fields of {@code params} (e.g. {@code ai.wShot=1.2}). */
    static PhysicsParams overrides(PhysicsParams params, String spec) throws ReflectiveOperationException {
        Map<String, String> pairs = new LinkedHashMap<>();
        for (String kv : spec.split(";")) {
            if (!kv.isBlank()) {
                String[] p = kv.split("=", 2);
                pairs.put(p[0].trim(), p[1].trim());
            }
        }
        for (Map.Entry<String, String> e : pairs.entrySet()) {
            Object target = params;
            String[] path = e.getKey().split("\\.");
            for (int i = 0; i < path.length - 1; i++) {
                target = target.getClass().getField(path[i]).get(target);
            }
            Field f = target.getClass().getField(path[path.length - 1]);
            Class<?> t = f.getType();
            String v = e.getValue();
            if (t == double.class) {
                f.setDouble(target, Double.parseDouble(v));
            } else if (t == int.class) {
                f.setInt(target, Integer.parseInt(v));
            } else if (t == boolean.class) {
                f.setBoolean(target, Boolean.parseBoolean(v));
            } else {
                throw new IllegalArgumentException("unsupported field type " + t + " for " + e.getKey());
            }
        }
        return params;
    }
}

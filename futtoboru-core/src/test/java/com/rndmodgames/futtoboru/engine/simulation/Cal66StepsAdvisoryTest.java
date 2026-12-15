package com.rndmodgames.futtoboru.engine.simulation;

import com.rndmodgames.futtoboru.DumpStamp;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ForkJoinPool;
import java.util.function.Supplier;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.TacticSweepStats.Interval;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticSheetView;

/**
 * TAC66-19 (D86, CAL-66 advisory): the modern instruction steps (those the catalogue allows in 1965 but not in 1888:
 * tempo, transition, when ahead, set-piece routines, the press, marking...) on seeded 1965 fixtures between equal
 * generated squads, on both engines. Report only: it fails on a crash, never on a number, and changes no engine number.
 *
 * <p>(a) {@link #stepsAgainstThe1965Band}: per step, both sides play it (a league that adopted it) against a
 * both-sides-default baseline: goals per game, H/D/A and the shift against the baseline and against the real 1965-66
 * English First Division band (reference data, test code only, D17); plus the step against the default (points per match
 * difference with its 95% interval). Writes {@code target/cal66-steps.txt}.
 *
 * <p>(b) {@link #dominantStrategySweep}: seeded random combinations of one step per modern setting, each against a
 * fixed pool of opponents (the default and random combinations); a combination whose points-per-match difference is
 * above the luck band with its interval above zero against EVERY opponent is DOMINANT, a balance bug (D31), listed in
 * {@code target/dominant.txt} (always written).
 *
 * <p>Properties: {@code cal66.pairs} (200 instant pairings per step), {@code cal66.ecsPairs} (8), {@code cal66.combos}
 * (60), {@code cal66.opponents} (4), {@code cal66.sweepPairs} (40), {@code cal66.sweepEcsPairs} (3), {@code
 * cal66.engines} (instant,ecs), {@code cal66.luckBand} (0.25), {@code cal66.seed} (1965), {@code cal66.out} (target).
 */
@Tag("slow")
class Cal66StepsAdvisoryTest {

    private static final LocalDateTime KICK_OFF = LocalDateTime.of(1965, 8, 21, 15, 0);
    private static final int SEASON = 1965;
    private static final String NL = System.lineSeparator();
    private static final int PAIRS = Integer.getInteger("cal66.pairs", 200);
    private static final int ECS_PAIRS = Integer.getInteger("cal66.ecsPairs", 8);
    private static final int COMBOS = Integer.getInteger("cal66.combos", 60);
    private static final int OPPONENTS = Integer.getInteger("cal66.opponents", 4);
    private static final int SWEEP_PAIRS = Integer.getInteger("cal66.sweepPairs", 40);
    private static final int SWEEP_ECS_PAIRS = Integer.getInteger("cal66.sweepEcsPairs", 3);
    private static final double BAND = Double.parseDouble(System.getProperty("cal66.luckBand", "0.25"));
    private static final long SEED = Long.getLong("cal66.seed", 1965L);
    private static final Path OUT = Path.of(System.getProperty("cal66.out", "target"));
    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    private record Engine(String id, int pairs, int sweepPairs, Supplier<MatchEngine> make) {
    }

    private static List<Engine> engines() {
        List<String> want = List.of(System.getProperty("cal66.engines", "instant,ecs").split(","));
        List<Engine> out = new ArrayList<>();
        if (want.contains("instant")) {
            out.add(new Engine("instant", PAIRS, SWEEP_PAIRS, InstantMatchEngine::new));
        }
        if (want.contains("ecs")) {
            out.add(new Engine("ecs", ECS_PAIRS, SWEEP_ECS_PAIRS, EcsMatchEngineAdapter::new));
        }
        return out;
    }

    /** The settings that hold a step new to the 1960s, with their 1965 steps (the default included). */
    private static Map<String, List<TacticCatalogue.Step>> modernSettings() {
        Map<String, List<TacticCatalogue.Step>> out = new LinkedHashMap<>();
        for (TacticCatalogue.Setting s : CAT.settings()) {
            if (TacticCatalogue.SHAPE.equals(s.id())) {
                continue;
            }
            List<TacticCatalogue.Step> now = s.steps().stream().filter(x -> !x.needsEngine() && x.allowedIn(SEASON))
                    .toList();
            boolean modern = s.steps().stream()
                    .anyMatch(x -> !x.needsEngine() && x.allowedIn(SEASON) && !x.allowedIn(1888));
            if (modern && now.size() > 1) {
                out.put(s.id(), now);
            }
        }
        return out;
    }

    private static List<TacticCatalogue.Step> modernSteps(Map<String, List<TacticCatalogue.Step>> m) {
        List<TacticCatalogue.Step> out = new ArrayList<>();
        m.forEach((id, steps) -> steps.stream().filter(x -> !x.allowedIn(1888) && !x.id().equals(defaultOf(id)))
                .forEach(out::add));
        return out;
    }

    private static String defaultOf(String setting) {
        return CAT.setting(setting).defaultId();
    }

    private static Tactic plain() {
        return new Tactic(Tactic.DEFAULT_ID, null, TeamShape.TWO_THREE_FIVE, KICK_OFF);
    }

    private static Tactic of(List<TacticCatalogue.Step> steps) {
        Tactic t = new Tactic("cal66", null, TeamShape.TWO_THREE_FIVE, KICK_OFF);
        for (TacticCatalogue.Step s : steps) {
            TacticSheetView.choose(t, s, CAT);
        }
        return t;
    }

    private static TeamSheet sheet(Club club, Tactic t) {
        TeamSheet s = MatchEngineContractTests.sheet(club);
        s.applyTactic(t);
        return s;
    }

    private static MatchFixture fixture(String key, Club home, Club away, TeamSheet hs, TeamSheet as) {
        return new MatchFixture(key, home, away, KICK_OFF, MatchWeather.DRY, false, hs, as, List.of(), List.of(),
                InjuryRules.current());
    }

    /** {@code pairs} seeded fixtures, home tactic {@code h} against away tactic {@code a}: {homeGoals, awayGoals}. */
    private static int[][] league(Engine e, Tactic h, Tactic a, int pairs, long seedBase) {
        int[][] r = new int[pairs][];
        ThreadLocal<MatchEngine> mine = ThreadLocal.withInitial(e.make());
        ForkJoinPool pool = new ForkJoinPool(Math.max(1, Runtime.getRuntime().availableProcessors() / 2));
        try {
            pool.submit(() -> IntStream.range(0, pairs).parallel().forEach(i -> {
                float level = 11 + i % 5;
                Club c1 = MatchEngineContractTests.club(1, 100, level);
                Club c2 = MatchEngineContractTests.club(2, 200, level);
                String key = "cal66-" + (seedBase + i);
                MatchOutcome o = mine.get().play(fixture(key, c1, c2, sheet(c1, h), sheet(c2, a)),
                        RandomSource.seeded(seedBase + i).fork("match:" + key));
                r[i] = new int[] { o.homeGoals(), o.awayGoals() };
            })).get();
        } catch (Exception ex) {
            throw new IllegalStateException("cal66 match failed", ex);
        } finally {
            pool.shutdown();
        }
        return r;
    }

    /** Points per match of tactic {@code a} minus {@code b}, one value per pairing (both orders, home advantage cancels). */
    private static Interval ppmDiff(Engine e, Tactic a, Tactic b, int pairs, long seedBase) {
        int[][] home = league(e, a, b, pairs, seedBase);
        int[][] away = league(e, b, a, pairs, seedBase);
        double[] x = new double[pairs];
        for (int i = 0; i < pairs; i++) {
            double d = TacticSweepStats.points(home[i][0], home[i][1]) - TacticSweepStats.points(home[i][1], home[i][0])
                    + TacticSweepStats.points(away[i][1], away[i][0]) - TacticSweepStats.points(away[i][0], away[i][1]);
            x[i] = d / 2;
        }
        return TacticSweepStats.meanCi(x);
    }

    /** goals/game, home %, draw %, away %. */
    private static double[] stats(int[][] s) {
        double n = Math.max(1, s.length);
        double g = 0;
        double h = 0;
        double d = 0;
        double a = 0;
        for (int[] x : s) {
            g += x[0] + x[1];
            h += x[0] > x[1] ? 1 : 0;
            d += x[0] == x[1] ? 1 : 0;
            a += x[0] < x[1] ? 1 : 0;
        }
        return new double[] { g / n, 100 * h / n, 100 * d / n, 100 * a / n };
    }

    private static double[] realBand() {
        try {
            Path csv = Path.of("../docs/data/results_1965-66_first.csv");
            if (!Files.exists(csv)) {
                csv = Path.of("docs/data/results_1965-66_first.csv");
            }
            List<String> lines = Files.readAllLines(csv, StandardCharsets.UTF_8);
            List<int[]> rows = new ArrayList<>();
            for (String line : lines.subList(1, lines.size())) {
                String[] c = line.split(",");
                if (c.length >= 5 && !c[3].isBlank() && !c[4].isBlank()) {
                    rows.add(new int[] { Integer.parseInt(c[3]), Integer.parseInt(c[4]) });
                }
            }
            return stats(rows.toArray(new int[0][]));
        } catch (IOException | RuntimeException ex) {
            return new double[] { Double.NaN, Double.NaN, Double.NaN, Double.NaN };
        }
    }

    @Test
    void stepsAgainstThe1965Band() throws IOException {
        long t0 = System.currentTimeMillis();
        double[] real = realBand();
        Map<String, List<TacticCatalogue.Step>> modern = modernSettings();
        List<TacticCatalogue.Step> steps = modernSteps(modern);
        StringBuilder b = new StringBuilder();
        b.append(NL).append("CAL-66 advisory (TAC66-19): modern steps on seeded 1965 fixtures between equal generated squads; ")
                .append("both-sides = a league that adopted the step; vs default = step side minus default side, ")
                .append("points per match [95% interval]; seed ").append(SEED).append(NL);
        b.append(String.format(Locale.ROOT, "real 1965-66 England first: %.2f g/game, H/D/A %.1f/%.1f/%.1f%n", real[0],
                real[1], real[2], real[3]));
        b.append(String.format(Locale.ROOT, "%-7s %-26s %6s %7s %6s %6s %6s %8s %9s %-22s %s%n", "engine", "step", "games",
                "g/game", "home%", "draw%", "away%", "d g/game", "d vs real", "vs default ppm", "note"));
        for (Engine e : engines()) {
            int[][] base = league(e, plain(), plain(), e.pairs() * 2, SEED);
            double[] bs = stats(base);
            b.append(String.format(Locale.ROOT, "%-7s %-26s %6d %7.2f %6.1f %6.1f %6.1f %8s %9.2f%n", e.id(), "(baseline)",
                    base.length, bs[0], bs[1], bs[2], bs[3], "-", bs[0] - real[0]));
            for (TacticCatalogue.Step s : steps) {
                Tactic t = of(List.of(s));
                double[] ss = stats(league(e, t, t, e.pairs() * 2, SEED));
                Interval d = ppmDiff(e, t, plain(), e.pairs(), SEED + 7000);
                String note = Math.abs(ss[0] - bs[0]) > 0.5 ? "goals shift beyond 0.5/game"
                        : d.lo() > BAND || d.hi() < -BAND ? "beyond the luck band" : "";
                b.append(String.format(Locale.ROOT,
                        "%-7s %-26s %6d %7.2f %6.1f %6.1f %6.1f %+8.2f %+9.2f %+.2f [%+.2f,%+.2f] %s%n", e.id(),
                        s.ref(), e.pairs() * 2, ss[0], ss[1], ss[2], ss[3], ss[0] - bs[0], ss[0] - real[0], d.mean(),
                        d.lo(), d.hi(), note));
            }
        }
        b.append("elapsed ms: ").append(System.currentTimeMillis() - t0).append(NL);
        write("cal66-steps.txt", b.toString());
    }

    @Test
    void dominantStrategySweep() throws IOException {
        long t0 = System.currentTimeMillis();
        Map<String, List<TacticCatalogue.Step>> modern = modernSettings();
        Random rnd = new Random(SEED);
        List<List<TacticCatalogue.Step>> combos = new ArrayList<>();
        for (int i = 0; i < COMBOS + OPPONENTS; i++) {
            List<TacticCatalogue.Step> pick = new ArrayList<>();
            modern.forEach((id, steps) -> pick.add(steps.get(rnd.nextInt(steps.size()))));
            combos.add(pick);
        }
        List<Tactic> opponents = new ArrayList<>();
        List<String> opponentNames = new ArrayList<>();
        opponents.add(plain());
        opponentNames.add("default");
        for (int i = 0; i < OPPONENTS; i++) {
            opponents.add(of(combos.get(COMBOS + i)));
            opponentNames.add("random#" + i + " " + name(combos.get(COMBOS + i)));
        }
        StringBuilder all = new StringBuilder();
        StringBuilder dominant = new StringBuilder();
        all.append("CAL-66 dominant-strategy sweep (TAC66-19): ").append(COMBOS).append(" random combinations over ")
                .append(modern.keySet()).append(" against ").append(opponents.size()).append(" opponents ")
                .append(opponentNames).append("; DOMINANT = above ").append(BAND)
                .append(" ppm with the interval above 0 against ALL.").append(NL);
        int flagged = 0;
        for (Engine e : engines()) {
            all.append(NL).append(e.id()).append(" (").append(e.sweepPairs() * 2).append(" matches per pairing)")
                    .append(NL);
            for (int c = 0; c < COMBOS; c++) {
                Tactic t = of(combos.get(c));
                boolean dom = true;
                double min = Double.MAX_VALUE;
                StringBuilder per = new StringBuilder();
                for (int o = 0; o < opponents.size(); o++) {
                    Interval d = ppmDiff(e, t, opponents.get(o), e.sweepPairs(), SEED + 100L * c + o);
                    per.append(String.format(Locale.ROOT, " %+.2f", d.mean()));
                    min = Math.min(min, d.mean());
                    dom &= d.mean() > BAND && d.lo() > 0;
                }
                all.append(String.format(Locale.ROOT, "  %s | min %+.2f |%s%s%n", name(combos.get(c)), min, per,
                        dom ? "  <- DOMINANT" : ""));
                if (dom) {
                    flagged++;
                    dominant.append(e.id()).append(": ").append(name(combos.get(c))).append(" (ppm vs ")
                            .append(opponentNames).append(":").append(per).append(")").append(NL);
                }
            }
        }
        String verdict = flagged == 0 ? "no dominant combination found in this run"
                : flagged + " dominant combination(s), a balance bug (D31):";
        all.append(NL).append(verdict).append(NL).append("elapsed ms: ").append(System.currentTimeMillis() - t0)
                .append(NL);
        write("cal66-sweep.txt", all.toString());
        write("dominant.txt", verdict + NL + dominant);
    }

    private static String name(List<TacticCatalogue.Step> steps) {
        StringBuilder sb = new StringBuilder();
        for (TacticCatalogue.Step s : steps) {
            if (!s.id().equals(defaultOf(s.setting()))) {
                sb.append(sb.length() == 0 ? "" : "+").append(s.ref());
            }
        }
        return sb.length() == 0 ? "default" : sb.toString();
    }

    private static void write(String file, String text) throws IOException {
        System.out.println(text);
        Files.createDirectories(OUT);
        java.util.Map<String, Object> st = new java.util.TreeMap<>(DumpStamp.systemSettings());
        st.put("seed", SEED);
        st.put("pairs", PAIRS);
        st.put("ecsPairs", ECS_PAIRS);
        st.put("combos", COMBOS);
        st.put("opponents", OPPONENTS);
        st.put("sweepPairs", SWEEP_PAIRS);
        st.put("sweepEcsPairs", SWEEP_ECS_PAIRS);
        DumpStamp.write(OUT.resolve(file), "Cal66StepsAdvisoryTest", st, text);
    }
}

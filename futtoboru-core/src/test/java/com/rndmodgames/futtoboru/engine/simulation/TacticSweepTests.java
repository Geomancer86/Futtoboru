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
import com.rndmodgames.futtoboru.engine.simulation.TacticSweepStats.Flag;
import com.rndmodgames.futtoboru.engine.simulation.TacticSweepStats.Interval;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticPresets;
import com.rndmodgames.futtoboru.engine.tactics.TacticSheetView;

/**
 * TAC-12 (Tactics Core, section 5.5 "Developer sweep"): fans will mass-test the tactics within days, so the developers
 * do it first. For every catalogue step (and every shape) it plays paired seeded matches step-vs-default between two
 * equal generated squads, each pairing in both home/away orders, on BOTH engines; then a round-robin of the sourced
 * presets. It reports per step the points-per-match difference with a 95% interval, win share, goals shifts against a
 * default-vs-default control, and the flags DOMINANT / TRAP / USELESS / UNDERPOWERED ({@link TacticSweepStats}).
 *
 * <p>Advisory: it never changes a result and never fails on a flag (only on an exception); the report is read by a
 * human. Tag {@code sweep}: left out of every normal tier (fast, slow, full, soak) and run by Jenkins' nightly stage.
 * Locally: {@code ./mvnw -pl futtoboru-core -Psingle-test test -Dtest=TacticSweepTests} (docs/BUILD.md).
 *
 * <p>Properties (all optional): {@code sweep.instantPairs} (1000), {@code sweep.ecsPairs} (16), {@code sweep.presetPairs}
 * instant (200) and {@code sweep.ecsPresetPairs} (6), {@code sweep.luckBand} points per match (0.25), {@code sweep.goalPower} goals per match an unmoved step must be able to show (0.12),
 * {@code sweep.engines} (instant,ecs), {@code sweep.settings} (comma list of setting ids to limit the run),
 * {@code sweep.seed} (1888), {@code sweep.threads} (all cores), {@code sweep.out} (target).
 */
@Tag("sweep")
class TacticSweepTests {

    private static final LocalDateTime KICK_OFF = LocalDateTime.of(1888, 9, 8, 15, 30);
    private static final int SEASON = 1888;
    private static final String NL = System.lineSeparator();

    private static final int INSTANT_PAIRS = Integer.getInteger("sweep.instantPairs", 1000);
    private static final int ECS_PAIRS = Integer.getInteger("sweep.ecsPairs", 16);
    private static final int PRESET_PAIRS = Integer.getInteger("sweep.presetPairs", 200);
    private static final int ECS_PRESET_PAIRS = Integer.getInteger("sweep.ecsPresetPairs", 6);
    private static final double BAND = Double.parseDouble(System.getProperty("sweep.luckBand", "0.25"));
    private static final double GOAL_POWER = Double.parseDouble(System.getProperty("sweep.goalPower", "0.12"));
    private static final long SEED = Long.getLong("sweep.seed", 1888L);
    private static final int THREADS = Integer.getInteger("sweep.threads", Runtime.getRuntime().availableProcessors());

    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    /** One engine: how many pairs it can afford and how to make one (one per thread, engines keep state). */
    private record Engine(String id, int pairs, int presetPairs, Supplier<MatchEngine> make) {
    }

    /** What one tactic did against another over the paired matches (from the first tactic's side). */
    private record Played(int[] gf, int[] ga) {
        int n() {
            return gf.length;
        }

        double[] points() {
            double[] x = new double[n()];
            for (int i = 0; i < x.length; i++) {
                x[i] = TacticSweepStats.points(gf[i], ga[i]);
            }
            return x;
        }

        /**
         * Points of the first side minus points of the second, one value per pairing (the mean of its two matches, so
         * the home advantage cancels and the interval counts pairings, not matches).
         */
        double[] pointsDiff() {
            double[] x = new double[n() / 2];
            for (int i = 0; i < x.length; i++) {
                double d = 0;
                for (int k = 2 * i; k < 2 * i + 2; k++) {
                    d += TacticSweepStats.points(gf[k], ga[k]) - TacticSweepStats.points(ga[k], gf[k]);
                }
                x[i] = d / 2;
            }
            return x;
        }

        double[] goalsFor() {
            return toDouble(gf);
        }

        double[] goalsAgainst() {
            return toDouble(ga);
        }

        double[] gdSquared() {
            double[] x = new double[n()];
            for (int i = 0; i < x.length; i++) {
                x[i] = (double) (gf[i] - ga[i]) * (gf[i] - ga[i]);
            }
            return x;
        }

        int wins() {
            int w = 0;
            for (int i = 0; i < n(); i++) {
                w += gf[i] > ga[i] ? 1 : 0;
            }
            return w;
        }

        int draws() {
            int d = 0;
            for (int i = 0; i < n(); i++) {
                d += gf[i] == ga[i] ? 1 : 0;
            }
            return d;
        }

        private static double[] toDouble(int[] a) {
            double[] x = new double[a.length];
            for (int i = 0; i < a.length; i++) {
                x[i] = a[i];
            }
            return x;
        }
    }

    /** One report row. */
    private record Row(String engine, String ref, int n, Interval ppm, Interval win, Interval gf, Interval ga,
            Interval gd2, Flag flag, String note) {
    }

    private static Tactic plain() {
        return new Tactic(Tactic.DEFAULT_ID, null, TeamShape.TWO_THREE_FIVE, KICK_OFF);
    }

    private static Tactic of(TacticCatalogue.Step step) {
        Tactic t = new Tactic("sweep", null, TeamShape.TWO_THREE_FIVE, KICK_OFF);
        TacticSheetView.choose(t, step, CAT);
        return t;
    }

    private static TeamSheet sheet(Club club, Tactic t) {
        TeamSheet s = MatchEngineContractTests.sheet(club);
        s.applyTactic(t);
        return s;
    }

    /**
     * {@code pairs} seeded pairings of tactic {@code a} against {@code b}, each played twice (a at home, then a away on
     * the same seed): equal generated squads (the level moves with the pairing, the same for both sides), dry pitch.
     * Results are by index, so the run is deterministic whatever the thread count.
     */
    private static Played play(Engine engine, Tactic a, Tactic b, int pairs, long seedBase) {
        int[] gf = new int[pairs * 2];
        int[] ga = new int[pairs * 2];
        ThreadLocal<MatchEngine> mine = ThreadLocal.withInitial(engine.make());
        ForkJoinPool pool = new ForkJoinPool(Math.max(1, THREADS));
        try {
            pool.submit(() -> IntStream.range(0, pairs).parallel().forEach(i -> {
                float level = 11 + i % 5;
                Club c1 = MatchEngineContractTests.club(1, 100, level);
                Club c2 = MatchEngineContractTests.club(2, 200, level);
                String key = "sweep" + (seedBase + i);
                MatchOutcome home = mine.get().play(fixture(key, c1, c2, sheet(c1, a), sheet(c2, b)),
                        RandomSource.seeded(seedBase + i).fork("match:" + key));
                gf[2 * i] = home.homeGoals();
                ga[2 * i] = home.awayGoals();
                MatchOutcome away = mine.get().play(fixture(key, c2, c1, sheet(c2, b), sheet(c1, a)),
                        RandomSource.seeded(seedBase + i).fork("match:" + key));
                gf[2 * i + 1] = away.awayGoals();
                ga[2 * i + 1] = away.homeGoals();
            })).get();
        } catch (Exception e) {
            throw new IllegalStateException("sweep match failed", e);
        } finally {
            pool.shutdown();
        }
        return new Played(gf, ga);
    }

    private static MatchFixture fixture(String key, Club home, Club away, TeamSheet hs, TeamSheet as) {
        return new MatchFixture(key, home, away, KICK_OFF, MatchWeather.DRY, false, hs, as, List.of(), List.of(),
                InjuryRules.current());
    }

    private static boolean expectsEffect(String engine, TacticCatalogue.Step s) {
        if ("instant".equals(engine)) {
            TacticCatalogue.Instant i = s.instant();
            return i != null && (i.attack() != 1.0 || i.defence() != 1.0 || i.variance() != 0.0
                    || i.conditions().values().stream().anyMatch(f -> !f.neutral()));
        }
        return s.ecs() != null && (!s.ecs().knobs().isEmpty() || s.ecs().plans() != null) || s.shape() != null
                && s.shape() != TeamShape.TWO_THREE_FIVE;
    }

    private static Interval shift(double[] x, double control) {
        return TacticSweepStats.meanCi(x).shifted(-control);
    }

    private static Row row(Engine engine, String ref, Played p, Played control, boolean expects, boolean countered,
            String note) {
        Interval ppm = TacticSweepStats.meanCi(p.pointsDiff());
        Interval gf = shift(p.goalsFor(), TacticSweepStats.mean(control.goalsFor()));
        Interval ga = shift(p.goalsAgainst(), TacticSweepStats.mean(control.goalsAgainst()));
        Interval gd2 = shift(p.gdSquared(), TacticSweepStats.mean(control.gdSquared()));
        Flag flag = TacticSweepStats.flag(ppm, new Interval[] { gf, ga, gd2 }, expects, countered, BAND, GOAL_POWER);
        return new Row(engine.id(), ref, p.n(), ppm, TacticSweepStats.wilson(p.wins(), p.n()), gf, ga, gd2, flag, note);
    }

    private static List<Engine> engines() {
        List<String> want = List.of(System.getProperty("sweep.engines", "instant,ecs").split(","));
        List<Engine> out = new ArrayList<>();
        if (want.contains("instant")) {
            out.add(new Engine("instant", INSTANT_PAIRS, PRESET_PAIRS, InstantMatchEngine::new));
        }
        if (want.contains("ecs")) {
            out.add(new Engine("ecs", ECS_PAIRS, ECS_PRESET_PAIRS, EcsMatchEngineAdapter::new));
        }
        return out;
    }

    @Test
    void sweep() throws IOException {
        long t0 = System.currentTimeMillis();
        List<String> only = System.getProperty("sweep.settings") == null ? List.of()
                : List.of(System.getProperty("sweep.settings").split(","));
        List<Row> rows = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        List<String> presetLines = new ArrayList<>();
        List<String> controls = new ArrayList<>();
        for (Engine engine : engines()) {
            Played control = play(engine, plain(), plain(), engine.pairs(), SEED);
            controls.add(String.format(Locale.ROOT, "%s control (default vs default, %d matches): goals %.2f - %.2f, "
                    + "points diff %.3f (must be about 0)", engine.id(), control.n(),
                    TacticSweepStats.mean(control.goalsFor()), TacticSweepStats.mean(control.goalsAgainst()),
                    TacticSweepStats.mean(control.pointsDiff())));
            for (TacticCatalogue.Setting setting : CAT.settings()) {
                if (!only.isEmpty() && !only.contains(setting.id())) {
                    continue;
                }
                for (TacticCatalogue.Step step : setting.steps()) {
                    if (step.id().equals(setting.defaultId())) {
                        continue;
                    }
                    if (step.needsEngine() || !step.allowedIn(SEASON)) {
                        if ("instant".equals(engine.id()) || rows.isEmpty()) {
                            skipped.add(step.ref() + (step.needsEngine() ? " (needs engine, plays the default)"
                                    : " (era gate, not allowed in " + SEASON + ")"));
                        }
                        continue;
                    }
                    Played p = play(engine, of(step), plain(), engine.pairs(), SEED);
                    boolean expects = expectsEffect(engine.id(), step);
                    Row r = row(engine, step.ref(), p, control, expects, false, "");
                    if (r.flag() == Flag.DOMINANT) {
                        r = countered(engine, step, p, control, expects);
                    }
                    rows.add(r);
                }
            }
            presetLines.addAll(presets(engine));
        }
        report(rows, skipped, controls, presetLines, System.currentTimeMillis() - t0);
    }

    /** A dominant step: does any counter of the catalogue beat it in play? */
    private static Row countered(Engine engine, TacticCatalogue.Step step, Played p, Played control, boolean expects) {
        List<String> beaten = new ArrayList<>();
        List<String> tried = new ArrayList<>();
        for (TacticCatalogue.Counter c : CAT.counters()) {
            if (!c.opponent().equals(step.ref())) {
                continue;
            }
            TacticCatalogue.Step counter = CAT.step(c.side());
            if (counter == null) {
                continue;
            }
            Played q = play(engine, of(counter), of(step), engine.pairs(), SEED + 5000);
            Interval d = TacticSweepStats.meanCi(q.pointsDiff());
            tried.add(String.format(Locale.ROOT, "%s %+.2f", c.side(), d.mean()));
            if (d.mean() > 0 && d.lo() > 0) {
                beaten.add(c.side());
            }
        }
        String note = tried.isEmpty() ? "no counter in the catalogue" : "counters tried: " + String.join(", ", tried);
        Row r = row(engine, step.ref(), p, control, expects, !beaten.isEmpty(), note);
        return r;
    }

    /** Round-robin of the sourced presets: each against every other, points per match of the row side. */
    private static List<String> presets(Engine engine) {
        List<String> out = new ArrayList<>();
        List<TacticPresets.Preset> list = TacticPresets.loadDefault().presets();
        if (list.size() < 2) {
            return out;
        }
        Map<String, List<Double>> perPreset = new LinkedHashMap<>();
        StringBuilder grid = new StringBuilder();
        for (TacticPresets.Preset a : list) {
            perPreset.put(a.id(), new ArrayList<>());
        }
        for (int i = 0; i < list.size(); i++) {
            for (int j = i + 1; j < list.size(); j++) {
                Played p = play(engine, preset(list.get(i)), preset(list.get(j)), engine.presetPairs(),
                        SEED + 9000 + 31L * i + j);
                Interval d = TacticSweepStats.meanCi(p.pointsDiff());
                double ppm = TacticSweepStats.mean(p.points());
                perPreset.get(list.get(i).id()).add(d.mean());
                perPreset.get(list.get(j).id()).add(-d.mean());
                grid.append(String.format(Locale.ROOT, "  %s vs %s: %+.2f points per match [%+.2f, %+.2f] (%.2f ppm)%s%n",
                        list.get(i).id(), list.get(j).id(), d.mean(), d.lo(), d.hi(), ppm,
                        TacticSweepStats.beatsBeyondLuck(d, BAND) ? "  <- beyond the luck band"
                                : TacticSweepStats.losesBeyondLuck(d, BAND) ? "  <- loses beyond the luck band" : ""));
            }
        }
        out.add(engine.id() + " presets, " + engine.presetPairs() * 2 + " matches per pairing:");
        for (Map.Entry<String, List<Double>> e : perPreset.entrySet()) {
            double avg = e.getValue().stream().mapToDouble(Double::doubleValue).average().orElse(0);
            out.add(String.format(Locale.ROOT, "  %s: mean %+.2f points per match against the others%s", e.getKey(), avg,
                    avg > BAND ? "  <- DOMINANT preset?" : ""));
        }
        out.add(grid.toString().stripTrailing());
        return out;
    }

    private static Tactic preset(TacticPresets.Preset p) {
        Tactic t = new Tactic(p.id(), p.id(), TeamShape.TWO_THREE_FIVE, KICK_OFF);
        TacticCatalogue.Setting shapes = CAT.setting(TacticCatalogue.SHAPE);
        TacticCatalogue.Step shape = shapes == null ? null : shapes.step(p.shape());
        TacticSheetView.choose(t, shape, CAT);
        for (Map.Entry<String, String> e : p.steps().entrySet()) {
            TacticSheetView.choose(t, CAT.step(e.getKey(), e.getValue()), CAT);
        }
        return t;
    }

    private static void report(List<Row> rows, List<String> skipped, List<String> controls, List<String> presetLines,
            long ms) throws IOException {
        StringBuilder txt = new StringBuilder(summary(rows)).append(NL);
        txt.append("TAC-12 tactic sweep: luck band ").append(BAND).append(" points per match (about ")
                .append(Math.round(BAND * 38)).append(" points over 38 matches), 95% intervals, seed ").append(SEED)
                .append(", ").append(ms / 1000).append(" s").append(NL);
        controls.forEach(c -> txt.append(c).append(NL));
        txt.append(NL).append(String.format("%-8s %-26s %5s %-22s %-8s %-7s %-7s %-7s %s%n", "engine", "step", "n",
                "ppm diff [95% CI]", "win%", "dGF", "dGA", "dGD2", "flag"));
        for (Row r : rows) {
            txt.append(String.format(Locale.ROOT, "%-8s %-26s %5d %+.2f [%+.2f,%+.2f]    %5.1f%%  %+.2f   %+.2f   %+.2f   %s%s%n",
                    r.engine(), r.ref(), r.n(), r.ppm().mean(), r.ppm().lo(), r.ppm().hi(), r.win().mean() * 100,
                    r.gf().mean(), r.ga().mean(), r.gd2().mean(), r.flag() == null ? "" : r.flag(),
                    r.note().isEmpty() ? "" : "  (" + r.note() + ")"));
        }
        txt.append(NL).append("Presets (round-robin):").append(NL);
        presetLines.forEach(l -> txt.append(l).append(NL));
        if (!skipped.isEmpty()) {
            txt.append(NL).append("Not swept: ").append(String.join("; ", skipped)).append(NL);
        }
        txt.append(NL).append("Flags: DOMINANT = beats the default by more than the luck band, interval above 0, no")
                .append(" counter beats it; TRAP = loses beyond the band; USELESS = a stated effect that shows nowhere")
                .append(" with enough matches; UNDERPOWERED = nothing seen but too few matches.").append(NL);
        Path dir = Path.of(System.getProperty("sweep.out", "target"));
        Files.createDirectories(dir);
        DumpStamp.write(dir.resolve("tactic-sweep.txt"), txt);
        Files.writeString(dir.resolve("tactic-sweep.html"), html(rows, controls, presetLines, txt.length()),
                StandardCharsets.UTF_8);
        System.out.println(summary(rows));
        System.out.println(txt);
    }

    private static String summary(List<Row> rows) {
        Map<Flag, List<String>> by = new LinkedHashMap<>();
        for (Row r : rows) {
            if (r.flag() != null) {
                by.computeIfAbsent(r.flag(), k -> new ArrayList<>()).add(r.engine() + ":" + r.ref());
            }
        }
        StringBuilder s = new StringBuilder("TAC-12 sweep summary: " + rows.size() + " step results");
        for (Flag f : Flag.values()) {
            s.append("; ").append(f).append(" ").append(by.getOrDefault(f, List.of()).size());
            if (f != Flag.UNDERPOWERED && by.containsKey(f)) {
                s.append(" ").append(by.get(f));
            }
        }
        return s.toString();
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String html(List<Row> rows, List<String> controls, List<String> presetLines, int ignored) {
        StringBuilder h = new StringBuilder("<!DOCTYPE html><html><head><meta charset=\"utf-8\">"
                + "<title>Tactic sweep</title><style>body{font-family:sans-serif;margin:1.5em}"
                + "table{border-collapse:collapse}td,th{border:1px solid #bbb;padding:2px 8px;text-align:right}"
                + "td:first-child,td:nth-child(2),td:last-child{text-align:left}"
                + ".DOMINANT,.DOMINANT_COUNTERED{background:#fcd}.TRAP{background:#fec}.USELESS{background:#ddd}"
                + ".UNDERPOWERED{background:#eef}</style></head><body><h1>Tactic sweep (TAC-12)</h1><p>Luck band ")
                .append(BAND).append(" points per match; 95% intervals; positive = better than the default.</p>");
        controls.forEach(c -> h.append("<p>").append(esc(c)).append("</p>"));
        h.append("<table><tr><th>engine</th><th>step</th><th>n</th><th>ppm diff</th><th>95% CI</th><th>win %</th>"
                + "<th>dGF</th><th>dGA</th><th>dGD&sup2;</th><th>flag</th></tr>");
        for (Row r : rows) {
            h.append(String.format(Locale.ROOT,
                    "<tr class=\"%s\"><td>%s</td><td>%s</td><td>%d</td><td>%+.2f</td><td>[%+.2f, %+.2f]</td>"
                            + "<td>%.1f</td><td>%+.2f</td><td>%+.2f</td><td>%+.2f</td><td>%s%s</td></tr>",
                    r.flag() == null ? "" : r.flag(), r.engine(), esc(r.ref()), r.n(), r.ppm().mean(), r.ppm().lo(),
                    r.ppm().hi(), r.win().mean() * 100, r.gf().mean(), r.ga().mean(), r.gd2().mean(),
                    r.flag() == null ? "" : r.flag(), r.note().isEmpty() ? "" : " (" + esc(r.note()) + ")"));
        }
        h.append("</table><h2>Presets</h2><pre>");
        presetLines.forEach(l -> h.append(esc(l)).append('\n'));
        return h.append("</pre></body></html>").toString();
    }
}

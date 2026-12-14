package com.rndmodgames.futtoboru.engine.simulation;

import com.rndmodgames.futtoboru.DumpStamp;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ForkJoinPool;
import java.util.function.Supplier;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.TacticSweepStats.Interval;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticSheetView;

/**
 * TAC66-31 (D86, CAL-66 advisory): where each engine sits against the dated per-country bands of
 * {@code src/test/resources/cal66/bands.json} (England and Argentina 1965-75; sourced rows computed from the real
 * results, the rest labelled placeholder), and how the shapes the country knows in that season move the numbers.
 * Per band and engine: seeded fixtures between equal generated squads on the band's first season, both sides on the
 * era default; then each shape step the catalogue allows in that country and season, both sides playing it (goals/game,
 * H/D/A, direction against the placeholder expectation) and the shape against the default (points per match
 * difference, 95% interval). A round-robin over the shapes flags a DOMINANT one (better than every other shape with
 * its interval above zero), a balance bug (D31). Report only: it fails on a crash, never on a band miss. Writes
 * {@code target/cal66-bands.txt} and {@code target/cal66-bands.json}.
 *
 * <p>Tier {@code long} (SPD-01, Jenkins TOSHIBA). Properties: {@code cal66b.pairs} (100 instant pairings),
 * {@code cal66b.ecsPairs} (6), {@code cal66b.engines} (instant,ecs), {@code cal66b.bands} (id filter, comma list),
 * {@code cal66b.maxShapes} (all), {@code cal66b.seed} (1965), {@code cal66b.luckBand} (0.25), {@code cal66b.out}
 * (target).
 */
@Tag("long")
class Cal66BandsAdvisoryTest {

    private static final String NL = System.lineSeparator();
    private static final int PAIRS = Integer.getInteger("cal66b.pairs", 100);
    private static final int ECS_PAIRS = Integer.getInteger("cal66b.ecsPairs", 6);
    private static final int MAX_SHAPES = Integer.getInteger("cal66b.maxShapes", 99);
    private static final long SEED = Long.getLong("cal66b.seed", 1965L);
    private static final double BAND = Double.parseDouble(System.getProperty("cal66b.luckBand", "0.25"));
    private static final Path OUT = Path.of(System.getProperty("cal66b.out", "target"));
    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    record Band(String id, String country, int from, int to, double goalsLo, double goalsHi, double homeLo,
            double homeHi, double drawLo, double drawHi, String confidence, String source, String competition) {
    }

    record Expect(String country, String shape, int from, String goals, String confidence) {
    }

    record Engine(String id, int pairs, Supplier<MatchEngine> make) {
    }

    static List<Band> bands() {
        List<Band> out = new ArrayList<>();
        for (JsonValue r = root().get("bands").child; r != null; r = r.next) {
            out.add(new Band(r.getString("id"), r.getString("country"), r.getInt("fromSeason"), r.getInt("toSeason"),
                    r.getDouble("goalsLo"), r.getDouble("goalsHi"), r.getDouble("homeLo"), r.getDouble("homeHi"),
                    r.getDouble("drawLo"), r.getDouble("drawHi"), r.getString("confidence"), r.getString("source"),
                    r.getString("competition", null)));
        }
        return out;
    }

    static List<Expect> expectations() {
        List<Expect> out = new ArrayList<>();
        for (JsonValue r = root().get("shapeExpect").child; r != null; r = r.next) {
            out.add(new Expect(r.getString("country"), r.getString("shape"), r.getInt("fromSeason"),
                    r.getString("goals"), r.getString("confidence")));
        }
        return out;
    }

    private static JsonValue root() {
        try (InputStream in = Cal66BandsAdvisoryTest.class.getClassLoader().getResourceAsStream("cal66/bands.json")) {
            return new JsonReader().parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException ex) {
            throw new IllegalStateException("cal66/bands.json", ex);
        }
    }

    private static List<Engine> engines() {
        List<String> want = List.of(System.getProperty("cal66b.engines", "instant,ecs").split(","));
        List<Engine> out = new ArrayList<>();
        if (want.contains("instant")) {
            out.add(new Engine("instant", PAIRS, InstantMatchEngine::new));
        }
        if (want.contains("ecs")) {
            out.add(new Engine("ecs", ECS_PAIRS, EcsMatchEngineAdapter::new));
        }
        return out;
    }

    /** The shape steps (not the era default) the catalogue allows in {@code country} in {@code season}. */
    private static List<TacticCatalogue.Step> shapes(String country, int season) {
        TacticCatalogue.Setting s = CAT.setting(TacticCatalogue.SHAPE);
        List<TacticCatalogue.Step> out = new ArrayList<>();
        for (TacticCatalogue.Step x : s.steps()) {
            if (!x.needsEngine() && x.allowedIn(season, country) && x.shape() != null && !x.id().equals(s.defaultId())) {
                out.add(x);
            }
        }
        return out.size() > MAX_SHAPES ? out.subList(0, MAX_SHAPES) : out;
    }

    private static Tactic tactic(TacticCatalogue.Step shape, LocalDateTime when) {
        Tactic t = new Tactic("cal66b", null, TeamShape.TWO_THREE_FIVE, when);
        if (shape != null) {
            TacticSheetView.choose(t, shape, CAT);
        }
        return t;
    }

    /**
     * CAL-INSTANT-ARG: one band fixture between equal generated squads, both clubs of the band's country and the match
     * in the band's league ({@code competition}), so both engines read that country's and league's rows of
     * {@code era/scoring.json}. Before, the clubs had no country and the match no competition: every band read only
     * the general post-war row (the instant result's "3.6 goals" smoke hint on Argentina, whose real row plays 2.3).
     */
    static MatchFixture fixture(Band b, long seed, int i, Tactic h, Tactic a, LocalDateTime when) {
        float level = 11 + i % 5;
        Club c1 = MatchEngineContractTests.club(1, 100, level);
        Club c2 = MatchEngineContractTests.club(2, 200, level);
        Country country = new Country();
        country.setDataId(b.country());
        c1.setCountry(country);
        c2.setCountry(country);
        TeamSheet hs = MatchEngineContractTests.sheet(c1);
        hs.applyTactic(h);
        TeamSheet as = MatchEngineContractTests.sheet(c2);
        as.applyTactic(a);
        return new MatchFixture("cal66b-" + seed, c1, c2, when, MatchWeather.DRY, false, hs, as, List.of(), List.of(),
                InjuryRules.current(), null, b.competition());
    }

    private static int[][] league(Engine e, Band b, Tactic h, Tactic a, int pairs, long seedBase,
            LocalDateTime when) {
        int[][] r = new int[pairs][];
        ThreadLocal<MatchEngine> mine = ThreadLocal.withInitial(e.make());
        ForkJoinPool pool = new ForkJoinPool(Math.max(1, Runtime.getRuntime().availableProcessors() / 2));
        try {
            pool.submit(() -> IntStream.range(0, pairs).parallel().forEach(i -> {
                MatchFixture f = fixture(b, seedBase + i, i, h, a, when);
                MatchOutcome o = mine.get().play(f, RandomSource.seeded(seedBase + i).fork("match:" + f.matchKey()));
                r[i] = new int[] { o.homeGoals(), o.awayGoals() };
            })).get();
        } catch (Exception ex) {
            throw new IllegalStateException("cal66b match failed", ex);
        } finally {
            pool.shutdown();
        }
        return r;
    }

    private static Interval ppmDiff(Engine e, Band band, Tactic a, Tactic b, int pairs, long seedBase,
            LocalDateTime when) {
        int[][] home = league(e, band, a, b, pairs, seedBase, when);
        int[][] away = league(e, band, b, a, pairs, seedBase, when);
        double[] x = new double[pairs];
        for (int i = 0; i < pairs; i++) {
            double d = TacticSweepStats.points(home[i][0], home[i][1]) - TacticSweepStats.points(home[i][1], home[i][0])
                    + TacticSweepStats.points(away[i][1], away[i][0]) - TacticSweepStats.points(away[i][0], away[i][1]);
            x[i] = d / 2;
        }
        return TacticSweepStats.meanCi(x);
    }

    /** goals/game, home %, draw %, away %. */
    static double[] stats(int[][] s) {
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

    /** low / in / high of {@code v} against [{@code lo}, {@code hi}]. */
    static String where(double v, double lo, double hi) {
        return v < lo ? "below" : v > hi ? "above" : "in";
    }

    static String direction(double delta) {
        return delta < -0.15 ? "lower" : delta > 0.15 ? "higher" : "neutral";
    }

    @Test
    void enginesAgainstTheBands() throws IOException {
        long t0 = System.currentTimeMillis();
        String only = System.getProperty("cal66b.bands", "");
        List<Expect> expect = expectations();
        StringBuilder txt = new StringBuilder();
        StringBuilder json = new StringBuilder("{\"seed\":" + SEED + ",\"rows\":[");
        txt.append("CAL-66 bands advisory (TAC66-31): equal generated squads on the band's first season, both sides ")
                .append("on one shape; band = per-country dated target (placeholder rows are unsourced); ")
                .append("vs default ppm [95%]; seed ").append(SEED).append(NL);
        txt.append(String.format(Locale.ROOT, "%-7s %-18s %-11s %-18s %6s %7s %6s %6s %6s %-5s %-5s %-5s %-24s %-9s %s%n",
                "engine", "band", "conf", "shape", "games", "g/game", "home%", "draw%", "away%", "goals", "home", "draw",
                "vs default ppm", "expected", "note"));
        boolean first = true;
        int dominant = 0;
        for (Band b : bands()) {
            if (!only.isBlank() && !List.of(only.split(",")).contains(b.id())) {
                continue;
            }
            LocalDateTime when = LocalDateTime.of(b.from(), 8, 21, 15, 0);
            List<TacticCatalogue.Step> shapes = shapes(b.country(), b.from());
            for (Engine e : engines()) {
                int n = e.pairs() * 2;
                Tactic plain = tactic(null, when);
                double[] base = stats(league(e, b, plain, plain, n, SEED, when));
                List<Object[]> rows = new ArrayList<>();
                rows.add(new Object[] { "(default)", base, null, "" });
                for (TacticCatalogue.Step s : shapes) {
                    Tactic t = tactic(s, when);
                    double[] ss = stats(league(e, b, t, t, n, SEED, when));
                    Interval d = ppmDiff(e, b, t, plain, e.pairs(), SEED + 7000, when);
                    rows.add(new Object[] { s.id(), ss, d, "" });
                }
                // round robin: is any shape better than every other shape (and the default)?
                List<Tactic> all = new ArrayList<>();
                all.add(plain);
                shapes.forEach(s -> all.add(tactic(s, when)));
                List<String> names = new ArrayList<>();
                names.add("(default)");
                shapes.forEach(s -> names.add(s.id()));
                String dom = "";
                for (int i = 0; i < all.size() && all.size() > 2; i++) {
                    boolean winsAll = true;
                    for (int j = 0; j < all.size() && winsAll; j++) {
                        if (i != j) {
                            Interval d = ppmDiff(e, b, all.get(i), all.get(j), Math.max(10, e.pairs() / 2),
                                    SEED + 9000L + 100L * i + j, when);
                            winsAll = d.mean() > BAND && d.lo() > 0;
                        }
                    }
                    if (winsAll) {
                        dom = dom + names.get(i) + " ";
                        dominant++;
                    }
                }
                for (Object[] row : rows) {
                    String name = (String) row[0];
                    double[] s = (double[]) row[1];
                    Interval d = (Interval) row[2];
                    String exp = expect.stream().filter(x -> x.country().equals(b.country()) && x.shape().equals(name)
                            && x.from() <= b.from()).map(Expect::goals).findFirst().orElse("-");
                    String got = d == null ? "-" : direction(s[0] - base[0]);
                    String note = d != null && !exp.equals("-") && !exp.equals(got) ? "differs from expected" : "";
                    if (d != null && Math.abs(d.mean()) > BAND && (d.lo() > 0 || d.hi() < 0)) {
                        note += (note.isEmpty() ? "" : "; ") + "beyond the luck band";
                    }
                    txt.append(String.format(Locale.ROOT,
                            "%-7s %-18s %-11s %-18s %6d %7.2f %6.1f %6.1f %6.1f %-5s %-5s %-5s %-24s %-9s %s%n", e.id(),
                            b.id(), b.confidence(), name, n, s[0], s[1], s[2], s[3], where(s[0], b.goalsLo(), b.goalsHi()),
                            where(s[1], b.homeLo(), b.homeHi()), where(s[2], b.drawLo(), b.drawHi()),
                            d == null ? "-" : String.format(Locale.ROOT, "%+.2f [%+.2f,%+.2f]", d.mean(), d.lo(), d.hi()),
                            exp + "/" + got, note));
                    json.append(first ? "" : ",").append(String.format(Locale.ROOT,
                            "{\"engine\":\"%s\",\"band\":\"%s\",\"confidence\":\"%s\",\"shape\":\"%s\",\"games\":%d,"
                                    + "\"goals\":%.3f,\"home\":%.1f,\"draw\":%.1f,\"away\":%.1f,\"goalsVsBand\":\"%s\","
                                    + "\"homeVsBand\":\"%s\",\"drawVsBand\":\"%s\",\"ppmVsDefault\":%s}", e.id(), b.id(),
                            b.confidence(), name, n, s[0], s[1], s[2], s[3], where(s[0], b.goalsLo(), b.goalsHi()),
                            where(s[1], b.homeLo(), b.homeHi()), where(s[2], b.drawLo(), b.drawHi()),
                            d == null ? "null" : String.format(Locale.ROOT, "%.3f", d.mean())));
                    first = false;
                }
                txt.append(String.format(Locale.ROOT, "%-7s %-18s dominant shape: %s%n", e.id(), b.id(),
                        dom.isEmpty() ? "none" : dom.trim() + "  <- balance bug (D31)"));
            }
        }
        json.append("],\"dominantShapes\":").append(dominant).append("}");
        txt.append("elapsed ms: ").append(System.currentTimeMillis() - t0).append(NL);
        System.out.println(txt);
        Files.createDirectories(OUT);
        java.util.Map<String, Object> st = new java.util.TreeMap<>(DumpStamp.systemSettings());
        st.put("seed", SEED);
        st.put("pairs", PAIRS);
        st.put("ecsPairs", ECS_PAIRS);
        st.put("maxShapes", MAX_SHAPES);
        DumpStamp.write(OUT.resolve("cal66-bands.txt"), "Cal66BandsAdvisoryTest", st, txt);
        Files.writeString(OUT.resolve("cal66-bands.json"), json.toString(), StandardCharsets.UTF_8);
    }
}

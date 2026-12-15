package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.DumpStamp;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.injuries.MatchInjuries;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSelector;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;

/**
 * CAL-INSTANT-ARG (FUT-07 card 29, D85): the instant result ({@link InstantMatchEngine}, Classic) on Argentina's
 * leagues with the packs' real and generated squads, against the Argentine band (2.0-2.6 goals a game; real 1965
 * Primera 2.28, H/D/A 38.0/33.4/28.5). Three rows: the 1965 Primera's real pairings (reference data in test code only,
 * D17) on the 1965 pack, the 1967 Primera (the Metropolitano's clubs, a double round robin) on the 1967 pack, each with
 * the committee's best sheet and with AI clubs' sheets ({@code AiTactics.choose}); and, for the record, the
 * TAC66-31 smoke path ({@link Cal66BandsAdvisoryTest}: synthetic clubs with no country and no competition, which read
 * only the general post-war row of {@code era/scoring.json}, not Argentina's). Prints goals a game, H/D/A with standard
 * errors and writes {@code target/instant-argentina.txt}. Advisory: fails on a crash, never on a number.
 * Properties: {@code instarg.repeats} (4).
 */
@Tag("long")
class InstantArgentinaProbeTest extends BaseTest {

    private static final long SEED = 1965L;
    private static final int REPEATS = Integer.getInteger("instarg.repeats", 4);
    private static final String NL = System.lineSeparator();
    private static final String PRIMERA = "argentine-primera-division";

    record Pair(LocalDate date, String home, String away) {
    }

    @AfterAll
    static void restore() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void instantResultOnArgentina() throws Exception {
        StringBuilder out = new StringBuilder();
        out.append("CAL-INSTANT-ARG probe: instant result, Argentina; band 2.00-2.60 goals (real 1965 2.28, H/D/A ")
                .append("38.0/33.4/28.5); seed ").append(SEED).append(", repeats ").append(REPEATS).append(NL);
        out.append(String.format(Locale.ROOT, "%-30s %6s %13s %12s %12s %12s%n", "row", "games", "g/game (se)",
                "home% (se)", "draw% (se)", "away% (se)"));

        List<Pair> real = new ArrayList<>();
        for (Cal65AdvisoryTest.Pairing p : Cal65AdvisoryTest.read("results_1965_argentina.csv", PRIMERA)) {
            real.add(new Pair(p.date(), p.home(), p.away()));
        }
        run(out, "1965", "Argentina 1965 Primera", real);

        run(out, "1967", "Argentina 1967 Metropolitano", roundRobin1967());

        // the TAC66-31 smoke path: equal synthetic squads, no country, no competition
        List<int[]> smoke = new ArrayList<>();
        for (int i = 0; i < 400; i++) {
            float level = 11 + i % 5;
            Club c1 = MatchEngineContractTests.club(1, 100, level);
            Club c2 = MatchEngineContractTests.club(2, 200, level);
            String key = "instarg-smoke-" + i;
            MatchFixture f = new MatchFixture(key, c1, c2, java.time.LocalDateTime.of(1965, 8, 21, 15, 0),
                    MatchWeather.DRY, false, MatchEngineContractTests.sheet(c1), MatchEngineContractTests.sheet(c2),
                    List.of(), List.of(), InjuryRules.current());
            MatchOutcome o = new InstantMatchEngine().play(f, RandomSource.seeded(SEED + i).fork("match:" + key));
            smoke.add(new int[] { o.homeGoals(), o.awayGoals() });
        }
        row(out, "TAC66-31 smoke (no country)", smoke);

        System.out.println(out);
        Path target = Path.of("target");
        Files.createDirectories(target);
        Map<String, Object> st = new java.util.TreeMap<>(DumpStamp.systemSettings());
        st.put("seed", SEED);
        st.put("repeats", REPEATS);
        DumpStamp.write(target.resolve("instant-argentina.txt"), "InstantArgentinaProbeTest", st, out);
    }

    /** The 1967 Primera edition's clubs (the Metropolitano), every pair home and away, spread from 5 March. */
    private static List<Pair> roundRobin1967() throws Exception {
        JsonValue season;
        try (InputStream in = InstantArgentinaProbeTest.class.getClassLoader()
                .getResourceAsStream("gamedata/season-1967/seasons/1967/season.json")) {
            season = new JsonReader().parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        List<String> clubs = new ArrayList<>();
        for (JsonValue e = season.get("editions").child; e != null; e = e.next) {
            if (PRIMERA.equals(e.getString("competition", "")) && e.getString("id", "").endsWith("-1967")) {
                for (JsonValue c = e.get("participants").child; c != null; c = c.next) {
                    clubs.add(c.asString());
                }
            }
        }
        assertFalse(clubs.isEmpty(), "no 1967 Primera participants");
        List<Pair> out = new ArrayList<>();
        int n = clubs.size() * (clubs.size() - 1);
        for (String h : clubs) {
            for (String a : clubs) {
                if (!h.equals(a)) {
                    out.add(new Pair(LocalDate.of(1967, 3, 5).plusDays(out.size() * 150L / n), h, a));
                }
            }
        }
        return out;
    }

    private static void run(StringBuilder out, String startSeason, String label, List<Pair> pairs) throws Exception {
        DatabaseLoader.resetDatabaseLoaderInstance();
        DatabaseLoader.chooseStartSeason(startSeason);
        DatabaseLoader.load(GameData.loadDefault(), RandomSource.seeded(SEED));
        RandomSource root = RandomSource.seeded(SEED);
        PlayerAttributeGenerator attributes = new PlayerAttributeGenerator();
        Map<String, Club> clubs = new LinkedHashMap<>();
        Map<String, TeamSheet> sheets = new LinkedHashMap<>();
        for (Pair p : pairs) {
            for (String id : new String[] { p.home(), p.away() }) {
                if (clubs.containsKey(id)) {
                    continue;
                }
                Club c = DatabaseLoader.getInstance().getClubByDataId(id);
                if (c == null) {
                    throw new IllegalStateException("no club " + id + " in the " + startSeason + " pack");
                }
                for (Player player : c.getPlayers()) {
                    if (player != null && player.getPerson() != null && player.getAcceleration() == null) {
                        attributes.generatePlayerAttributes(player, player.getPerson(), p.date().atStartOfDay(),
                                root.fork("attributes:" + player.getPerson().getId()));
                    }
                }
                clubs.put(id, c);
                sheets.put(id, TeamSelector.bestSheet(c.getId(), TeamSheets.available(c), null));
                com.rndmodgames.futtoboru.engine.team.AiTactics.ensure(c, p.date().atStartOfDay(),
                        com.rndmodgames.futtoboru.engine.tactics.ClubIdentities.loadDefault());
            }
        }
        String country = com.rndmodgames.futtoboru.engine.country.CountryContext.of(clubs.values().iterator().next());
        out.append(String.format(Locale.ROOT, "  (%s: %d clubs, home country %s, scoring row %s)%n", label,
                clubs.size(), country, EraScoring.table().at(pairs.get(0).date(), country, PRIMERA)));
        for (boolean ai : new boolean[] { false, true }) {
            List<int[]> scores = new ArrayList<>();
            for (int rep = 0; rep < REPEATS; rep++) {
                for (int i = 0; i < pairs.size(); i++) {
                    Pair p = pairs.get(i);
                    Club home = clubs.get(p.home());
                    Club away = clubs.get(p.away());
                    String key = "instarg:" + rep + ":" + i + ":" + p.home() + "-" + p.away();
                    TeamSheet hs = ai ? Cal65AdvisoryTest.aiSheet(home, away, p.date().atTime(15, 0),
                            root.fork("ai:home:" + key)) : sheets.get(p.home());
                    TeamSheet as = ai ? Cal65AdvisoryTest.aiSheet(away, home, p.date().atTime(15, 0),
                            root.fork("ai:away:" + key)) : sheets.get(p.away());
                    InjuryRules rules = InjuryRules.current();
                    RandomSource hurt = root.fork("injuries:" + key);
                    MatchFixture f = new MatchFixture(key, home, away, p.date().atTime(15, 0),
                            MatchWeather.of(root, p.date(), MatchWeather.groundOf(home)), false, hs, as,
                            MatchInjuries.roll(InstantMatchEngine.onField(hs, home), rules, hurt.fork("home")),
                            MatchInjuries.roll(InstantMatchEngine.onField(as, away), rules, hurt.fork("away")), rules,
                            null, PRIMERA);
                    MatchOutcome o = new InstantMatchEngine().play(f, root.fork("match:" + key));
                    scores.add(new int[] { o.homeGoals(), o.awayGoals() });
                }
            }
            row(out, label + (ai ? " AI" : " best"), scores);
        }
    }

    private static void row(StringBuilder out, String label, List<int[]> scores) {
        double n = scores.size();
        double sum = 0;
        double sq = 0;
        double h = 0;
        double d = 0;
        for (int[] x : scores) {
            int g = x[0] + x[1];
            sum += g;
            sq += g * g;
            h += x[0] > x[1] ? 1 : 0;
            d += x[0] == x[1] ? 1 : 0;
        }
        double mean = sum / n;
        double se = Math.sqrt(Math.max(0, sq / n - mean * mean) / n);
        double a = n - h - d;
        out.append(String.format(Locale.ROOT, "%-30s %6d %6.2f (%.2f) %5.1f (%4.1f) %5.1f (%4.1f) %5.1f (%4.1f)%n",
                label, scores.size(), mean, se, 100 * h / n, pse(h / n, n), 100 * d / n, pse(d / n, n), 100 * a / n,
                pse(a / n, n)));
    }

    private static double pse(double p, double n) {
        return 100 * Math.sqrt(p * (1 - p) / n);
    }
}

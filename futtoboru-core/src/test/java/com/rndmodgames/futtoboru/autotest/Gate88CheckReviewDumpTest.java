package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.DumpStamp;
import com.rndmodgames.futtoboru.ReviewDump;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.finances.ClubEconomies;
import com.rndmodgames.futtoboru.engine.finances.ExhibitionGate;
import com.rndmodgames.futtoboru.engine.finances.GateBook;
import com.rndmodgames.futtoboru.engine.finances.GatePrice;
import com.rndmodgames.futtoboru.engine.finances.LeagueGate;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * GATE88-CHECK (FUT-07 card 25): for each of the twelve 1888-89 League clubs, the crowd the game's gate model expects at
 * its home League matches (the way Gate65AdvisoryTest does for 1965: the full selling days, the day's sale drawn evenly
 * between its minimum and maximum, never above the ground; mean over the club's 11 home fixtures) against its sourced
 * gates ({@code docs/data/results_1888-89.csv}, the 11 home gates per club; test code only, D17). Writes
 * target/gate88check.txt for reading. Verdict band (placeholder, D30): +-25%. CAL-GATE88 (D31): asserts that at least
 * {@link #MIN_CLOSE} of the twelve clubs are within the band and that the model follows club size (the correlation of
 * model with sourced means across the clubs at least {@link #MIN_CORR}).
 */
@ReviewDump(minutes = 10)
class Gate88CheckReviewDumpTest extends BaseTest {

    static final Path REAL = Path.of("..", "docs", "data", "results_1888-89.csv");
    static final double BAND = 0.25;
    static final int MIN_CLOSE = 10;
    static final double MIN_CORR = 0.8;

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    /** home club data id to its sourced home gates */
    static Map<String, List<Integer>> realGates() throws IOException {
        Map<String, List<Integer>> real = new TreeMap<>();
        List<String> rows = Files.readAllLines(REAL, StandardCharsets.UTF_8);
        for (int i = 1; i < rows.size(); i++) {
            String[] f = rows.get(i).split(",", 7);
            if (f.length >= 6 && !f[5].isBlank()) {
                real.computeIfAbsent(f[1].trim(), k -> new ArrayList<>()).add(Integer.parseInt(f[5].trim()));
            }
        }
        return real;
    }

    static int expected(SaveGame game, Club c, Match home) {
        LocalDate day = home.getMatchDateTime().toLocalDate();
        int cap = c.getStadium().getCapacity();
        ClubEconomy eco = ClubEconomies.of(game, c, day);
        double share = GatePrice.crowd(game, c, home, eco) * ExhibitionGate.crowdFactorOf(game, home, false)
                * LeagueGate.crowdFactor(game, home);
        int max = Math.max(1, Math.min((int) ((cap / 7) * share), cap));
        int min = Math.min(Math.max((int) (20 * share), 1), max);
        return (int) Math.min(cap, GateBook.SELLING_DAYS * (min + max) / 2.0);
    }

    private static boolean fixturesFor(SaveGame game, java.util.Set<String> ids) {
        for (String id : ids) {
            boolean has = game.getAllClubs().stream().anyMatch(c -> id.equals(c.getDataId()) && c.getScheduledMatches() != null
                    && c.getScheduledMatches().stream().anyMatch(m -> m.getMatchType() != null
                            && m.getMatchType() == Match.LEAGUE_MATCH && c.getId().equals(m.getHomeClubId())));
            if (!has) {
                return false;
            }
        }
        return true;
    }

    @Test
    void modelGatesAgainstSourcedGates() throws IOException {
        Map<String, List<Integer>> real = realGates();
        PlayerBot bot = PlayerBot.newGame(1888L, new PlayerBot.Strategy());
        SaveGame game = bot.game();
        // the 1888 league script runs some days in: step (never past the first match) until every club has fixtures
        int guard = 0;
        while (!fixturesFor(game, real.keySet()) && guard++ < 60) {
            for (var m : game.getAllMessages()) {
                if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                    m.setIsRead(true);
                    m.setIsMandatory(false);
                }
            }
            if (bot.engine().getNextGameAction() == com.rndmodgames.futtoboru.engine.FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                bot.engine().playMatchAndContinue();
            } else {
                bot.engine().continueGame();
            }
        }
        List<String> lines = new ArrayList<>();
        lines.add(String.format(Locale.ROOT, "%-26s %5s %9s %9s %9s %6s  %s", "club", "n", "modelMean", "realMean",
                "realMax", "ratio", "verdict"));
        int seen = 0;
        int close = 0;
        List<double[]> pairs = new ArrayList<>();
        for (String id : real.keySet()) {
            Club c = game.getAllClubs().stream().filter(x -> id.equals(x.getDataId())).findFirst().orElse(null);
            assertTrue(c != null && c.getStadium() != null && c.getStadium().getCapacity() != null, id + " has a ground");
            List<Integer> model = new ArrayList<>();
            for (Match m : c.getScheduledMatches()) {
                if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH && c.getId().equals(m.getHomeClubId())
                        && m.getMatchDateTime() != null) {
                    model.add(expected(game, c, m));
                }
            }
            assertTrue(!model.isEmpty(), id + " has a modelled home League gate");
            List<Integer> gates = real.get(id);
            double mm = model.stream().mapToInt(Integer::intValue).average().orElse(0);
            double rm = gates.stream().mapToInt(Integer::intValue).average().orElse(0);
            int rx = gates.stream().mapToInt(Integer::intValue).max().orElse(0);
            double ratio = mm / rm;
            String verdict = ratio > 1 + BAND ? "high" : ratio < 1 - BAND ? "low" : "close";
            if ("close".equals(verdict)) {
                close++;
            }
            pairs.add(new double[] { mm, rm });
            lines.add(String.format(Locale.ROOT, "%-26s %2d/%2d %9.0f %9.0f %9d %6.2f  %s", id, model.size(), gates.size(),
                    mm, rm, rx, ratio, verdict));
            seen++;
        }
        assertEquals(12, seen);
        double corr = correlation(pairs);
        lines.add(String.format(Locale.ROOT, "close (+-%.0f%%): %d of %d; r(model, real) %.2f", BAND * 100, close, seen, corr));
        String text = String.join("\n", lines) + "\n";
        System.out.println(text);
        DumpStamp.write(Path.of("target", "gate88check.txt"), text);
        com.rndmodgames.futtoboru.tables.inbox.ReviewLetters.write(game, "Gate88Check", Path.of("target", "review-letters"));
        assertTrue(close >= MIN_CLOSE, close + " of " + seen + " clubs within +-25% of their sourced mean gate");
        assertTrue(corr >= MIN_CORR, "the model follows club size: r " + corr);
    }

    static double correlation(List<double[]> xy) {
        double mx = xy.stream().mapToDouble(p -> p[0]).average().orElse(0);
        double my = xy.stream().mapToDouble(p -> p[1]).average().orElse(0);
        double sxy = 0;
        double sxx = 0;
        double syy = 0;
        for (double[] p : xy) {
            sxy += (p[0] - mx) * (p[1] - my);
            sxx += (p[0] - mx) * (p[0] - mx);
            syy += (p[1] - my) * (p[1] - my);
        }
        return sxx == 0 || syy == 0 ? 0 : sxy / Math.sqrt(sxx * syy);
    }
}

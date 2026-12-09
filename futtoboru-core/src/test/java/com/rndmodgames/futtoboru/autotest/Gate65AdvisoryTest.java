package com.rndmodgames.futtoboru.autotest;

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
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.finances.ClubEconomies;
import com.rndmodgames.futtoboru.engine.finances.ExhibitionGate;
import com.rndmodgames.futtoboru.engine.finances.GateBook;
import com.rndmodgames.futtoboru.engine.finances.LeagueGate;
import com.rndmodgames.futtoboru.engine.finances.GatePrice;
import com.rndmodgames.futtoboru.engine.season.Leagues;

/**
 * CAL-GATE65 / CAL-GATE65b (FUT-05 H-17, D78): advisory, no assertions. For every club of a 1965-66 career (England +
 * Scotland) the crowd the game's own gate model EXPECTS at a typical home League match (the full 8 selling days, the
 * day's sale drawn evenly between its minimum and its maximum, never above the ground; not
 * {@link GateBook#forecast}'s upper bound, which CAL-GATE65 measured) against the club's real 1965-66 League home average
 * ({@code docs/data/attendance_1965-66.csv}, ATT65-REF; test code only, D17). Per division: the mean model/real ratio,
 * the correlation of model with real across its clubs (club pull: big clubs higher than small) and the worst clubs.
 * Writes target/gate65.txt.
 */
@Tag("slow")
class Gate65AdvisoryTest extends BaseTest {

    static final Path REAL = Path.of("..", "docs", "data", "attendance_1965-66.csv");

    static Career1965 run;

    @BeforeAll
    static void start() {
        run = Career1965.start();
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    /** club data id to its real League home average (blank averages skipped) */
    static Map<String, Integer> realAverages() throws IOException {
        Map<String, Integer> real = new TreeMap<>();
        if (!Files.exists(REAL)) {
            return real;
        }
        List<String> rows = Files.readAllLines(REAL, StandardCharsets.UTF_8);
        for (int i = 1; i < rows.size(); i++) {
            String[] f = rows.get(i).split(",", 4);
            if (f.length >= 3 && !f[2].isBlank()) {
                real.put(f[0].trim(), Integer.parseInt(f[2].trim()));
            }
        }
        return real;
    }

    /**
     * The crowd the model expects at {@code home}: the sale ({@code MatchScheduler}) draws each of the
     * {@link GateBook#SELLING_DAYS} days evenly between the day's minimum and maximum, at the share
     * {@link GateBook#forecast} reads (price answer, stature, league or members' pull, mood); season-ticket holders are
     * part of that demand (they take the place of buyers). Never above the ground.
     */
    static int expected(Club c, Match home) {
        LocalDate day = home.getMatchDateTime().toLocalDate();
        int cap = c.getStadium().getCapacity();
        ClubEconomy eco = ClubEconomies.of(run.game, c, day);
        double share = GatePrice.crowd(run.game, c, home, eco) * ExhibitionGate.crowdFactorOf(run.game, home, false)
                * LeagueGate.crowdFactor(run.game, home);
        int max = Math.max(1, Math.min((int) ((cap / 7) * share), cap));
        int min = Math.min(Math.max((int) (20 * share), 1), max);
        return (int) Math.min(cap, GateBook.SELLING_DAYS * (min + max) / 2.0);
    }

    @Test
    void modelGatesAgainstReal() throws IOException {
        Map<String, Integer> real = realAverages();
        List<String> lines = new ArrayList<>();
        Map<String, List<double[]>> byDivision = new TreeMap<>();
        List<String> names = new ArrayList<>();
        List<double[]> rows = new ArrayList<>();
        lines.add(String.format(Locale.ROOT, "%-28s %-34s %8s %8s %8s %6s %6s %5s", "club", "division", "capacity",
                "model", "real", "m/real", "m/cap", "stat"));
        int noMatch = 0;
        for (Club c : run.game.getAllClubs()) {
            if (c.getStadium() == null || c.getStadium().getCapacity() == null) {
                continue;
            }
            Match home = null;
            for (Match m : c.getScheduledMatches()) {
                if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                        && c.getId().equals(m.getHomeClubId()) && m.getMatchDateTime() != null
                        && (home == null || m.getMatchDateTime().isBefore(home.getMatchDateTime()))) {
                    home = m;
                }
            }
            if (home == null) {
                noMatch++;
                continue;
            }
            int model = expected(c, home);
            if (model < 0) {
                continue;
            }
            int cap = c.getStadium().getCapacity();
            String division = "?";
            for (League l : Leagues.all(run.game)) {
                if (l.getLeagueClubs() != null && l.getLeagueClubs().contains(c)) {
                    division = l.getName();
                }
            }
            Integer r = c.getDataId() != null ? real.get(c.getDataId()) : null;
            double ratio = r == null || r == 0 ? Double.NaN : model / (double) r;
            double stature = c.getStature() != null ? c.getStature() : -1;
            if (r != null) {
                byDivision.computeIfAbsent(division, k -> new ArrayList<>()).add(new double[] { model, r });
                names.add(c.getName() + " (" + division + ")");
                rows.add(new double[] { ratio, model, r });
            }
            lines.add(String.format(Locale.ROOT, "%-28s %-34s %8d %8d %8s %6s %6.2f %5.0f", c.getName(), division, cap,
                    model, r == null ? "-" : r.toString(), r == null ? "-" : String.format(Locale.ROOT, "%.2f", ratio),
                    cap == 0 ? 0 : model / (double) cap, stature));
        }
        lines.add("");
        lines.add("By division (clubs with a real average): mean model/real, model and real means, r(model, real):");
        byDivision.forEach((d, l) -> {
            double meanRatio = l.stream().mapToDouble(x -> x[0] / x[1]).average().orElse(0);
            double mm = l.stream().mapToDouble(x -> x[0]).average().orElse(0);
            double mr = l.stream().mapToDouble(x -> x[1]).average().orElse(0);
            double sxy = 0;
            double sxx = 0;
            double syy = 0;
            for (double[] x : l) {
                sxy += (x[0] - mm) * (x[1] - mr);
                sxx += (x[0] - mm) * (x[0] - mm);
                syy += (x[1] - mr) * (x[1] - mr);
            }
            double corr = sxx == 0 || syy == 0 ? 0 : sxy / Math.sqrt(sxx * syy);
            lines.add(String.format(Locale.ROOT, "  %-34s ratio %.2f  model %6.0f  real %6.0f  r %.2f (%d clubs)", d,
                    meanRatio, mm, mr, corr, l.size()));
        });
        lines.add("Clubs with no home League fixture on the books: " + noMatch);
        Integer[] idx = new Integer[rows.size()];
        for (int i = 0; i < idx.length; i++) {
            idx[i] = i;
        }
        java.util.Arrays.sort(idx, (a, b) -> Double.compare(rows.get(a)[0], rows.get(b)[0]));
        lines.add("Lowest 10 by model/real:");
        for (int i = 0; i < Math.min(10, idx.length); i++) {
            lines.add(String.format(Locale.ROOT, "  %s %d/%d = %.2f", names.get(idx[i]), (int) rows.get(idx[i])[1],
                    (int) rows.get(idx[i])[2], rows.get(idx[i])[0]));
        }
        lines.add("Highest 10 by model/real:");
        for (int i = idx.length - 1; i >= Math.max(0, idx.length - 10); i--) {
            lines.add(String.format(Locale.ROOT, "  %s %d/%d = %.2f", names.get(idx[i]), (int) rows.get(idx[i])[1],
                    (int) rows.get(idx[i])[2], rows.get(idx[i])[0]));
        }
        Path out = Path.of("target", "gate65.txt");
        Files.createDirectories(out.getParent());
        Files.write(out, lines, StandardCharsets.UTF_8);
        System.out.println(String.join("\n", lines));
    }
}

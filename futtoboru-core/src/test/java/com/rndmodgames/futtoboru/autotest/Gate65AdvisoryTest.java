package com.rndmodgames.futtoboru.autotest;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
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
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.engine.finances.ClubEconomies;
import com.rndmodgames.futtoboru.engine.finances.GateBook;
import com.rndmodgames.futtoboru.engine.finances.GatePrice;
import com.rndmodgames.futtoboru.engine.finances.SeasonTickets;
import com.rndmodgames.futtoboru.engine.season.Leagues;

/**
 * CAL-GATE65 (FUT-05 H-17, WS half): advisory, no assertions. For every club of a 1965-66 career (England + Scotland)
 * the crowd the game's own gate model expects at a typical home League match (the sale of the full 8 selling days,
 * {@link GateBook#forecast}'s ceiling, season-ticket holders included) against the ground's capacity. No real 1965-66
 * average-attendance reference exists in docs/data yet (D17: it would be test-side only), so the real column is empty
 * until research adds rows. Writes target/gate65.txt.
 */
@Tag("slow")
class Gate65AdvisoryTest extends BaseTest {

    static Career1965 run;

    @BeforeAll
    static void start() {
        run = Career1965.start();
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    @Test
    void modelGatesAgainstCapacity() throws IOException {
        List<String> lines = new ArrayList<>();
        Map<String, List<Double>> byDivision = new TreeMap<>();
        List<String> worst = new ArrayList<>();
        List<double[]> ratios = new ArrayList<>();
        List<String> names = new ArrayList<>();
        lines.add(String.format(Locale.ROOT, "%-28s %-24s %8s %8s %8s %6s", "club", "division", "capacity", "model",
                "real", "ratio"));
        List<String> flags = new ArrayList<>();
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
            LocalDate day = home.getMatchDateTime().toLocalDate();
            int cap = c.getStadium().getCapacity();
            ClubEconomy eco = ClubEconomies.of(run.game, c, day);
            BigDecimal price = GatePrice.salePounds(c, eco, home, day);
            com.rndmodgames.futtoboru.data.ExpectedGate g = GateBook.forecast(run.game, home, day.minusDays(7));
            if (g == null || price == null || price.signum() <= 0) {
                continue;
            }
            int paid = g.getHigh().divide(price, 0, RoundingMode.HALF_UP).intValue();
            int model = Math.min(cap, paid + Math.max(0, SeasonTickets.holdersAt(c, home)));
            String division = "?";
            for (League l : Leagues.all(run.game)) {
                if (l.getLeagueClubs() != null && l.getLeagueClubs().contains(c)) {
                    division = l.getName();
                }
            }
            double ratio = cap == 0 ? 0 : model / (double) cap;
            byDivision.computeIfAbsent(division, k -> new ArrayList<>()).add(ratio);
            lines.add(String.format(Locale.ROOT, "%-28s %-24s %8d %8d %8s %6.2f", c.getName(), division, cap, model,
                    "-", ratio));
            names.add(c.getName() + " (" + division + ")");
            ratios.add(new double[] { ratio, model, cap });
            if (ratio > 1.0 || ratio < 0.10) {
                flags.add(c.getName() + " " + model + "/" + cap + " = " + String.format(Locale.ROOT, "%.2f", ratio));
            }
        }
        lines.add("");
        lines.add("Mean model/capacity by division:");
        byDivision.forEach((d, l) -> lines.add(String.format(Locale.ROOT, "  %-26s %.2f (%d clubs)", d,
                l.stream().mapToDouble(x -> x).average().orElse(0), l.size())));
        lines.add("Flags (model above capacity or under 10%): " + (flags.isEmpty() ? "none" : flags));
        lines.add("Clubs with no home League fixture on the books: " + noMatch);
        lines.add("Gap: no real 1965-66 average-attendance rows in docs/data (research to add); real column empty.");
        Integer[] idx = new Integer[ratios.size()];
        for (int i = 0; i < idx.length; i++) {
            idx[i] = i;
        }
        java.util.Arrays.sort(idx, (a, b) -> Double.compare(ratios.get(a)[0], ratios.get(b)[0]));
        lines.add("Lowest 10 by model/capacity:");
        for (int i = 0; i < Math.min(10, idx.length); i++) {
            lines.add("  " + names.get(idx[i]) + " " + (int) ratios.get(idx[i])[1] + "/" + (int) ratios.get(idx[i])[2]);
        }
        lines.add("Highest 10 by model/capacity:");
        for (int i = idx.length - 1; i >= Math.max(0, idx.length - 10); i--) {
            lines.add("  " + names.get(idx[i]) + " " + (int) ratios.get(idx[i])[1] + "/" + (int) ratios.get(idx[i])[2]);
        }
        worst.addAll(lines);
        Path out = Path.of("target", "gate65.txt");
        Files.createDirectories(out.getParent());
        Files.write(out, worst, StandardCharsets.UTF_8);
        System.out.println(String.join("\n", worst));
    }
}

package com.rndmodgames.futtoboru.autotest;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * CAL-PROBE: the real per-season, per-division bands of D55 (Q-9 A) from the reference results CSVs (test code only,
 * D17): goals per game within +/-{@link #GOALS_TOLERANCE}, each of home / draw / away share within +/-{@link
 * #SHARE_TOLERANCE} percentage points.
 */
public final class CalibrationBands {

    public static final double GOALS_TOLERANCE = 0.4;
    public static final double SHARE_TOLERANCE = 5.0;

    /** The real season of a division: matches, goals a game and home / draw / away in percent. */
    public record Real(int matches, double goalsPerGame, double homePct, double drawPct, double awayPct) {
    }

    private CalibrationBands() {
    }

    /** The CSV of a season: {@code results_1892-93_first.csv} in 1892-93, {@code results_1888-89.csv} before. */
    public static String fileName(int startYear, boolean second) {
        String season = startYear + "-" + String.format("%02d", (startYear + 1) % 100);
        if (startYear >= 1892) {
            return "results_" + season + (second ? "_second" : "_first") + ".csv";
        }
        return second ? null : "results_" + season + ".csv";
    }

    /** @return the real band of a season's division, null when there is no file for it */
    public static Real read(Path docsData, int startYear, boolean second) throws IOException {
        String name = fileName(startYear, second);
        if (docsData == null || name == null || !Files.isRegularFile(docsData.resolve(name))) {
            return null;
        }
        return of(Files.readAllLines(docsData.resolve(name), StandardCharsets.UTF_8));
    }

    /** @return the band of CSV lines (header first: {@code date,home_id,away_id,home_goals,away_goals,...}), null when empty */
    public static Real of(List<String> lines) {
        if (lines == null || lines.isEmpty()) {
            return null;
        }
        List<String> head = List.of(lines.get(0).split(","));
        int hg = head.indexOf("home_goals");
        int ag = head.indexOf("away_goals");
        if (hg < 0 || ag < 0) {
            return null;
        }
        int n = 0;
        int goals = 0;
        int h = 0;
        int d = 0;
        int a = 0;
        for (int i = 1; i < lines.size(); i++) {
            String[] c = lines.get(i).split(",");
            if (lines.get(i).isBlank() || c.length <= Math.max(hg, ag)) {
                continue;
            }
            int x = Integer.parseInt(c[hg].trim());
            int y = Integer.parseInt(c[ag].trim());
            n++;
            goals += x + y;
            if (x > y) {
                h++;
            } else if (x == y) {
                d++;
            } else {
                a++;
            }
        }
        if (n == 0) {
            return null;
        }
        return new Real(n, (double) goals / n, 100.0 * h / n, 100.0 * d / n, 100.0 * a / n);
    }

    public static boolean goalsIn(double simulated, Real real) {
        return Math.abs(simulated - real.goalsPerGame()) <= GOALS_TOLERANCE + 1e-9;
    }

    public static boolean shareIn(double simulatedPct, double realPct) {
        return Math.abs(simulatedPct - realPct) <= SHARE_TOLERANCE + 1e-9;
    }

    /** "in" or "OUT". */
    public static String mark(boolean in) {
        return in ? "in" : "OUT";
    }
}

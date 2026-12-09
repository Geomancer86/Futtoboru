package com.rndmodgames.futtoboru.autotest;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * CAL-R1 (D61 F8, advisory): realism checks beyond goals and H/D/A, as pure functions over result lists (test code
 * only, D17): table spread (champion and bottom points within +/-{@link #TABLE_TOLERANCE}), scoreline distribution
 * (total variation distance within {@link #SCORELINE_TV_BAND}) and attendance median (+/-{@link
 * #ATTENDANCE_TOLERANCE}). Readings are printed by the probe; nothing here ever fails a build.
 */
public final class CalibrationRealism {

    public static final double TABLE_TOLERANCE = 0.15;
    public static final double SCORELINE_TV_BAND = 0.10;
    public static final double ATTENDANCE_TOLERANCE = 0.20;

    /** One played match; attendance 0 or less means unrecorded. */
    public record Game(String home, String away, int homeGoals, int awayGoals, int attendance) {
    }

    /** Champion and bottom-club points of a table. */
    public record Spread(int champion, int bottom) {
    }

    /** Shares of 0-0, 1-0, 2-1 (either side), other margins under 3, and margins of 3 or more. */
    public record Scorelines(double nilNil, double oneNil, double twoOne, double other, double bigMargin) {
        double[] asArray() {
            return new double[] { nilNil, oneNil, twoOne, other, bigMargin };
        }
    }

    private CalibrationRealism() {
    }

    // ---------- (1) table spread ----------

    /** Points of every club (2 for a win, 1 for a draw, the rule of the era) from the games, as champion / bottom. */
    public static Spread spread(List<Game> games) {
        Map<String, Integer> pts = new HashMap<>();
        for (Game g : games) {
            pts.merge(g.home(), g.homeGoals() > g.awayGoals() ? 2 : g.homeGoals() == g.awayGoals() ? 1 : 0, Integer::sum);
            pts.merge(g.away(), g.awayGoals() > g.homeGoals() ? 2 : g.homeGoals() == g.awayGoals() ? 1 : 0, Integer::sum);
        }
        if (pts.isEmpty()) {
            return null;
        }
        return new Spread(pts.values().stream().mapToInt(Integer::intValue).max().getAsInt(),
                pts.values().stream().mapToInt(Integer::intValue).min().getAsInt());
    }

    /** The real table CSV lines for a season ({@code season,pos,club_id,played,...,points,...}); null when none. */
    public static Spread realSpread(List<String> lines, String season) {
        if (lines == null || lines.isEmpty()) {
            return null;
        }
        List<String> head = List.of(lines.get(0).split(","));
        int s = head.indexOf("season");
        int p = head.indexOf("points");
        if (s < 0 || p < 0) {
            return null;
        }
        int max = Integer.MIN_VALUE;
        int min = Integer.MAX_VALUE;
        for (int i = 1; i < lines.size(); i++) {
            String[] c = lines.get(i).split(",");
            if (c.length <= Math.max(s, p) || !c[s].trim().equals(season)) {
                continue;
            }
            int v = Integer.parseInt(c[p].trim());
            max = Math.max(max, v);
            min = Math.min(min, v);
        }
        return max == Integer.MIN_VALUE ? null : new Spread(max, min);
    }

    /** Both champion and bottom points within +/-15 percent of the real ones. */
    public static boolean spreadIn(Spread sim, Spread real) {
        return within(sim.champion(), real.champion(), TABLE_TOLERANCE)
                && within(sim.bottom(), real.bottom(), TABLE_TOLERANCE);
    }

    // ---------- (2) scoreline distribution ----------

    public static Scorelines scorelines(List<Game> games) {
        if (games == null || games.isEmpty()) {
            return null;
        }
        int nn = 0;
        int on = 0;
        int to = 0;
        int ot = 0;
        int big = 0;
        for (Game g : games) {
            int hi = Math.max(g.homeGoals(), g.awayGoals());
            int lo = Math.min(g.homeGoals(), g.awayGoals());
            if (hi == 0) {
                nn++;
            } else if (hi == 1 && lo == 0) {
                on++;
            } else if (hi == 2 && lo == 1) {
                to++;
            } else if (hi - lo >= 3) {
                big++;
            } else {
                ot++;
            }
        }
        double n = games.size();
        return new Scorelines(nn / n, on / n, to / n, ot / n, big / n);
    }

    /** Total variation distance between two scoreline distributions, 0 (same) to 1. */
    public static double totalVariation(Scorelines a, Scorelines b) {
        double[] x = a.asArray();
        double[] y = b.asArray();
        double s = 0;
        for (int i = 0; i < x.length; i++) {
            s += Math.abs(x[i] - y[i]);
        }
        return s / 2;
    }

    public static boolean scorelinesIn(double tv) {
        return tv <= SCORELINE_TV_BAND + 1e-9;
    }

    // ---------- (3) attendance ----------

    /** Median of the recorded (above 0) attendances, -1 when none. */
    public static double attendanceMedian(List<Game> games) {
        if (games == null) {
            return -1;
        }
        int[] a = games.stream().mapToInt(Game::attendance).filter(v -> v > 0).sorted().toArray();
        if (a.length == 0) {
            return -1;
        }
        return a.length % 2 == 1 ? a[a.length / 2] : (a[a.length / 2 - 1] + a[a.length / 2]) / 2.0;
    }

    public static boolean attendanceIn(double sim, double real) {
        return within(sim, real, ATTENDANCE_TOLERANCE);
    }

    private static boolean within(double v, double ref, double tol) {
        return Math.abs(v - ref) <= tol * Math.abs(ref) + 1e-9;
    }

    // ---------- CSV reading ----------

    /** Games of a results CSV ({@code home_id,away_id,home_goals,away_goals,attendance} columns). */
    public static List<Game> parseGames(List<String> lines) {
        List<Game> out = new ArrayList<>();
        if (lines == null || lines.isEmpty()) {
            return out;
        }
        List<String> head = Arrays.asList(lines.get(0).split(","));
        int h = head.indexOf("home_id");
        int a = head.indexOf("away_id");
        int hg = head.indexOf("home_goals");
        int ag = head.indexOf("away_goals");
        int at = head.indexOf("attendance");
        if (h < 0 || a < 0 || hg < 0 || ag < 0) {
            return out;
        }
        for (int i = 1; i < lines.size(); i++) {
            String[] c = lines.get(i).split(",", -1);
            if (lines.get(i).isBlank() || c.length <= Math.max(Math.max(h, a), Math.max(hg, ag))) {
                continue;
            }
            int att = 0;
            if (at >= 0 && c.length > at && !c[at].isBlank()) {
                try {
                    att = Integer.parseInt(c[at].trim());
                } catch (NumberFormatException e) {
                    att = 0;
                }
            }
            out.add(new Game(c[h].trim(), c[a].trim(), Integer.parseInt(c[hg].trim()), Integer.parseInt(c[ag].trim()),
                    att));
        }
        return out;
    }

    /** The real games of a season's division; null when there is no file. */
    public static List<Game> readGames(Path docsData, int startYear, boolean second) throws IOException {
        String name = CalibrationBands.fileName(startYear, second);
        if (docsData == null || name == null || !Files.isRegularFile(docsData.resolve(name))) {
            return null;
        }
        return parseGames(Files.readAllLines(docsData.resolve(name), StandardCharsets.UTF_8));
    }

    /** The table CSV of a season's division: one file for 1889-91, then 1891-92, then a first / second one a year. */
    public static String tableFileName(int startYear, boolean second) {
        String season = startYear + "-" + String.format("%02d", (startYear + 1) % 100);
        if (startYear >= 1892) {
            return "league_table_" + season + (second ? "_second" : "_first") + ".csv";
        }
        if (second) {
            return null;
        }
        return startYear >= 1891 ? "league_table_1891-92.csv" : startYear >= 1889 ? "league_table_1889-91.csv" : null;
    }

    public static Spread readSpread(Path docsData, int startYear, boolean second) throws IOException {
        String name = tableFileName(startYear, second);
        if (docsData == null || name == null || !Files.isRegularFile(docsData.resolve(name))) {
            return null;
        }
        String season = startYear + "-" + String.format("%02d", (startYear + 1) % 100);
        return realSpread(Files.readAllLines(docsData.resolve(name), StandardCharsets.UTF_8), season);
    }

    // ---------- the probe line ----------

    /** One advisory line for a simulated division against its real season; every missing piece is logged "no data". */
    public static String line(List<Game> sim, List<Game> realGames, Spread realTable) {
        StringBuilder sb = new StringBuilder("  realism (advisory):");
        Spread s = spread(sim);
        if (s == null || realTable == null) {
            sb.append(" table no data;");
        } else {
            sb.append(" table champ ").append(s.champion()).append(" (").append(realTable.champion()).append(") bottom ")
                    .append(s.bottom()).append(" (").append(realTable.bottom()).append(") ")
                    .append(CalibrationBands.mark(spreadIn(s, realTable))).append(';');
        }
        Scorelines a = scorelines(sim);
        Scorelines b = scorelines(realGames);
        if (a == null || b == null) {
            sb.append(" scorelines no data;");
        } else {
            double tv = totalVariation(a, b);
            sb.append(String.format(Locale.ROOT,
                    " scorelines 0-0 %.0f%% (%.0f%%) 1-0 %.0f%% (%.0f%%) 2-1 %.0f%% (%.0f%%) 3+ margin %.0f%% (%.0f%%) TV %.2f %s;",
                    100 * a.nilNil(), 100 * b.nilNil(), 100 * a.oneNil(), 100 * b.oneNil(), 100 * a.twoOne(),
                    100 * b.twoOne(), 100 * a.bigMargin(), 100 * b.bigMargin(), tv,
                    CalibrationBands.mark(scorelinesIn(tv))));
        }
        double sa = attendanceMedian(sim);
        double ra = attendanceMedian(realGames);
        if (sa < 0 || ra < 0) {
            sb.append(" attendance no data");
        } else {
            sb.append(String.format(Locale.ROOT, " attendance median %.0f (%.0f) %s", sa, ra,
                    CalibrationBands.mark(attendanceIn(sa, ra))));
        }
        return sb.toString();
    }
}

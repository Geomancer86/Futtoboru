package com.rndmodgames.futtoboru.autotest.drift;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * DIV-00 (WORLD_DIVERGENCE section 10 P1): the pure drift and plausibility measures of the drift probe, kept apart from
 * the game so a fixture table can test them. Advisory only: a band is GREEN, AMBER or RED, never a failure.
 *
 * Reference data (D17): the real results in {@code docs/data/results_*.csv} and {@code facup_*.csv} are read here, in
 * test code, and nowhere in game code. Every band edge is {@code placeholder} (D30).
 */
public final class DriftMetrics {

    private DriftMetrics() {
    }

    public enum Band {
        GREEN, AMBER, RED, NONE
    }

    /** One row of a league table, keyed by the club's stable data id. */
    public record Row(String clubId, int played, int won, int drawn, int lost, int goalsFor, int goalsAgainst,
            int points) {
    }

    /** One real match of a reference CSV. */
    public record Result(String round, String homeId, String awayId, int homeGoals, int awayGoals) {
    }

    // ---- reference data (D17: test/tool code only) ----

    /** Walks up from the working directory to the repository's {@code docs/data}; null when not found. */
    public static Path findDocsData() {
        Path p = Path.of("").toAbsolutePath();
        while (p != null) {
            Path d = p.resolve("docs").resolve("data");
            if (Files.isDirectory(d)) {
                return d;
            }
            p = p.getParent();
        }
        return null;
    }

    /** Reads {@code results_<season>.csv} (league) or {@code facup_<season>.csv} (cup, with a round column). */
    public static List<Result> readResults(Path csv) throws IOException {
        List<Result> out = new ArrayList<>();
        if (csv == null || !Files.isRegularFile(csv)) {
            return out;
        }
        List<String> lines = Files.readAllLines(csv, StandardCharsets.UTF_8);
        if (lines.isEmpty()) {
            return out;
        }
        List<String> head = Arrays.asList(lines.get(0).split(","));
        int round = head.indexOf("round");
        int home = head.indexOf("home_id");
        int away = head.indexOf("away_id");
        int hg = head.indexOf("home_goals");
        int ag = head.indexOf("away_goals");
        for (String line : lines.subList(1, lines.size())) {
            String[] f = line.split(",", -1);
            if (f.length <= Math.max(ag, away) || f[hg].isBlank() || f[ag].isBlank()) {
                continue;
            }
            out.add(new Result(round < 0 ? "L" : f[round], f[home].trim(), f[away].trim(),
                    Integer.parseInt(f[hg].trim()), Integer.parseInt(f[ag].trim())));
        }
        return out;
    }

    /** The league table of the results: 2 points a win, 1 a draw; ties on goal average (the 1888-89 rule). */
    public static List<Row> table(List<Result> results) {
        Map<String, int[]> t = new LinkedHashMap<>(); // P W D L F A
        for (Result r : results) {
            int[] h = t.computeIfAbsent(r.homeId(), k -> new int[6]);
            int[] a = t.computeIfAbsent(r.awayId(), k -> new int[6]);
            add(h, r.homeGoals(), r.awayGoals());
            add(a, r.awayGoals(), r.homeGoals());
        }
        List<Row> rows = new ArrayList<>();
        t.forEach((id, v) -> rows.add(new Row(id, v[0], v[1], v[2], v[3], v[4], v[5], 2 * v[1] + v[2])));
        rows.sort((x, y) -> {
            int c = Integer.compare(y.points(), x.points());
            return c != 0 ? c : Double.compare(goalAverage(y), goalAverage(x));
        });
        return rows;
    }

    private static void add(int[] v, int f, int a) {
        v[0]++;
        v[f > a ? 1 : f == a ? 2 : 3]++;
        v[4] += f;
        v[5] += a;
    }

    static double goalAverage(Row r) {
        return r.goalsAgainst() == 0 ? r.goalsFor() * 1000.0 : (double) r.goalsFor() / r.goalsAgainst();
    }

    /** The furthest round each club reached in a cup's results ("F" winner is "W"). */
    public static Map<String, String> cupReach(List<Result> cup) {
        Map<String, String> reach = new HashMap<>();
        for (Result r : cup) {
            String base = r.round().replaceAll("r\\d*$", "");
            for (String club : List.of(r.homeId(), r.awayId())) {
                if (roundRank(base) > roundRank(reach.get(club))) {
                    reach.put(club, base);
                }
            }
            if ("F".equals(r.round()) && r.homeGoals() != r.awayGoals()) {
                reach.put(r.homeGoals() > r.awayGoals() ? r.homeId() : r.awayId(), "W");
            }
        }
        return reach;
    }

    /** Q* < R1 < R2 < R3 < QF < SF < F < W; unknown or null is -1. */
    public static int roundRank(String round) {
        if (round == null) {
            return -1;
        }
        switch (round) {
            case "W":
                return 100;
            case "F":
                return 90;
            case "SF":
                return 80;
            case "QF":
                return 70;
            default:
                if (round.startsWith("R")) {
                    try {
                        return 10 + Integer.parseInt(round.substring(1));
                    } catch (NumberFormatException e) {
                        return 0;
                    }
                }
                return 0; // qualifying
        }
    }

    // ---- the measures ----

    /** Mean absolute difference of final positions, over the clubs in both tables. */
    public static double meanPositionDiff(List<Row> sim, List<Row> real) {
        Map<String, Integer> pos = positions(real);
        int n = 0;
        double sum = 0;
        for (int i = 0; i < sim.size(); i++) {
            Integer p = pos.get(sim.get(i).clubId());
            if (p != null) {
                sum += Math.abs(p - i);
                n++;
            }
        }
        return n == 0 ? Double.NaN : sum / n;
    }

    /** Spearman's rank correlation of the final positions (1 = the real order, 0 = no relation, -1 = reversed). */
    public static double spearman(List<Row> sim, List<Row> real) {
        Map<String, Integer> realPos = positions(real);
        List<String> common = new ArrayList<>();
        for (Row r : sim) {
            if (realPos.containsKey(r.clubId())) {
                common.add(r.clubId());
            }
        }
        int n = common.size();
        if (n < 2) {
            return Double.NaN;
        }
        // re-rank both orders on the common clubs only
        List<String> realOrder = new ArrayList<>(common);
        realOrder.sort((a, b) -> Integer.compare(realPos.get(a), realPos.get(b)));
        double d2 = 0;
        for (int i = 0; i < n; i++) {
            int j = realOrder.indexOf(common.get(i));
            d2 += (double) (i - j) * (i - j);
        }
        return 1 - 6 * d2 / ((double) n * ((double) n * n - 1));
    }

    private static Map<String, Integer> positions(List<Row> table) {
        Map<String, Integer> pos = new HashMap<>();
        for (int i = 0; i < table.size(); i++) {
            pos.put(table.get(i).clubId(), i);
        }
        return pos;
    }

    /** League goals per match of a table (goals for over half the matches played). */
    public static double goalsPerGame(List<Row> table) {
        int goals = 0;
        int played = 0;
        for (Row r : table) {
            goals += r.goalsFor();
            played += r.played();
        }
        return played == 0 ? Double.NaN : goals / (played / 2.0);
    }

    /** The champion's points over the most a club could have won (2 a win). */
    public static double championShare(List<Row> table) {
        if (table.isEmpty() || table.get(0).played() == 0) {
            return Double.NaN;
        }
        return table.get(0).points() / (2.0 * table.get(0).played());
    }

    /** Gini coefficient of the values (0 = all equal, towards 1 = one holds all); negatives are shifted to 0. */
    public static double gini(List<Double> values) {
        if (values.isEmpty()) {
            return Double.NaN;
        }
        double min = Collections.min(values);
        List<Double> v = new ArrayList<>();
        for (double x : values) {
            v.add(min < 0 ? x - min : x);
        }
        Collections.sort(v);
        double sum = 0;
        double weighted = 0;
        for (int i = 0; i < v.size(); i++) {
            sum += v.get(i);
            weighted += (i + 1) * v.get(i);
        }
        int n = v.size();
        return sum == 0 ? 0 : (2 * weighted) / (n * sum) - (n + 1.0) / n;
    }

    public static double mean(List<Double> values) {
        double s = 0;
        int n = 0;
        for (double x : values) {
            if (!Double.isNaN(x)) {
                s += x;
                n++;
            }
        }
        return n == 0 ? Double.NaN : s / n;
    }

    // ---- advisory bands (all placeholder, D30) ----

    /** GREEN when {@code value} is inside [greenLo, greenHi], AMBER inside [amberLo, amberHi], else RED. */
    public static Band band(double value, double greenLo, double greenHi, double amberLo, double amberHi) {
        if (Double.isNaN(value)) {
            return Band.NONE;
        }
        if (value >= greenLo && value <= greenHi) {
            return Band.GREEN;
        }
        return value >= amberLo && value <= amberHi ? Band.AMBER : Band.RED;
    }

    /** Goals per game against the real season: within 20 % green, 40 % amber. */
    public static Band goalsBand(double sim, double real) {
        if (Double.isNaN(real) || real == 0) {
            return band(sim, 3.0, 5.5, 2.0, 7.0); // the 1888-91 league ran about 3.5 to 4.6
        }
        double ratio = sim / real;
        return band(ratio, 0.8, 1.2, 0.6, 1.4);
    }

    /** The cup winner against the real cup: reached the semi-finals really = green, entered the competition = amber. */
    public static Band cupWinnerBand(String winnerId, Map<String, String> realReach, boolean leagueClub) {
        if (winnerId == null) {
            return Band.RED;
        }
        if (realReach.isEmpty()) {
            return leagueClub ? Band.GREEN : Band.AMBER;
        }
        int rank = roundRank(realReach.get(winnerId));
        if (rank >= roundRank("SF")) {
            return Band.GREEN;
        }
        return rank >= 0 || leagueClub ? Band.AMBER : Band.RED;
    }

    // ---- the report ----

    /** One line of the report: a measure for one season, its value over the seeds and its band. */
    public record Line(String season, String metric, double value, double min, double max, String reference,
            Band band, String note) {
    }

    public static Band worst(List<Line> lines) {
        Band w = Band.GREEN;
        for (Line l : lines) {
            if (l.band() == Band.RED) {
                return Band.RED;
            }
            if (l.band() == Band.AMBER) {
                w = Band.AMBER;
            }
        }
        return w;
    }

    public static String markdown(String header, List<Line> lines, List<String> notes) {
        StringBuilder sb = new StringBuilder();
        long red = lines.stream().filter(l -> l.band() == Band.RED).count();
        long amber = lines.stream().filter(l -> l.band() == Band.AMBER).count();
        sb.append("# Drift probe (DIV-00): ").append(worst(lines)).append(", ").append(red).append(" red, ")
                .append(amber).append(" amber of ").append(lines.size()).append(" rows\n\n");
        sb.append(header).append("\n\n");
        sb.append("Advisory only (bands are placeholder, D30): the probe never fails a build.\n\n");
        sb.append("| Season | Measure | Value (mean) | Seeds min..max | History / band | Band | Note |\n");
        sb.append("|---|---|---|---|---|---|---|\n");
        for (Line l : lines) {
            sb.append("| ").append(l.season()).append(" | ").append(l.metric()).append(" | ").append(fmt(l.value()))
                    .append(" | ").append(fmt(l.min())).append("..").append(fmt(l.max())).append(" | ")
                    .append(l.reference()).append(" | ").append(l.band()).append(" | ")
                    .append(l.note() == null ? "" : l.note()).append(" |\n");
        }
        if (!notes.isEmpty()) {
            sb.append("\n## Per seed\n\n");
            for (String n : notes) {
                sb.append("- ").append(n).append('\n');
            }
        }
        return sb.toString();
    }

    public static String json(String header, List<Line> lines, List<String> notes) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n  \"probe\": \"DIV-00\",\n  \"advisory\": true,\n  \"worst\": \"").append(worst(lines))
                .append("\",\n  \"header\": ").append(quote(header)).append(",\n  \"rows\": [\n");
        for (int i = 0; i < lines.size(); i++) {
            Line l = lines.get(i);
            sb.append("    {\"season\": ").append(quote(l.season())).append(", \"metric\": ").append(quote(l.metric()))
                    .append(", \"value\": ").append(num(l.value())).append(", \"min\": ").append(num(l.min()))
                    .append(", \"max\": ").append(num(l.max())).append(", \"reference\": ").append(quote(l.reference()))
                    .append(", \"band\": \"").append(l.band()).append("\", \"note\": ").append(quote(l.note()))
                    .append('}').append(i + 1 < lines.size() ? "," : "").append('\n');
        }
        sb.append("  ],\n  \"seeds\": [");
        for (int i = 0; i < notes.size(); i++) {
            sb.append(i == 0 ? "\n    " : ",\n    ").append(quote(notes.get(i)));
        }
        sb.append(notes.isEmpty() ? "]\n}\n" : "\n  ]\n}\n");
        return sb.toString();
    }

    static String fmt(double v) {
        return Double.isNaN(v) ? "-" : String.format(Locale.ROOT, "%.2f", v);
    }

    static String num(double v) {
        return Double.isNaN(v) || Double.isInfinite(v) ? "null" : String.format(Locale.ROOT, "%.4f", v);
    }

    static String quote(String s) {
        if (s == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.append('"').toString();
    }
}

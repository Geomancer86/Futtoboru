package com.rndmodgames.futtoboru.system.newgame;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * DIFF-01 (docs/design/DIFFICULTY.md section 3.1): the modifier rows of a difficulty level, read from
 * {@code gamedata/core/career/difficulty.json} (all {@code placeholder}, D30). Each row has an Easy, a Normal and a Hard
 * value, a label (Game aid, Game burden) and a description. Nothing reads a value yet (DIFF-02, CAREER-04); the New
 * Career step and Settings only show them, in words.
 */
public final class DifficultyMods {

    private static final String FILE = "gamedata/core/career/difficulty.json";
    private static final String UNIT_POINTS = "points";
    private static List<Row> rows;
    /** CAREER-04a: a row's second value set (the {@code policyEasy/policyNormal/policyHard} fields), by row id */
    private static final java.util.Map<String, double[]> POLICY = new java.util.HashMap<>();

    private DifficultyMods() {
    }

    /**
     * One modifier row.
     *
     * @param label {@code both}: an aid on Easy and a burden on Hard; {@code burden}: only a burden (an optional switch)
     */
    public record Row(String id, String group, String name, double easy, double normal, double hard, String unit,
            String label, String description) {

        /** the value of this row at a level (Custom shows Normal until its rows are picked by hand, DIFF-03) */
        public double value(Difficulty level) {
            return switch (level) {
            case EASY -> easy;
            case HARD -> hard;
            default -> normal;
            };
        }

        /** the label of this row at a level: {@code aid}, {@code burden} or null when the row is as Normal */
        public String labelAt(Difficulty level) {
            if (value(level) == normal) {
                return null;
            }
            return level == Difficulty.EASY && !"burden".equals(label) ? "aid" : "burden";
        }
    }

    /** every row, in file order (empty when the data is missing) */
    public static synchronized List<Row> rows() {
        if (rows == null) {
            rows = Collections.unmodifiableList(load());
        }
        return rows;
    }

    /** the row with this id, or null */
    public static Row row(String id) {
        for (Row r : rows()) {
            if (r.id().equals(id)) {
                return r;
            }
        }
        return null;
    }

    /**
     * CAREER-04a: the second value of a row at a level, where the row has one ({@code learn.delegated}: the share of a
     * desk answered by a standing policy rather than handed over by hand), else {@code fallback}. Custom is Normal.
     */
    public static synchronized double policy(String id, Difficulty level, double fallback) {
        rows();
        double[] v = POLICY.get(id);
        if (v == null) {
            return fallback;
        }
        return switch (level) {
        case EASY -> v[0];
        case HARD -> v[2];
        default -> v[1];
        };
    }

    private static List<Row> load() {
        List<Row> out = new ArrayList<>();
        try (InputStream in = DifficultyMods.class.getClassLoader().getResourceAsStream(FILE)) {
            if (in == null) {
                return out;
            }
            JsonValue root = new JsonReader().parse(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (JsonValue r = root.child; r != null; r = r.next) {
                out.add(new Row(r.getString("id"), r.getString("group", ""), r.getString("name", r.getString("id")),
                        r.getDouble("easy", 0), r.getDouble("normal", 0), r.getDouble("hard", 0),
                        r.getString("unit", ""), r.getString("label", "both"), r.getString("description", "")));
                if (r.has("policyNormal")) {
                    double normal = r.getDouble("policyNormal");
                    POLICY.put(r.getString("id"), new double[] { r.getDouble("policyEasy", normal), normal,
                            r.getDouble("policyHard", normal) });
                }
            }
        } catch (java.io.IOException e) {
            return out;
        }
        return out;
    }

    /** the value of a row at a level, in words ("14 days", "one band kinder", "as it is"); no hidden numbers */
    public static String words(Row row, Difficulty level) {
        double v = row.value(level);
        switch (row.unit()) {
        case "bands":
            return LanguageModLoader.getValue(v > 0 ? "difficulty_val_bands_kinder"
                    : v < 0 ? "difficulty_val_bands_sterner" : "difficulty_val_bands_same");
        case "switch":
            return LanguageModLoader.getValue(v > 0 ? "difficulty_val_on" : "difficulty_val_off");
        case "points":
        case "stars":
            if (v == 0) {
                return LanguageModLoader.getValue("difficulty_val_same");
            }
            return LanguageModLoader.format(row.unit().equals(UNIT_POINTS) ? "difficulty_val_points"
                    : "difficulty_val_stars", (v > 0 ? "+" : "") + number(v));
        case "percent":
            return LanguageModLoader.format("difficulty_val_percent", number(v));
        case "days":
            return LanguageModLoader.format("difficulty_val_days", number(v));
        default:
            return LanguageModLoader.format("difficulty_val_times", number(v));
        }
    }

    /** the language key of a row's label tag ({@code aid} or {@code burden}) */
    public static String labelKey(String tag) {
        return "aid".equals(tag) ? "difficulty_label_aid" : "difficulty_label_burden";
    }

    private static String number(double v) {
        return v == Math.rint(v) ? Long.toString((long) v) : String.format(Locale.ROOT, "%.1f", v);
    }
}

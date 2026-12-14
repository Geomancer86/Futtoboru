package com.rndmodgames.futtoboru.engine.tactics;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC-WHY (FUT-07 card 27): what the repo's measured paired comparisons say about a tactic step
 * ({@code gamedata/core/tactics/measured_why.json}), told on the tactic sheet beside "what it does" and "beaten by".
 * A step with no row says it is not yet measured: never an invented number. No country or year here (D80).
 */
public final class MeasuredWhy {

    /** The file, relative to the class path root. */
    public static final String FILE = "gamedata/core/tactics/measured_why.json";

    /** One measured step: the figures as told, the stars (0 = none) and where they came from. */
    public record Row(String id, String setting, String step, String versus, String engine, String dump,
            String figures, int stars, String starsBasis, String sourceRef) {
    }

    private static final class Default {
        static final MeasuredWhy CORE = load();

        private static MeasuredWhy load() {
            String text = readResource(FILE);
            return text == null ? new MeasuredWhy(Map.of()) : parse(text);
        }
    }

    private static final String[] VERDICT = { "tac_why_verdict_1", "tac_why_verdict_2", "tac_why_verdict_3",
            "tac_why_verdict_4", "tac_why_verdict_5" };

    private final Map<String, Row> rows;

    private MeasuredWhy(Map<String, Row> rows) {
        this.rows = rows;
    }

    public static MeasuredWhy loadDefault() {
        return Default.CORE;
    }

    /** The rows of the text of a {@code measured_why.json}. Throws on a row without setting, step or figures. */
    public static MeasuredWhy parse(String json) {
        JsonValue root = new JsonReader().parse(json);
        if (root == null || !root.isObject() || root.getInt("version", 0) != 1) {
            throw new IllegalArgumentException("tactics/measured_why.json: version must be 1");
        }
        Map<String, Row> out = new TreeMap<>();
        JsonValue list = root.get("rows");
        for (JsonValue r = list == null ? null : list.child; r != null; r = r.next) {
            Row row = new Row(r.getString("id"), r.getString("setting"), r.getString("step"),
                    r.getString("versus", null), r.getString("engine", ""), r.getString("dump", ""),
                    r.getString("figures"), r.getInt("stars", 0), r.getString("starsBasis", ""),
                    r.has("source") ? r.get("source").getString("ref", "") : "");
            if (out.put(row.setting() + ":" + row.step(), row) != null) {
                throw new IllegalArgumentException("tactics/measured_why.json: " + row.setting() + " " + row.step()
                        + " twice");
            }
        }
        return new MeasuredWhy(out);
    }

    /** The measured row of a step, or null when it was never measured. */
    public Row of(String setting, String step) {
        return rows.get(setting + ":" + step);
    }

    public int size() {
        return rows.size();
    }

    /**
     * The line the sheet shows for a step: the measured figures with the verdict in words and stars (D46), or "not yet
     * measured". The words follow the stars: 1 clearly worse .. 3 level .. 5 clearly better.
     */
    public String line(String setting, String step) {
        Row r = of(setting, step);
        if (r == null) {
            return LanguageModLoader.getValue("tac_why_unmeasured");
        }
        String tail = "";
        if (r.stars() > 0) {
            tail = " " + PerceptionStars.withText(LanguageModLoader.getValue(VERDICT[Math.max(1, Math.min(5, r.stars())) - 1]),
                    PerceptionStars.whole(r.stars()));
        }
        return LanguageModLoader.format("tac_why_measured", r.figures(), r.engine(), tail);
    }

    private static String readResource(String path) {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) {
            cl = MeasuredWhy.class.getClassLoader();
        }
        try (InputStream in = cl.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }
}

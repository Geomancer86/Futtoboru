package com.rndmodgames.futtoboru.engine.tactics;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * TAC66-20 (D84/D86): the shape-and-role timeline of {@code gamedata/core/tactics/eras.json}. A row gives the first
 * season (start year) a shape step ({@code kind} "shape", {@code ref} a step id of options.json) or a role ({@code kind}
 * "role", {@code ref} a role id of roles.json) is available in a country. The catalogues merge the rows into the
 * step's and role's {@code countryFrom}, so {@link TacticEra} (the one gate) decides for the sheet, the AI and the
 * compiler alike. A row replaces that country's own start. No country or year is named in Java (D80).
 */
public final class TacticTimeline {

    /** The file, relative to the class path root. */
    public static final String FILE = "gamedata/core/tactics/eras.json";

    /** No rows. */
    public static final TacticTimeline EMPTY = new TacticTimeline(Map.of());

    private static final class Default {
        static final TacticTimeline CORE = load();

        private static TacticTimeline load() {
            String text = readResource(FILE);
            return text == null ? EMPTY : parse(text);
        }
    }

    // "kind:ref" -> country -> first season
    private final Map<String, Map<String, Integer>> rows;

    private TacticTimeline(Map<String, Map<String, Integer>> rows) {
        this.rows = rows;
    }

    /** The core timeline (empty when the file is missing). */
    public static TacticTimeline loadDefault() {
        return Default.CORE;
    }

    /** The timeline of the text of an {@code eras.json}. Throws on a row without kind, ref, country or season. */
    public static TacticTimeline parse(String json) {
        JsonValue root = new JsonReader().parse(json);
        if (root == null || !root.isObject() || root.getInt("version", 0) != 1) {
            throw new IllegalArgumentException("tactics/eras.json: version must be 1");
        }
        Map<String, Map<String, Integer>> out = new TreeMap<>();
        JsonValue list = root.get("rows");
        for (JsonValue r = list == null ? null : list.child; r != null; r = r.next) {
            String kind = r.getString("kind");
            String ref = r.getString("ref");
            String country = r.getString("country");
            Map<String, Integer> byCountry = out.computeIfAbsent(kind + ":" + ref, k -> new TreeMap<>());
            if (byCountry.put(country, r.getInt("fromSeason")) != null) {
                throw new IllegalArgumentException("tactics/eras.json: " + kind + " " + ref + " " + country + " twice");
            }
        }
        return new TacticTimeline(out);
    }

    /** The first season of {@code ref} of {@code kind} in {@code country}, or null when no row says. */
    public Integer fromSeason(String kind, String ref, String country) {
        Map<String, Integer> m = rows.get(kind + ":" + ref);
        return m == null || country == null ? null : m.get(country);
    }

    /** {@code own} (a step's or role's countryFrom) with this timeline's rows for {@code kind}/{@code ref} laid over it. */
    Map<String, Integer> overlay(String kind, String ref, Map<String, Integer> own) {
        Map<String, Integer> rowsOf = rows.get(kind + ":" + ref);
        if (rowsOf == null) {
            return own;
        }
        Map<String, Integer> out = new TreeMap<>(own);
        out.putAll(rowsOf);
        return out;
    }

    private static String readResource(String path) {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) {
            cl = TacticTimeline.class.getClassLoader();
        }
        try (InputStream in = cl.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }
}

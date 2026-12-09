package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * FIX-ARG-BODIES-PTS: the governing bodies of a country on a day, from the dated rows of
 * {@code gamedata/core/authorities.json} ({@code founded}, {@code dissolved}). Argentina's schisms (the 1912-14
 * federation, the 1919-26 Amateurs, the 1926 merger body, the 1931 professional Liga, the 1934 AFA) are rows of their
 * own, each with its dated name and what it ran. A body with no {@code dissolved} is still alive.
 */
public final class GoverningBodies {

    private static volatile JsonValue shipped;

    private GoverningBodies() {
    }

    /**
     * The ids of the country's bodies in force on {@code day} (founded on or before it, not yet dissolved), the
     * newest founded first: in 1932 the professional Liga before the amateur association.
     */
    public static List<String> inForce(String country, LocalDate day) {
        List<JsonValue> found = new ArrayList<>();
        for (JsonValue a = all().child; a != null; a = a.next) {
            if (country != null && country.equals(a.getString("country", null)) && day != null
                    && !day.isBefore(date(a, "founded"))) {
                LocalDate end = date(a, "dissolved");
                if (end == null || day.isBefore(end)) {
                    found.add(a);
                }
            }
        }
        found.sort(Comparator.comparing((JsonValue a) -> date(a, "founded")).reversed());
        List<String> ids = new ArrayList<>();
        for (JsonValue a : found) {
            ids.add(a.getString("id"));
        }
        return ids;
    }

    /** The body's own name (the row's {@code name}), or null for an unknown id. */
    public static String name(String id) {
        for (JsonValue a = all().child; a != null; a = a.next) {
            if (a.getString("id", "").equals(id)) {
                return a.getString("name", null);
            }
        }
        return null;
    }

    private static LocalDate date(JsonValue a, String field) {
        String s = a.getString(field, null);
        return s == null ? null : LocalDate.parse(s.substring(0, 10));
    }

    private static JsonValue all() {
        JsonValue v = shipped;
        if (v == null) {
            try (java.io.InputStream in = GoverningBodies.class.getClassLoader()
                    .getResourceAsStream("gamedata/core/authorities.json")) {
                v = new JsonReader().parse(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            } catch (java.io.IOException | NullPointerException e) {
                v = new JsonReader().parse("[]");
            }
            shipped = v;
        }
        return v;
    }
}

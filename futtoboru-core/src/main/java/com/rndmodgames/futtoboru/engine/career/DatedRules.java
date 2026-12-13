package com.rndmodgames.futtoboru.engine.career;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * SUCC-01 (D83, D80): a table of rule numbers by group, key, country and from-year, read from one data file
 * ({@code succession_rule} records). A row with no country holds for every country; a row with a country wins over it.
 * Among rows of the same kind that hold, the one with the latest {@code from} wins. Pure lookups: nothing is drawn, no
 * country or year is named in code (callers pass {@code CountryContext.of(club)} and the season year).
 */
public final class DatedRules {

    /** One row of the file. */
    private record Row(String group, String key, String country, int from, int to, double value, String confidence) {
    }

    private final List<Row> rows = new ArrayList<>();

    public static DatedRules load(String resource) {
        DatedRules t = new DatedRules();
        try (InputStream in = DatedRules.class.getClassLoader().getResourceAsStream(resource)) {
            if (in != null) {
                JsonValue root = new JsonReader().parse(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (JsonValue r = root.child; r != null; r = r.next) {
                    t.rows.add(new Row(r.getString("group"), r.getString("key"), r.getString("country", null),
                            r.getInt("from"), r.getInt("to", Integer.MAX_VALUE), r.getDouble("value"),
                            r.getString("confidence", "placeholder")));
                }
            }
        } catch (IOException e) {
            // an unreadable file leaves the table empty: every lookup answers its default
        }
        return t;
    }

    int size() {
        return rows.size();
    }

    private Row find(String group, String key, String country, int year) {
        Row best = null;
        for (Row r : rows) {
            if (!r.group.equals(group) || !r.key.equals(key) || year < r.from || year > r.to) {
                continue;
            }
            if (r.country != null && !r.country.equals(country)) {
                continue;
            }
            if (best == null || (r.country != null && best.country == null)
                    || ((r.country != null) == (best.country != null) && r.from > best.from)) {
                best = r;
            }
        }
        return best;
    }

    public double value(String group, String key, String country, int year, double def) {
        Row r = find(group, key, country, year);
        return r != null ? r.value : def;
    }

    boolean has(String group, String key, String country, int year) {
        return find(group, key, country, year) != null;
    }

    boolean placeholder(String group, String key, String country, int year) {
        Row r = find(group, key, country, year);
        return r != null && "placeholder".equals(r.confidence);
    }
}

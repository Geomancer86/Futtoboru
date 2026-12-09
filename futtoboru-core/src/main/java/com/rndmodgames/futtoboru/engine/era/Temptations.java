package com.rndmodgames.futtoboru.engine.era;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * ASM-21 (D89, D80): the temptation event kinds of {@code politics/temptations.json}, dated by {@code from}/{@code to}
 * years and optionally one country. A row is a kind of event, never a person (D89); no body, country or year is named
 * here. ASM-22 offers them and keeps the exposure ledger; this loader only answers which kinds are on the table.
 */
public final class Temptations {

    /** One event kind: its risk channel, the gain (votes or money), the per-act exposure and the years before it lands. */
    public record Kind(String id, String kind, String channel, double gain, double exposure, double delayYears,
            String country, int from, int to) {

        boolean holds(String forCountry, int year) {
            return year >= from && year <= to && (country == null || country.equals(forCountry));
        }
    }

    private static List<Kind> shipped;

    private Temptations() {
    }

    /** The kinds on the table for a country on a day, in file order. */
    public static List<Kind> available(String country, LocalDate day) {
        List<Kind> out = new ArrayList<>();
        for (Kind k : data()) {
            if (k.holds(country, day.getYear())) {
                out.add(k);
            }
        }
        return out;
    }

    private static synchronized List<Kind> data() {
        if (shipped == null) {
            shipped = load("gamedata/core/politics/temptations.json");
        }
        return shipped;
    }

    static List<Kind> load(String resource) {
        try (InputStream in = Temptations.class.getClassLoader().getResourceAsStream(resource)) {
            if (in != null) {
                return parse(new JsonReader().parse(new InputStreamReader(in, StandardCharsets.UTF_8)));
            }
        } catch (IOException e) {
            // an unreadable file offers no temptation
        }
        return List.of();
    }

    static List<Kind> parse(JsonValue root) {
        List<Kind> rows = new ArrayList<>();
        for (JsonValue r = root.child; r != null; r = r.next) {
            rows.add(new Kind(r.getString("id"), r.getString("kind"), r.getString("channel"), r.getDouble("gain", 0),
                    r.getDouble("exposure", 0), r.getDouble("delayYears", 0), r.getString("country", null),
                    r.getInt("from", Integer.MIN_VALUE), r.getInt("to", Integer.MAX_VALUE)));
        }
        return rows;
    }
}

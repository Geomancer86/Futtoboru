package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * W65-03 (D73, docs/design/WORLD_1965.md §4.2): which governing bodies (FIFA, CONMEBOL, UEFA, AFC, CAF, CONCACAF, OFC:
 * {@code authorities.json} ids) a country's association belonged to on a day, from the dated {@code memberships} on its
 * row in {@code countries.json}. The British associations were out of FIFA 1920-1924 and 1928-1946.
 * <p>
 * Dates are {@code yyyy}, {@code yyyy-mm} or {@code yyyy-mm-dd} and compare as text; a partial {@code until} covers its
 * whole year or month (same rule as {@code membership_on} in validate.py and {@code CountryName}). Data and lookup
 * only: nothing in gameplay reads it yet (the continental cups, CONT-xx, will).
 */
public final class Bodies {

    /** ASMR-01: as {@link #nameOf(LivingHistoryData, Body, LocalDate)} with the shipped data (for callers with no data at hand). */
    public static String nameOf(com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body body, LocalDate date) {
        return nameOf(Meetings.data(), body, date);
    }

    /** ASMR-01: the name {@code body} bore on {@code date} (its dated nameHistory), else its record name. */
    public static String nameOf(com.rndmodgames.futtoboru.system.data.LivingHistoryData data,
            com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body body, LocalDate date) {
        if (body == null) {
            return null;
        }
        String dated = data == null ? null : data.nameOn(body.id(), date);
        return dated == null ? body.name() : dated;
    }


    /** One spell of a country's association in {@code body}, both ends included ({@code until} null = still in). */
    public record Spell(String body, String from, String until) {

        /** @return true when the spell covers the day (yyyy[-mm[-dd]]) */
        public boolean covers(String day) {
            return day != null && from.compareTo(day) <= 0
                    && (until == null || day.compareTo(until) <= 0 || day.startsWith(until));
        }
    }

    /** The spells of one game data, by country data id. */
    public static final class Table {

        private final Map<String, List<Spell>> countries;

        Table(Map<String, List<Spell>> countries) {
            this.countries = Collections.unmodifiableMap(countries);
        }

        /** @return the country's spells in file order (empty when it has none) */
        public List<Spell> spells(String country) {
            List<Spell> s = country == null ? null : countries.get(country);
            return s == null ? List.of() : s;
        }

        /** @return true when {@code country}'s association was a member of {@code body} on {@code day} */
        public boolean memberOn(String country, String body, LocalDate day) {
            return day != null && memberOn(country, body, day.toString());
        }

        /** @return true when {@code country}'s association was a member of {@code body} on {@code day} (yyyy[-mm[-dd]]) */
        public boolean memberOn(String country, String body, String day) {
            for (Spell s : spells(country)) {
                if (s.body().equals(body) && s.covers(day)) {
                    return true;
                }
            }
            return false;
        }

        /** @return the bodies the country belonged to on the day, in file order */
        public List<String> bodiesOn(String country, LocalDate day) {
            List<String> out = new ArrayList<>();
            for (Spell s : spells(country)) {
                if (day != null && s.covers(day.toString()) && !out.contains(s.body())) {
                    out.add(s.body());
                }
            }
            return out;
        }
    }

    private static Object cachedFor; // GameData.keyOf: never the data itself
    private static Table cached = new Table(Map.of());

    private Bodies() {
    }

    /** @return true when {@code country}'s association was in {@code body} on {@code day}, in the loaded game data */
    public static boolean memberOn(String country, String body, LocalDate day) {
        return table().memberOn(country, body, day);
    }

    /** The table of the loaded game data (empty without one). */
    public static synchronized Table table() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        return table(db != null ? db.getGameData() : null);
    }

    /** The table of {@code data}; cached for the last data seen. */
    public static synchronized Table table(GameData data) {
        if (data == null) {
            return new Table(Map.of());
        }
        if (GameData.keyOf(data) != cachedFor) {
            Map<String, List<Spell>> countries = new LinkedHashMap<>();
            for (DataRecord r : data.records("country", null)) {
                JsonValue spells = r.raw("memberships");
                if (spells == null) {
                    continue;
                }
                List<Spell> list = new ArrayList<>();
                for (JsonValue x = spells.child; x != null; x = x.next) {
                    list.add(new Spell(x.getString("body"), x.getString("from"), x.getString("until", null)));
                }
                countries.put(r.id(), Collections.unmodifiableList(list));
            }
            cached = new Table(countries);
            cachedFor = GameData.keyOf(data);
        }
        return cached;
    }
}

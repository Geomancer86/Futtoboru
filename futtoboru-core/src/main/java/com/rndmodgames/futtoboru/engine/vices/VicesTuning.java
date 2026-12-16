package com.rndmodgames.futtoboru.engine.vices;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * VH-2a: the tuning numbers of the vice, illness and treatment systems (drink habits, rumours, influenza, constitution,
 * temperament, treatments), from {@code gamedata/core/health/tuning.json} with an era range per entry ({@code from} to
 * {@code to}, season start years: 1888 is 1888-89; no {@code to} means "from then on"). Every number is a
 * {@code placeholder} (D30). The code keeps its own defaults and uses them when nothing is loaded, when the day is not
 * known yet, or when no entry covers the season: the loaded values equal those defaults today (a test pins that).
 *
 * <p>The era follows the day last set with {@link #setDay}: the daily steps set it from the date they run on, so a
 * letter answered between days uses the last day's era.
 */
public final class VicesTuning {

    /** One number for an era: {@code to} is null when open-ended. */
    public record Entry(String id, String group, String key, double value, int from, Integer to) {

        /** @return true when the season (its start year) lies in this entry's era */
        public boolean covers(int season) {
            return season >= from && (to == null || season <= to);
        }
    }

    private static volatile Object cachedFor; // GameData.keyOf: never the data itself
    private static volatile Map<String, List<Entry>> byName = Map.of();
    private static volatile boolean manual;
    private static volatile int season = Integer.MIN_VALUE;

    private VicesTuning() {
    }

    /** @return the season start year of a day: from July the year itself, before it the year before */
    public static int seasonOf(LocalDate day) {
        return SeasonWindow.yearOf(day, java.time.Month.JULY); // ARG-PLAY-2
    }

    /** Sets the day the era follows (null: not known, the code defaults apply). */
    public static void setDay(LocalDate day) {
        season = day == null ? Integer.MIN_VALUE : seasonOf(day);
    }

    /** @return the loaded entries' name for lookup */
    private static String name(String group, String key) {
        return group + "/" + key;
    }

    /** The entries of the loaded game data's {@code health/tuning.json}, in file order (none when nothing is loaded). */
    public static List<Entry> from(GameData data) {
        List<Entry> out = new ArrayList<>();
        if (data == null) {
            return out;
        }
        for (DataRecord r : data.records("vice_tuning", null)) {
            if (r.decimal("value") != null && r.integer("from") != null && r.str("group", null) != null
                    && r.str("key", null) != null) {
                out.add(new Entry(r.str("id", null), r.str("group"), r.str("key"), r.decimal("value").doubleValue(),
                        r.integer("from"), r.integer("to")));
            }
        }
        return out;
    }

    /** Installs entries by hand (tests) and stops loading from the game data until {@link #reset}. */
    public static synchronized void install(List<Entry> entries) {
        put(entries);
        manual = true;
    }

    private static void put(List<Entry> entries) {
        Map<String, List<Entry>> m = new HashMap<>();
        for (Entry e : entries) {
            m.computeIfAbsent(name(e.group(), e.key()), k -> new ArrayList<>()).add(e);
        }
        byName = m;
    }

    /** Forgets what was installed or loaded and the day (the code defaults apply again). */
    public static synchronized void reset() {
        cachedFor = null;
        manual = false;
        byName = Map.of();
        season = Integer.MIN_VALUE;
    }

    private static Map<String, List<Entry>> table() {
        DatabaseLoader loader = DatabaseLoader.getInstance();
        GameData data = loader != null ? loader.getGameData() : null;
        if (!manual && data != null && GameData.keyOf(data) != cachedFor) {
            synchronized (VicesTuning.class) {
                if (!manual && GameData.keyOf(data) != cachedFor) {
                    put(from(data));
                    cachedFor = GameData.keyOf(data);
                }
            }
        }
        return byName;
    }

    /** @return the number for the group and key in the current era, or {@code fallback} (the code default) */
    public static double num(String group, String key, double fallback) {
        return numAt(season, group, key, fallback);
    }

    /** @return the number for a season (start year) or {@code fallback}; the entry that starts latest wins */
    public static double numAt(int seasonStart, String group, String key, double fallback) {
        if (seasonStart == Integer.MIN_VALUE) {
            return fallback;
        }
        List<Entry> list = table().get(name(group, key));
        Entry best = null;
        if (list != null) {
            for (Entry e : list) {
                if (e.covers(seasonStart) && (best == null || e.from() > best.from())) {
                    best = e;
                }
            }
        }
        return best != null ? best.value() : fallback;
    }

    /** @return the code defaults of a group with the current era's numbers laid over them (a new map) */
    public static Map<String, Double> overlay(String group, Map<String, Double> codeDefaults) {
        Map<String, Double> out = new LinkedHashMap<>();
        for (Map.Entry<String, Double> e : codeDefaults.entrySet()) {
            out.put(e.getKey(), num(group, e.getKey(), e.getValue()));
        }
        return out;
    }
}

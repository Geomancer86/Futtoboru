package com.rndmodgames.futtoboru.engine.travel;

import java.util.LinkedHashMap;
import java.util.Map;

import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * TRAVEL-01: the numbers of a journey to an away match, from {@code gamedata/core/travel/tuning.json} laid over the
 * code defaults below. Every number is a <b>placeholder</b> estimate (D30). Built from the game data it is given: no
 * static lookup.
 */
public final class TravelRules {

    /** The code defaults (the shipped file holds the same values; a test pins that). */
    public static final Map<String, Double> DEFAULTS = new LinkedHashMap<>();

    static {
        DEFAULTS.put("rail-from-season", 1888.0);
        DEFAULTS.put("rail-factor", 1.3);
        DEFAULTS.put("train-kmh", 38.0);
        DEFAULTS.put("brake-kmh", 10.0);
        DEFAULTS.put("brake-max-km", 25.0);
        DEFAULTS.put("unknown-km", 120.0);
        DEFAULTS.put("party", 14.0);
        DEFAULTS.put("fare-third-pence-per-km", 0.45);
        DEFAULTS.put("fare-saloon-mul", 2.5);
        DEFAULTS.put("brake-hire-pence-per-km", 28.0);
        DEFAULTS.put("hotel-pence-per-man", 72.0);
        DEFAULTS.put("fatigue-per-hour-third", 2.2);
        DEFAULTS.put("fatigue-saloon-mul", 0.6);
        DEFAULTS.put("fatigue-per-hour-brake", 3.0);
        DEFAULTS.put("fatigue-free-hours", 0.5);
        DEFAULTS.put("overnight-keep", 0.25);
        DEFAULTS.put("fatigue-max", 14.0);
        DEFAULTS.put("late-min-hours", 3.0);
        DEFAULTS.put("late-base", 0.03);
        DEFAULTS.put("late-per-hour", 0.03);
        DEFAULTS.put("late-cap", 0.2);
        DEFAULTS.put("late-saloon-mul", 0.5);
        DEFAULTS.put("late-minutes-min", 5.0);
        DEFAULTS.put("late-minutes-span", 25.0);
        DEFAULTS.put("late-fatigue", 2.0);
        DEFAULTS.put("ai-overnight-hours", 3.5);
        DEFAULTS.put("ai-comfort-pounds", 150.0);
        DEFAULTS.put("ai-rich-pounds", 600.0);
    }

    /** The code defaults alone (tests, headless tools, no game data). */
    public static final TravelRules CODE = new TravelRules(Map.of());

    private final Map<String, Double> loaded;

    private TravelRules(Map<String, Double> loaded) {
        this.loaded = loaded;
    }

    /** The rules of a game data (null: the code defaults). */
    public static TravelRules of(GameData data) {
        if (data == null) {
            return CODE;
        }
        Map<String, Double> m = new LinkedHashMap<>();
        for (DataRecord r : data.records("travel_tuning", null)) {
            if (r.decimal("value") != null && "travel".equals(r.str("group", null)) && r.str("key", null) != null) {
                m.put(r.str("key"), r.decimal("value").doubleValue());
            }
        }
        return m.isEmpty() ? CODE : new TravelRules(m);
    }

    /** @return the number for {@code key} (the file's, else the code default) */
    public double get(String key) {
        Double v = loaded.get(key);
        if (v != null) {
            return v;
        }
        Double d = DEFAULTS.get(key);
        if (d == null) {
            throw new IllegalArgumentException("no travel rule " + key);
        }
        return d;
    }

    /** @return the number as a whole number */
    public int whole(String key) {
        return (int) Math.round(get(key));
    }
}

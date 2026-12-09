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
        // SEA-LEG-01 / TOUR-01 (D30): the sea leg and the summer tours
        DEFAULTS.put("sea-anchor-year-1", 1900.0);
        DEFAULTS.put("sea-days-1", 24.0);
        DEFAULTS.put("sea-anchor-year-2", 1925.0);
        DEFAULTS.put("sea-days-2", 16.0);
        DEFAULTS.put("sea-days-min", 12.0);
        DEFAULTS.put("sea-days-max", 32.0);
        DEFAULTS.put("sea-fare-pounds-per-man", 22.0);
        DEFAULTS.put("sea-fatigue-per-day", 0.5);
        DEFAULTS.put("sea-fatigue-max", 9.0);
        DEFAULTS.put("ferry-from-season", 1888.0);
        DEFAULTS.put("ferry-hours", 8.0);
        DEFAULTS.put("ferry-fare-pence-per-man", 120.0);
        DEFAULTS.put("ferry-fatigue", 1.0);
        DEFAULTS.put("tour-from-season", 1904.0);
        DEFAULTS.put("tour-min-stature", 30.0);
        DEFAULTS.put("tour-games", 4.0);
        DEFAULTS.put("tour-game-gap-days", 3.0);
        DEFAULTS.put("tour-first-departure-days", 14.0);
        DEFAULTS.put("tour-latest-return-days", 118.0);
        DEFAULTS.put("tour-offer-window-days", 40.0);
        DEFAULTS.put("tour-keep-pence-per-man-day", 60.0);
        DEFAULTS.put("tour-guarantee-pounds", 900.0);
        DEFAULTS.put("tour-guarantee-stature-mul", 0.01);
        DEFAULTS.put("tour-gate-pounds", 120.0);
        DEFAULTS.put("tour-gate-share", 0.4);
        DEFAULTS.put("tour-return-fatigue-per-game", 1.5);
        DEFAULTS.put("tour-goal-par", 1.6);
        DEFAULTS.put("tour-goal-edge", 40.0);
        DEFAULTS.put("tour-host-stature", 35.0);
        DEFAULTS.put("tour-ai-chance", 0.25);
        DEFAULTS.put("tour-ai-max", 3.0);
        DEFAULTS.put("tour-ai-reserve-mul", 2.0);
        DEFAULTS.put("tour-rumour-chance", 0.3);
        // CONT-13 (D30): the away leg of a continental tie by air
        DEFAULTS.put("air-from-season", 1950.0);
        DEFAULTS.put("air-kmh", 400.0);
        DEFAULTS.put("air-airport-hours", 2.0);
        DEFAULTS.put("air-unknown-km", 1500.0);
        DEFAULTS.put("air-party", 18.0);
        DEFAULTS.put("air-fare-pounds-per-man", 30.0);
        DEFAULTS.put("air-hotel-pounds-per-man-night", 8.0);
        DEFAULTS.put("air-fatigue-base", 5.0);
        DEFAULTS.put("air-fatigue-per-hour", 1.5);
        DEFAULTS.put("air-fatigue-max", 16.0);
        DEFAULTS.put("air-keep-day-before", 0.5);
        DEFAULTS.put("air-keep-two-days", 0.2);
        DEFAULTS.put("air-letter-days", 5.0);
        DEFAULTS.put("air-ai-early-pounds", 5000.0);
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

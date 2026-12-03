package com.rndmodgames.futtoboru.match.ecs.view;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * FUT-03 C-11 / E-07: how often it is foggy and how brown the fog is, by town, month and year, as data
 * ({@code gfx/fog_climate.json}, placeholders, D30). View only: it adds a haze to the drawing on some days and tints
 * the fog; it never reads or changes the simulation's weather, so the StateHash is untouched. The roll for a day is a
 * pure function of the ground seed, the date and the town.
 */
public final class FogClimate {

    public static final String PATH = "gfx/fog_climate.json";

    /** Clean valley mist and the brown of coal smoke ({@code 0x8A7F63}, the C-11 card). */
    public static final int MIST_RGB = 0xC7D1DB;
    public static final int SMOG_RGB = 0x8A7F63;

    private static FogClimate shipped;

    private final double chance;
    private final double defaultSmoke;
    private final double[] months;
    private final double[][] eras;
    private final Map<String, Double> towns;

    private FogClimate(double chance, double defaultSmoke, double[] months, double[][] eras, Map<String, Double> towns) {
        this.chance = chance;
        this.defaultSmoke = defaultSmoke;
        this.months = months;
        this.eras = eras;
        this.towns = towns;
    }

    /** The shipped table, read once. */
    public static synchronized FogClimate shipped() {
        if (shipped == null) {
            try (InputStream in = FogClimate.class.getClassLoader().getResourceAsStream(PATH)) {
                if (in == null) {
                    throw new IllegalStateException(PATH + " is missing from the classpath");
                }
                shipped = parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new IllegalStateException("cannot read " + PATH, e);
            }
        }
        return shipped;
    }

    /** A table from this text (strict about the month and era shapes). */
    public static FogClimate parse(String json) {
        JsonValue root = new JsonReader().parse(json);
        JsonValue m = root.get("months");
        if (m == null || m.size != 12) {
            throw new IllegalArgumentException("months needs 12 values");
        }
        double[] months = new double[12];
        for (int i = 0; i < 12; i++) {
            months[i] = m.getDouble(i);
        }
        JsonValue e = root.get("eras");
        if (e == null || e.size == 0) {
            throw new IllegalArgumentException("eras needs at least one point");
        }
        double[][] eras = new double[e.size][];
        for (int i = 0; i < e.size; i++) {
            eras[i] = new double[] { e.get(i).getDouble(0), e.get(i).getDouble(1) };
        }
        Map<String, Double> towns = new HashMap<>();
        for (JsonValue t = root.get("towns").child; t != null; t = t.next) {
            towns.put(t.name, t.asDouble());
        }
        return new FogClimate(root.getDouble("chance"), root.getDouble("defaultSmoke"), months, eras, towns);
    }

    /** The clubs with a smoke level. */
    public Set<String> towns() {
        return towns.keySet();
    }

    /** Smokiness of a town 0..1 (clean valley mist to industrial smoke); the default for an unknown place. */
    public double townSmoke(String place) {
        Double s = place == null ? null : towns.get(place);
        return s == null ? defaultSmoke : s;
    }

    /** Share of the peak for a month 1..12. */
    public double month(int month) {
        return months[Math.floorMod(month - 1, 12)];
    }

    /** Share of the peak for a year: linear between the points, flat outside them. */
    public double era(int year) {
        if (year <= eras[0][0]) {
            return eras[0][1];
        }
        for (int i = 1; i < eras.length; i++) {
            if (year <= eras[i][0]) {
                double t = (year - eras[i - 1][0]) / (eras[i][0] - eras[i - 1][0]);
                return eras[i - 1][1] + (eras[i][1] - eras[i - 1][1]) * t;
            }
        }
        return eras[eras.length - 1][1];
    }

    /** How brown the fog of this place and year is, 0 (mist) .. 1 (sulphur smog); 0 with no date. */
    public double smog(String place, LocalDate day) {
        return day == null ? 0 : Math.min(1, townSmoke(place) * era(day.getYear()));
    }

    /** Chance of a hazy day at this place on this date. */
    public double chance(String place, LocalDate day) {
        if (day == null) {
            return 0;
        }
        return Math.min(1, chance * month(day.getMonthValue()) * (0.3 + 0.7 * townSmoke(place)) * era(day.getYear()));
    }

    /**
     * Extra fog thickness 0..0.5 of the day, on top of the sim's own: 0 on most days, 0.15 to 0.45 on a hazy one. A
     * pure function of the ground seed, the date and the town.
     */
    public double ambientFog(String place, LocalDate day, long groundSeed) {
        double p = chance(place, day);
        if (p <= 0) {
            return 0;
        }
        long h = ManLook.mix(groundSeed ^ ManLook.mix(day.toEpochDay() * 31 + (place == null ? 0 : place.hashCode())));
        double u = (h >>> 11) / (double) (1L << 53);
        return u < p ? 0.15 + 0.30 * (1 - u / p) : 0;
    }

    /** The fog colour for a smog level: clean grey-blue mist toward sulphur brown. */
    public static int colour(double smog) {
        return ArtMath.mix(MIST_RGB, SMOG_RGB, Math.max(0, Math.min(1, smog)));
    }
}

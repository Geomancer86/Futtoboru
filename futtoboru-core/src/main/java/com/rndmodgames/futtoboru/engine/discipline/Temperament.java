package com.rndmodgames.futtoboru.engine.discipline;

import java.util.LinkedHashMap;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.vices.VicesTuning;

/**
 * VH-3a: a man's hidden temperament, 0..100, steady (0) to hot-headed (100); never shown as a number. Generated once
 * from his id by a fixed hash (mean of two draws, mean 50), saved on {@link Player#getTemperament()} once set. It
 * scales, around 1 at the mean (so a club of average men offends and sours as often as before): the weight and chance
 * of the offences other than drink ({@link #offenceFactor}: lateness, insolence), and how far a blow to his spirits
 * falls ({@link #swing}): a strict rule book souring him, being dropped, a fine. A rise is never scaled. Every club
 * alike (D31). Every number is a placeholder (D30).
 */
public final class Temperament {

    /** placeholder (D30): offences move this much over the spread (t = 0: x0.4, t = 100: x1.6) */
    static final double OFFENCE_SPREAD = 0.6;
    /** placeholder (D30): a fall of spirits moves this much (t = 0: x0.5, t = 100: x1.5) */
    static final double SWING_SPREAD = 0.5;
    static final double MID = 50;
    private static final long SALT_A = 7;
    private static final long SALT_B = 8;

    private Temperament() {
    }

    /** @return the temperament a man of this id is born with (0..100, one decimal, mean 50) */
    public static double generate(long id) {
        double u = (DrinkHabits.hash(id, SALT_A) + DrinkHabits.hash(id, SALT_B)) / 2.0;
        return Math.round(1000.0 * u) / 10.0;
    }

    /** @return his temperament; generated from his id the first time (and kept) */
    public static double of(Player p) {
        if (p.getTemperament() == null) {
            p.setTemperament(p.getId() != null ? generate(p.getId()) : MID);
        }
        return p.getTemperament();
    }

    /** VH-2a: the code defaults of the "temperament" tuning group (health/tuning.json overlays them per era). */
    public static Map<String, Double> codeDefaults() {
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("offence-spread", (double) OFFENCE_SPREAD);
        m.put("swing-spread", (double) SWING_SPREAD);
        return m;
    }

    private static double around(Player p, double spread) {
        return 1 + spread * (of(p) - MID) / MID;
    }

    /** @return the factor on the weight and chance of his lateness and insolence offences */
    public static double offenceFactor(Player p) {
        return around(p, VicesTuning.num("temperament", "offence-spread", OFFENCE_SPREAD));
    }

    /** @return the factor on a fall of his spirits */
    public static double swing(Player p) {
        return around(p, VicesTuning.num("temperament", "swing-spread", SWING_SPREAD));
    }

    /** @return {@code delta} as he takes it: a fall is scaled by his temper, a rise is not */
    public static double swing(Player p, double delta) {
        return delta < 0 && p != null ? delta * swing(p) : delta;
    }

    /** @return the band 0 (steady) to 4 (quick-tempered) */
    public static int band(double t) {
        return t < 20 ? 0 : t < 38 ? 1 : t < 62 ? 2 : t < 80 ? 3 : 4;
    }

    /** @return the bundle key of his word (what a judge who has seen enough says) */
    public static String wordKey(Player p) {
        return "makeup_temper_" + band(of(p));
    }
}

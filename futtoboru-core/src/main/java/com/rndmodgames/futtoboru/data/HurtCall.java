package com.rndmodgames.futtoboru.data;

import java.util.Locale;

/**
 * MATCH-03: what becomes of a man hurt in the first half who can still stand, decided at the change of ends. No
 * substitutes in 1888: he plays on or the side plays short.
 * <ul>
 *   <li>{@link #KEEP}: he stays in his place as a passenger (worth what the injury rules say), with the most risk that
 *       his injury gets worse;</li>
 *   <li>{@link #WING}: he goes to outside-forward, where he is asked less (worth more, less risk), and the fit winger
 *       takes his place;</li>
 *   <li>{@link #SHORT}: he goes off, the side plays a man short, no further risk.</li>
 * </ul>
 * Worths and risks live in {@code engine.injuries.HurtMen} (placeholders, D30).
 */
public enum HurtCall {

    KEEP,
    WING,
    SHORT;

    /** @return the bundle key of the choice's name ({@code hurt_call_keep}) */
    public String labelKey() {
        return "hurt_call_" + name().toLowerCase(Locale.ROOT);
    }

    /** @return the bundle key of the choice's tooltip ({@code hurt_tip_keep}) */
    public String tipKey() {
        return "hurt_tip_" + name().toLowerCase(Locale.ROOT);
    }

    /** @return the choice of a saved name, null when unknown or null */
    public static HurtCall parse(String name) {
        if (name != null) {
            for (HurtCall c : values()) {
                if (c.name().equals(name)) {
                    return c;
                }
            }
        }
        return null;
    }
}

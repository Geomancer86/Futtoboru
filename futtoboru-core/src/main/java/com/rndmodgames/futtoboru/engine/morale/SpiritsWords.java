package com.rndmodgames.futtoboru.engine.morale;

import java.util.List;

import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MOR-01b: a man's spirits (0..100, {@link Spirits}) in period words. Pure data: the bands are placeholders (D30).
 * MOR-03: the eleven's mean spirits reach the instant result as a small factor ({@link Spirits#sideFactor}).
 */
public final class SpiritsWords {

    /** Bundle keys from best to worst. */
    public static final String[] KEYS = { "spirits_fine", "spirits_content", "spirits_out_of_sorts", "spirits_sulking" };
    /** Lower bound of each band but the last (placeholder, D30). */
    private static final double[] FLOORS = { 70, 45, 30 };
    /**
     * STARS-02 (D46): the four cuts of the spirits' stars: sulking one, out of sorts two, content three, fine four and
     * five (from 85, placeholder D30).
     */
    public static final double[] STAR_CUTS = { 30, 45, 70, 85 };

    private SpiritsWords() {
    }

    /** @return the bundle key of the word for these spirits */
    public static String key(double spirits) {
        for (int i = 0; i < FLOORS.length; i++) {
            if (spirits >= FLOORS[i]) {
                return KEYS[i];
            }
        }
        return KEYS[KEYS.length - 1];
    }

    public static String word(double spirits) {
        return LanguageModLoader.getValue(key(spirits));
    }

    public static String word(Player p) {
        return word(Spirits.of(p));
    }

    /** @return the man in lowest spirits (first on ties), or null for an empty list */
    public static Player lowest(List<Player> men) {
        Player best = null;
        for (Player p : men) {
            if (p != null && (best == null || Spirits.of(p) < Spirits.of(best))) {
                best = p;
            }
        }
        return best;
    }

    /** @return the man in best spirits (first on ties), or null for an empty list */
    public static Player highest(List<Player> men) {
        Player best = null;
        for (Player p : men) {
            if (p != null && (best == null || Spirits.of(p) > Spirits.of(best))) {
                best = p;
            }
        }
        return best;
    }
}

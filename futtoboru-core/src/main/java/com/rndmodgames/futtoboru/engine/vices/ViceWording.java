package com.rndmodgames.futtoboru.engine.vices;

import com.rndmodgames.futtoboru.system.GameOptions;

/**
 * VH-2a: the content setting "Vices: shown / softened". Softened swaps the drink wording of the player's letters and
 * notes for a neutral "a matter of conduct" (the bundle key of the plain wording with a {@code _soft} suffix) and
 * pauses the drink rumour letters for the player's club. It changes only what the player is told: the habits, offences,
 * rumours and answers run the same draws for every club, the AI's included (D31).
 */
public final class ViceWording {

    private ViceWording() {
    }

    /** @return true when the player chose softened wording */
    public static boolean softened() {
        return GameOptions.viceMode() == GameOptions.ViceMode.SOFTENED;
    }

    /** @return the key to print: the plain key, or its neutral {@code _soft} twin when the setting is softened */
    public static String key(String key) {
        return softened() ? key + "_soft" : key;
    }
}

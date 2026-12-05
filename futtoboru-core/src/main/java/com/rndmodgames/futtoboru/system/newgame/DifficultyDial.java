package com.rndmodgames.futtoboru.system.newgame;

import java.util.Map;

import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * DIFF-02 (docs/design/DIFFICULTY.md section 3.1): the one place a system reads a difficulty row for the player's own
 * club and man. Every reader asks {@link #value} only for the player's club or man; AI clubs and AI secretaries never
 * call it and always run the Normal numbers (D31). Normal's row values are the identity of the code's own constants, so
 * a Normal career plays exactly as before; a missing row falls back to the constant the caller passes.
 */
public final class DifficultyDial {

    public static final String PATIENCE = "committee.patience";
    public static final String TARGET = "committee.target";
    public static final String NEW_MAN = "committee.new-man";
    public static final String FAME = "fame.threshold";
    /** a Custom career's own key for the dismissal bar (the second value of {@link #PATIENCE}) */
    static final String BAR_KEY = "committee.patience.bar";

    private DifficultyDial() {
    }

    /** the row's value at the career's level (a Custom career's hand-set row first), or {@code fallback} without a row */
    public static double value(SaveGame game, String id, double fallback) {
        if (game == null) {
            return fallback;
        }
        Map<String, Double> custom = DifficultyOptions.customMods(game);
        if (custom.containsKey(id)) {
            return custom.get(id);
        }
        DifficultyMods.Row row = DifficultyMods.row(id);
        return row == null ? fallback : row.value(DifficultyOptions.level(game));
    }

    /** the row's second value (the dismissal bar of {@link #PATIENCE}: 18, 25, 30) at the career's level */
    public static double policy(SaveGame game, String id, double fallback) {
        if (game == null) {
            return fallback;
        }
        Map<String, Double> custom = DifficultyOptions.customMods(game);
        if (PATIENCE.equals(id) && custom.containsKey(BAR_KEY)) {
            return custom.get(BAR_KEY);
        }
        return DifficultyMods.policy(id, DifficultyOptions.level(game), fallback);
    }

    /** true when the row differs from Normal for this career (the why line only speaks then) */
    public static boolean changes(SaveGame game, String id) {
        DifficultyMods.Row row = DifficultyMods.row(id);
        return row != null && value(game, id, row.normal()) != row.normal();
    }

    /**
     * The why line of a row that changes an outcome for the player ("On Easy, the committee forgives more."), or "" at
     * Normal. Keys {@code diff_why_<row>_up} / {@code _down}, by the direction of the row's value.
     */
    public static String why(SaveGame game, String id) {
        DifficultyMods.Row row = DifficultyMods.row(id);
        if (row == null || !changes(game, id)) {
            return "";
        }
        String key = "diff_why_" + id.replace('.', '_').replace('-', '_')
                + (value(game, id, row.normal()) > row.normal() ? "_up" : "_down");
        return LanguageModLoader.format(key, LanguageModLoader.getValue(DifficultyOptions.level(game).labelKey()));
    }
}

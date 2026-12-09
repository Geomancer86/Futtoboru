package com.rndmodgames.futtoboru.data;

import java.util.Locale;

/**
 * XI-ROTATE: how the secretary lets the committee fill the eleven of a {@link TeamSheet}. A mode fills a <b>legal</b>
 * eleven (one keeper and the shape's places, {@code engine.team.SelectionModes}); the man he picks himself afterwards
 * stays. Every club, his and the AI's, fills by these same modes with no dice (D31). Persisted sheet state (an
 * optional field, as {@link TeamShape} and {@link ClubStyle}).
 *
 * <ul>
 *   <li>{@link #BEST_XI} the strongest man for each place by his perceived rating (the old Auto-pick);</li>
 *   <li>{@link #ROTATION} the same, but a tired man is worth less, so minutes spread and the jaded are spared;</li>
 *   <li>{@link #REST_TIRED} nobody under the fatigue cut plays unless he is needed to field eleven;</li>
 *   <li>{@link #BY_LINE} the best of each natural line fills that line of the era shape (keeper, backs, half-backs,
 *       forwards), the leftover places completed so the eleven is still legal.</li>
 * </ul>
 */
public enum SelectionMode {

    BEST_XI,
    ROTATION,
    REST_TIRED,
    BY_LINE;

    /** @return the mode of this name, or {@link #BEST_XI} when null (an old save). */
    public static SelectionMode orBest(SelectionMode mode) {
        return mode != null ? mode : BEST_XI;
    }

    /** @return the language bundle key of the mode's name ({@code team_sheet_mode_best_xi}). */
    public String labelKey() {
        return "team_sheet_mode_" + name().toLowerCase(Locale.ROOT);
    }

    /** @return the language bundle key of the mode's tooltip ({@code tip_team_sheet_mode_best_xi}). */
    public String tipKey() {
        return "tip_team_sheet_mode_" + name().toLowerCase(Locale.ROOT);
    }
}

package com.rndmodgames.futtoboru.ui;

import java.util.List;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.Tooltip;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * The one tooltip layer (U-09): VisUI {@link Tooltip} with the skin's default tooltip style, text from the language
 * files. Use {@link #tip(Actor, String)} on any widget, {@link #header(String, String)} for an abbreviated table
 * column header.
 */
public final class UiTooltips {

    /** League table columns: header label key and tooltip key, in display order (Pos, Club, P, W, D, L, GF, GA, GD, Pts). */
    public static final List<String[]> LEAGUE_COLUMNS = List.of(
            new String[] { "table_pos", "tip_pos" },
            new String[] { "table_club", null },
            new String[] { "table_played", "tip_played" },
            new String[] { "table_won", "tip_won" },
            new String[] { "table_drawn", "tip_drawn" },
            new String[] { "table_lost", "tip_lost" },
            new String[] { "table_gf", "tip_goals_for" },
            new String[] { "table_ga", "tip_goals_against" },
            new String[] { "table_gd", "tip_goal_difference" },
            new String[] { "table_pts", "tip_points" });

    /** Squad list attribute columns with an abbreviated header; tooltip key = {@code "tip_attr_" + column}. */
    public static final List<String> SQUAD_ATTRIBUTE_COLUMNS = List.of("acceleration", "speed", "strength",
            "stamina", "jumping", "passing", "longShots", "heading", "tackling", "marking", "determination",
            "positioning", "teamwork");

    /**
     * QOL-06: the glossary of period terms: the label key of a heading that shows the term, and the key of its one
     * plain sentence. {@link #term} attaches it where the heading is built.
     */
    public static final java.util.Map<String, String> GLOSSARY = java.util.Map.ofEntries(
            java.util.Map.entry("contracts_retained_list_title", "term_retained_list"),
            java.util.Map.entry("contracts_summer_short", "term_summer_pay"),
            java.util.Map.entry("finances_guarantees_received", "term_guarantee"),
            java.util.Map.entry("finances_guarantees_paid", "term_guarantee"),
            java.util.Map.entry("finances_income_subscriptions", "term_subscriptions"),
            java.util.Map.entry("match_report_heading", "term_umpire"),
            java.util.Map.entry("league_rules", "term_reelection"),
            java.util.Map.entry("agm_heading", "term_annual_meeting"),
            java.util.Map.entry("committee_title", "term_committee"),
            java.util.Map.entry("signing_kind_professional", "term_professional"),
            java.util.Map.entry("signing_kind_amateur", "term_amateur"),
            java.util.Map.entry("signing_kind_semi", "term_semi_professional"),
            java.util.Map.entry("signing_form_signing_on", "term_signing_on"),
            java.util.Map.entry("player_amateur_expenses", "term_expenses"));

    private UiTooltips() {
    }

    /** QOL-06: the glossary sentence of the heading {@code labelKey} on hover; nothing when it has none. */
    public static <T extends Actor> T term(T target, String labelKey) {
        return tip(target, GLOSSARY.get(labelKey));
    }

    /** Attaches the tooltip text of {@code tipKey} to {@code target}; a null key leaves it without one. */
    public static <T extends Actor> T tip(T target, String tipKey) {
        if (target != null && tipKey != null) {
            build(target, LanguageModLoader.getValue(tipKey));
        }
        return target;
    }

    /** Attaches {@code text} as it is (a data value such as a ground name, not a label). */
    public static <T extends Actor> T tipText(T target, String text) {
        if (target != null && text != null && !text.isBlank()) {
            build(target, text);
        }
        return target;
    }

    /** POL-27c (D31): builds the tooltip on safe text; one that cannot be laid out is left off, never thrown. */
    private static void build(Actor target, String text) {
        try {
            new Tooltip.Builder(safeText(text)).target(target).build();
        } catch (RuntimeException e) {
            Log.warn(Log.UI_MENU, "tooltip left off: " + e);
        }
    }

    /**
     * POL-27c (D31): {@code text} with typographic characters in plain forms and any character the skin's font has no
     * glyph for replaced by '?', so no glyph lookup comes back empty (a bitmap font without a missing glyph).
     */
    public static String safeText(String text) {
        if (text == null) {
            return "";
        }
        BitmapFont.BitmapFontData data = null;
        try {
            if (VisUI.isLoaded()) {
                data = VisUI.getSkin().getFont("default-font").getData();
            }
        } catch (RuntimeException e) {
            data = null;
        }
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '‘' || c == '’') {
                c = '\'';
            } else if (c == '“' || c == '”') {
                c = '"';
            } else if (c == '–' || c == '—') {
                c = '-';
            }
            if (c == '…' && (data == null || !data.hasGlyph(c))) {
                out.append("...");
            } else if (c == '\n' || data == null || data.hasGlyph(c)) {
                out.append(c);
            } else {
                out.append('?');
            }
        }
        return out.toString();
    }

    /**
     * A header label from {@code labelKey} with the tooltip {@code tipKey}; a null {@code tipKey} falls back to the
     * convention key {@code "tip_" + labelKey} when the language files have it (HELP-CTX-02).
     */
    public static VisLabel header(String labelKey, String tipKey) {
        return tip(new WrapLabel(LanguageModLoader.getValue(labelKey)), tipKey != null ? tipKey : conventionTip(labelKey));
    }

    /** HELP-CTX-02: the convention tooltip key of a column label ({@code tip_<labelKey>}), null when there is none. */
    public static String conventionTip(String labelKey) {
        String key = "tip_" + labelKey;
        return LanguageModLoader.hasValue(key) ? key : null;
    }

    /** HELP-CTX-02: replaces the tooltip of {@code target} with {@code tipKey}'s text (a state that changes). */
    public static <T extends Actor> T retip(T target, String tipKey) {
        if (target != null) {
            Tooltip.removeTooltip(target);
            tip(target, tipKey);
        }
        return target;
    }

    /**
     * HELP-CTX-02: a button's tooltip says why it is greyed and what to do ({@code offKey}) while it is disabled, and
     * what it does ({@code onKey}, may be null) while it is not. Call again when the state changes.
     */
    public static <T extends com.kotcrab.vis.ui.widget.VisTextButton> T whyOff(T button, String offKey, String onKey) {
        return retip(button, button.isDisabled() ? offKey : onKey);
    }
}

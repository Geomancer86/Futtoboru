package com.rndmodgames.futtoboru.ui;

import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.kotcrab.vis.ui.widget.Tooltip;
import com.kotcrab.vis.ui.widget.VisLabel;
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
            new Tooltip.Builder(LanguageModLoader.getValue(tipKey)).target(target).build();
        }
        return target;
    }

    /** Attaches {@code text} as it is (a data value such as a ground name, not a label). */
    public static <T extends Actor> T tipText(T target, String text) {
        if (target != null && text != null && !text.isBlank()) {
            new Tooltip.Builder(text).target(target).build();
        }
        return target;
    }

    /** A header label from {@code labelKey} with the tooltip {@code tipKey} (may be null). */
    public static VisLabel header(String labelKey, String tipKey) {
        return tip(new WrapLabel(LanguageModLoader.getValue(labelKey)), tipKey);
    }
}

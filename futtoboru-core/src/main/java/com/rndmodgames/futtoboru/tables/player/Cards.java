package com.rndmodgames.futtoboru.tables.player;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * U-20: the pieces the squad, player, contracts, recruitment, training and personal screens are laid out with: a card
 * (the old dark "button" box, which the in-game dress turns into the theme's thin rimmed box), a section title with a
 * hairline under it, and label: value rows with the label dim. A card holds one column; put a grid inside it as its own
 * table (the dress bands and right-aligns a grid only when the grid has no background of its own).
 */
public final class Cards {

    private Cards() {
    }

    /** an empty card, top-left aligned, padded */
    public static VisTable card() {
        VisTable card = new VisTable(true);
        card.setBackground("button");
        card.pad(UiTheme.space("sm"));
        card.top().left();
        return card;
    }

    /** a card with a title from the bundle key and a hairline under it */
    public static VisTable card(String titleKey) {
        VisTable card = card();
        title(card, titleKey);
        return card;
    }

    /** {@code content} in a card */
    public static VisTable wrap(Actor content) {
        VisTable card = card();
        card.add(content).left().top().growX();
        return card;
    }

    /** a section title (subheading, in the heading colour) and a hairline, each on its own row of {@code table} */
    public static void title(VisTable table, String titleKey) {
        table.add(titleLabel(LanguageModLoader.getValue(titleKey))).left().growX();
        table.row();
        table.addSeparator().padBottom(UiTheme.space("xs"));
        table.row();
    }

    /** HELP-CTX-03: a section title label from bundle key {@code titleKey}, with the tip {@code tip_<titleKey>} when there is one */
    public static VisLabel titleLabelKey(String titleKey) {
        return com.rndmodgames.futtoboru.ui.UiTooltips.tip(titleLabel(LanguageModLoader.getValue(titleKey)),
                com.rndmodgames.futtoboru.ui.UiTooltips.conventionTip(titleKey));
    }

    /** a section title label (no hairline): for a title row inside a table of several columns */
    public static VisLabel titleLabel(String text) {
        VisLabel title = new WrapLabel(text);
        title.setFontScale(UiTheme.fontScale("subheading"));
        title.setColor(UiTheme.color("text.heading"));
        return title;
    }

    /** a dim label: the "label" of a label: value row */
    public static VisLabel dim(String text) {
        VisLabel label = new WrapLabel(text);
        label.setColor(UiTheme.color("text.secondary"));
        return label;
    }

    /** a body paragraph: wrapped, left-aligned, dim, in {@code width} */
    public static Cell<VisLabel> paragraph(VisTable table, String text, float width) {
        VisLabel label = dim(text);
        label.setWrap(true);
        label.setAlignment(Align.left);
        return table.add(label).left().width(width);
    }

    /** a label: value row of {@code table} (two columns): the dim label in the label column, the value left */
    public static void pair(VisTable table, String label, Actor value) {
        VisLabel key = dim(label);
        key.setWrap(true); // POL-23b: "Wage you may agree alone (a week)" wraps when the card squeezes its column
        table.add(key).left().minWidth(UiTheme.size("col.label")); // UX-SWEEP: a longer label widens the column, never clipped
        table.add(value).left();
        table.row();
    }

    /** UXP-03: a label: value row whose label carries the tooltip {@code tipKey} (a null key: none, as {@link #pair(VisTable, String, Actor)}) */
    public static void pair(VisTable table, String label, Actor value, String tipKey) {
        VisLabel key = dim(label);
        key.setWrap(true);
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(key, tipKey);
        table.add(key).left().minWidth(UiTheme.size("col.label"));
        table.add(value).left();
        table.row();
    }

    /** "+1.5" for "[+1.5]", "-2.0" for "[-2.0]", nothing for "[=]" (no change) or no data */
    public static String change(String display) {
        String t = display == null ? "" : display.trim();
        if (t.startsWith("[") && t.endsWith("]")) {
            t = t.substring(1, t.length() - 1).trim();
        }
        return "=".equals(t) || "No historical data".equals(t) ? "" : t;
    }

    /**
     * STARS-01 (D46): a change as shown: with "Show figures" on as it is ("[+1.5]"), off only its sign ("+", "-",
     * nothing when it did not move), as the amount would tell the hidden number.
     */
    public static String changeShown(String display, boolean figures) {
        if (figures) {
            return display;
        }
        String t = change(display);
        return t.startsWith("+") ? "+" : t.startsWith("-") ? "-" : "";
    }

    /**
     * FUT-03 IQ-04: Football sense does not train, it grows with games played: a rise reads "learning the game"
     * (the figure rides along with "Show figures" on); every other change and attribute is as shown.
     */
    public static String footballIqChange(String attributeKey, String shown) {
        if (!"Football IQ".equals(attributeKey) || shown == null || !shown.startsWith("+")) {
            return shown;
        }
        String word = com.rndmodgames.localization.LanguageModLoader.getValue("attr_change_learning");
        return "+".equals(shown) ? word : word + " " + shown;
    }

    /** a change of an attribute: small, green when up, red when down, empty when it did not move */
    public static VisLabel changeLabel(String display) {
        String text = change(display);
        VisLabel label = new WrapLabel(text);
        label.setFontScale(UiTheme.fontScale("small"));
        // U-12: the font has no arrows; the sign and the colour say it
        if (text.startsWith("+")) {
            label.setColor(UiTheme.color("trend.up"));
        } else if (text.startsWith("-")) {
            label.setColor(UiTheme.color("trend.down"));
        }
        return label;
    }
}

package com.rndmodgames.futtoboru.tables.club;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.screens.MenuScreen;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;

/**
 * U-20 lane D: the small building blocks of the club, finances, history and job screens: a card (VisUI's "button"
 * box, which the in-game walker turns into the theme's thin rimmed box), a framed picture, headings in the heading
 * font and colour, aligned label/value fact rows with the label dim, wrapped prose at a readable width, and the club
 * badge of the shell skin.
 */
public final class Cards {

    private Cards() {
    }

    /** the box of a card: VisUI's "button" box (the walker dresses it as the theme's thin rimmed box) */
    public static Drawable box() {
        return VisUI.getSkin().getDrawable("button");
    }

    /** a card: the rimmed box, padded, its content top-left */
    public static VisTable card() {
        VisTable card = new VisTable(true);
        card.setBackground(box());
        card.pad(UiTheme.space("md"));
        card.top().left();
        return card;
    }

    /** {@code actor} in a thin rim (a ground picture) */
    public static VisTable framed(Actor actor) {
        VisTable frame = new VisTable();
        frame.setBackground(box());
        frame.pad(UiTheme.space("xxs"));
        frame.add(actor);
        return frame;
    }

    /** a heading in the role's font ({@code title}, {@code heading}, {@code subheading}) and the heading colour */
    public static VisLabel heading(String text, String role) {
        VisLabel label = new WrapLabel(text);
        label.setFontScale(UiTheme.fontScale(role));
        label.setColor(UiTheme.color("text.heading"));
        return label;
    }

    /** a label in a colour token */
    public static VisLabel tinted(String text, String colorToken) {
        VisLabel label = new WrapLabel(text);
        label.setColor(UiTheme.color(colorToken));
        return label;
    }

    /** a column header: the small font, dim */
    public static VisLabel header(String text) {
        VisLabel label = new WrapLabel(text, UiTheme.style("label.small"));
        label.setColor(UiTheme.color("text.secondary"));
        return label;
    }

    /** prose wrapped at {@code text.wrap} (about 70 characters a line), left-aligned */
    public static VisLabel prose(String text, String colorToken) {
        VisLabel label = new WrapLabel(text);
        label.setWrap(true);
        label.setColor(UiTheme.color(colorToken));
        return label;
    }

    /** a fact row: the label dim in a fixed column, the value left beside it */
    public static VisLabel fact(Table table, String label, String value) {
        return fact(table, label, value, null);
    }

    /** a fact row whose value is in {@code valueToken} (null: the plain text colour) */
    public static VisLabel fact(Table table, String label, String value, String valueToken) {
        VisLabel k = new WrapLabel(label);
        k.setColor(UiTheme.color("text.secondary"));
        k.setWrap(true); // FIX-UXWALK: a long key ("Clubs that dismissed you") wraps when the card squeezes its column
        table.add(k).left().top().minWidth(UiTheme.size("col.label")).padRight(UiTheme.space("sm"));
        VisLabel v = new WrapLabel(value == null ? "" : value);
        v.setWrap(true); // POL-23b: a long value ("League gate raised to 5s: the last gate ...") wraps, never widens the card
        if (valueToken != null) {
            v.setColor(UiTheme.color(valueToken));
        }
        table.add(v).left().growX(); // UXP-05: the value fills its card's width (the text stays left)
        table.row();
        return v;
    }

    /** a fact row whose value is an actor (a link) */
    public static void fact(Table table, String label, Actor value) {
        VisLabel k = new WrapLabel(label);
        k.setColor(UiTheme.color("text.secondary"));
        k.setWrap(true); // FIX-UXWALK: a long key ("Clubs that dismissed you") wraps when the card squeezes its column
        table.add(k).left().top().minWidth(UiTheme.size("col.label")).padRight(UiTheme.space("sm"));
        table.add(value).left().expandX();
        table.row();
    }

    /** UXP-03: a fact row whose label carries the tooltip {@code tipKey} (a null key: none) */
    public static VisLabel fact(Table table, String label, String value, String valueToken, String tipKey) {
        VisLabel v = fact(table, label, value, valueToken);
        tipLast(table, tipKey);
        return v;
    }

    /** UXP-03: a fact row whose value is an actor and whose label carries the tooltip {@code tipKey} */
    public static void fact(Table table, String label, Actor value, String tipKey) {
        fact(table, label, value);
        tipLast(table, tipKey);
    }

    /** the label of the row just added (the cell before the value) gets the tip */
    private static void tipLast(Table table, String tipKey) {
        com.badlogic.gdx.utils.Array<com.badlogic.gdx.scenes.scene2d.ui.Cell> cells = table.getCells();
        if (tipKey != null && cells.size >= 2) {
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(cells.get(cells.size - 2).getActor(), tipKey);
        }
    }

    /** a section title inside a card: the subheading font in the heading colour, a little air above */
    public static void section(Table table, String title, int colspan) {
        section(table, title, colspan, null);
    }

    /** HELP-CTX-03: a section whose title is bundle key {@code titleKey}: it carries the tip {@code tip_<titleKey>} when there is one */
    public static void sectionKey(Table table, String titleKey, int colspan) {
        section(table, LanguageModLoader.getValue(titleKey), colspan,
                com.rndmodgames.futtoboru.ui.UiTooltips.conventionTip(titleKey));
    }

    private static void section(Table table, String title, int colspan, String tipKey) {
        String text = title.endsWith(":") ? title.substring(0, title.length() - 1) : title;
        table.add(com.rndmodgames.futtoboru.ui.UiTooltips.tip(heading(text, "subheading"), tipKey)).colspan(colspan).left()
                .padTop(UiTheme.space("xs")).padBottom(UiTheme.space("xxs"));
        table.row();
    }

    /**
     * The club's badge (its initials on the shell skin's round badge) {@code size} across, or null when there is no
     * shell skin to draw it with (a run without GL).
     */
    public static Table badge(String clubName, float size) {
        ShellSkin skin = null;
        try {
            skin = ShellSkin.acquire();
            return skin.badge(MenuScreen.initials(clubName), skin.headingStyle, size);
        } catch (RuntimeException | LinkageError e) {
            return null;
        } finally {
            if (skin != null) {
                ShellSkin.release(skin);
            }
        }
    }
}

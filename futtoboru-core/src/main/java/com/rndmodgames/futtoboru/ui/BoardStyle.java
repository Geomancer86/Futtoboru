package com.rndmodgames.futtoboru.ui;

import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;

/**
 * TB-R3: the look of the tactics board's panels: a rounded card on the muted surface, and labels in the three board
 * type roles (title, body, small) and the board's ink colours. Used by the board's panels only.
 */
public final class BoardStyle {

    private BoardStyle() {
    }

    /** the rounded card of every board panel */
    public static Drawable card() {
        return CompetitionUi.card(UiTheme.color("board.surface"), UiTheme.color("board.line"), true);
    }

    /** a label of a board type role ("board.title", "board.body", "board.small") in an ink token ("board.ink.2") */
    public static VisLabel label(String text, String role, String ink) {
        VisLabel l = new WrapLabel(text == null ? "" : text);
        l.setFontScale(UiTheme.fontScale(role));
        l.setColor(UiTheme.color(ink));
        return l;
    }
}

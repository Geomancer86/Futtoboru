package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;

/**
 * UXP-13: a choice inside a letter, a button with its one-line consequence under it, so the secretary sees what the
 * press does before he makes it.
 */
public final class LetterNotes {

    /** name prefix of the consequence line under a button: this + the button's name */
    public static final String NOTE_PREFIX = "letter-note-";

    private LetterNotes() {
    }

    /** the same, at the letter's own reading width */
    public static VisTable choice(Button button, String consequence) {
        return choice(button, consequence, UiTheme.size("text.wrap"));
    }

    /** the button over its consequence line (small, soft ink, wrapped to {@code width}) */
    public static VisTable choice(Button button, String consequence, float width) {
        VisTable t = new VisTable();
        t.left();
        t.add(button).left().row();
        VisLabel note = new WrapLabel(consequence);
        note.setName(NOTE_PREFIX + button.getName());
        note.setWrap(true);
        note.setFontScale(UiTheme.fontScale("small"));
        note.setColor(UiTheme.color("text.secondary"));
        t.add(note).left().width(width).minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("xxs")).row();
        return t;
    }
}

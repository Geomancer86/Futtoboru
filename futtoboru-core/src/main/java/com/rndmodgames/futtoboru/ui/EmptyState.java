package com.rndmodgames.futtoboru.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.tables.club.Cards;

/**
 * QOL2-U6: what a list shows when it has nothing to list: a title (what is empty), one line of why (and what to do),
 * and optionally one action button. One widget for every list, so none shows a bare line centred in a box that does
 * not match its screen. Top-left aligned like the page it sits in; the line wraps at {@code text.wrap}.
 */
public class EmptyState extends VisTable {

    /** name of the widget, and of its button, for the tests */
    public static final String NAME = "empty-state";
    public static final String ACTION_NAME = "empty-state-action";

    /**
     * @param title  what is empty ("No job offers")
     * @param why    one line: why it is empty, or what fills it (may be null)
     * @param action the button text, null for none
     * @param onPick what the button does (ignored without a button)
     */
    public EmptyState(String title, String why, String action, Runnable onPick) {
        super(false);
        setName(NAME);
        top().left();
        defaults().left();
        add(Cards.heading(title, "subheading")).left().row();
        if (why != null && !why.isBlank()) {
            add(Cards.prose(why, "text.secondary")).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest())
                    .padTop(UiTheme.space("xs")).row();
        }
        if (action != null && onPick != null) {
            VisTextButton button = new VisTextButton(action, UiTheme.style("button.primary"));
            button.setName(ACTION_NAME);
            button.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    onPick.run();
                }
            });
            add(button).left().padTop(UiTheme.space("sm")).row();
        }
    }

    /** puts {@code state} as the one cell of a list table: top-left, never centred in the box */
    public static void into(VisTable list, EmptyState state) {
        list.top().left();
        list.row();
        list.add(state).top().left().pad(UiTheme.space("sm"));
    }
}

package com.rndmodgames.futtoboru.ui.shell;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.ButtonGroup;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;

/**
 * U-20d: one of a few options, as buttons side by side: a segmented control (2 to 5 values of a setting) or a tab
 * bar. Made by {@link ShellSkin#segmented} and {@link ShellSkin#tabs}. Exactly one option is checked; a press on
 * another tells the listener its index, {@link #select} does not.
 */
public final class ShellChoice extends Table {

    private final List<TextButton> buttons = new ArrayList<>();
    private final ButtonGroup<TextButton> group = new ButtonGroup<>();
    private IntConsumer onPick;

    ShellChoice() {
        group.setMinCheckCount(1);
        group.setMaxCheckCount(1);
        group.setUncheckLast(true);
    }

    /** adds the button of the next option (the caller placed it in a cell) */
    void addOption(final TextButton button) {
        final int index = buttons.size();
        buttons.add(button);
        button.setProgrammaticChangeEvents(false);
        group.add(button);
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (button.isChecked() && onPick != null) {
                    onPick.accept(index);
                }
            }
        });
    }

    void onPick(IntConsumer listener) {
        this.onPick = listener;
    }

    /** @return the index of the checked option, -1 for none */
    public int selected() {
        return group.getCheckedIndex();
    }

    /** checks an option without telling the listener (an index outside the options is ignored) */
    public void select(int index) {
        if (index >= 0 && index < buttons.size()) {
            buttons.get(index).setChecked(true);
        }
    }

    public int size() {
        return buttons.size();
    }

    public TextButton button(int index) {
        return buttons.get(index);
    }

    /** a new label for an option (the Auto entry that shows the scale it picks now) */
    public void setText(int index, String text) {
        buttons.get(index).setText(text);
    }

    public void setDisabled(boolean disabled) {
        for (TextButton button : buttons) {
            button.setDisabled(disabled);
        }
    }
}

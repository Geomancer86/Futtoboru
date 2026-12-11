package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.committee.PresidentChoice;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/** ASM-08c: the two buttons under a new comision's letter to its own president (Stay / Hand the side over). */
public final class PresidentChoiceLetterActions {

    public static final String TABLE_NAME = "president-choice-actions";
    /** a button is named this + {@code stay} or {@code hand} */
    public static final String BUTTON_NAME = "president-choice-";
    public static final String DONE_NAME = "president-choice-done";

    private PresidentChoiceLetterActions() {
    }

    /** @return the actions of this letter, or null when it is not such a letter of this save */
    public static VisTable of(SaveGame game, Message letter, Runnable refresh) {
        if (game == null || letter == null || PresidentChoice.clubOf(game, letter) == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        if (!PresidentChoice.canAnswer(game, letter)) {
            Boolean answer = PresidentChoice.answerOf(letter);
            VisLabel done = new WrapLabel(LanguageModLoader.getValue(answer == null ? "comision_president_closed"
                    : answer ? "comision_president_done_hand" : "comision_president_done_stay"));
            done.setName(DONE_NAME);
            done.setColor(UiTheme.color("text.secondary"));
            t.add(done).left();
            return t;
        }
        float half = UiTheme.size("text.wrap") / 2f;
        t.add(LetterNotes.choice(button(game, false, "comision_president_stay", letter, refresh),
                LanguageModLoader.getValue("comision_president_done_stay"), half)).left().top();
        t.add(LetterNotes.choice(button(game, true, "comision_president_hand", letter, refresh),
                LanguageModLoader.getValue("comision_president_done_hand"), half)).left().top();
        return t;
    }

    private static VisTextButton button(SaveGame game, boolean hand, String key, Message letter, Runnable refresh) {
        VisTextButton b = new VisTextButton(LanguageModLoader.getValue(key));
        b.setName(BUTTON_NAME + (hand ? "hand" : "stay"));
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (PresidentChoice.answer(game, letter, hand)) {
                    letter.setIsRead(true);
                }
                if (refresh != null) {
                    refresh.run();
                }
            }
        });
        return b;
    }
}

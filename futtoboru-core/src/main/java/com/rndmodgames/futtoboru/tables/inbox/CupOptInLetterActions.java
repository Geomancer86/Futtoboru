package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.cup.CupOptIn;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * START65-12: the two buttons under a cup's opt-in letter (Enter / Decline), or the answer once given.
 */
public final class CupOptInLetterActions {

    public static final String TABLE_NAME = "cup-optin-actions";
    /** a button is named this + {@code enter} or {@code decline} */
    public static final String BUTTON_NAME = "cup-optin-";
    public static final String DONE_NAME = "cup-optin-done";

    private CupOptInLetterActions() {
    }

    /** @return the actions of this letter, or null when it is not a cup opt-in letter of this save */
    public static VisTable of(SaveGame game, Message letter, Runnable refresh) {
        if (game == null || letter == null || CupOptIn.editionOf(game, letter) == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        if (!CupOptIn.canAnswer(game, letter)) {
            Boolean answer = CupOptIn.answerOf(letter);
            String key = answer == null ? "cup_optin_answer_closed"
                    : answer ? "cup_optin_answer_entered" : "cup_optin_answer_declined";
            VisLabel done = new WrapLabel(LanguageModLoader.format(key,
                    game.getCurrentClub() != null ? game.getCurrentClub().getName() : ""));
            done.setName(DONE_NAME);
            done.setColor(UiTheme.color("text.secondary"));
            t.add(done).left();
            return t;
        }
        t.add(LetterNotes.choice(button(game, true, "cup_optin_enter", letter, refresh),
                LanguageModLoader.getValue("uxp15_cup_enter"), UiTheme.size("text.wrap") / 2f)).top();
        t.add(LetterNotes.choice(button(game, false, "cup_optin_decline", letter, refresh),
                LanguageModLoader.getValue("uxp15_cup_decline"), UiTheme.size("text.wrap") / 2f)).top();
        return t;
    }

    private static VisTextButton button(SaveGame game, boolean enter, String key, Message letter, Runnable refresh) {
        VisTextButton b = new VisTextButton(LanguageModLoader.getValue(key));
        b.setName(BUTTON_NAME + (enter ? "enter" : "decline"));
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (CupOptIn.answer(game, letter, enter)) {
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

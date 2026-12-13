package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.cup.CharityCups;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CHARITY-01: the two buttons under a charity cup's invitation (Accept / Decline), or the answer once given. A refusal
 * costs a little local goodwill (the committee's cause is told on the supporters' page).
 */
public final class CharityLetterActions {

    public static final String TABLE_NAME = "charity-actions";
    /** a button is named this + {@code accept} or {@code decline} */
    public static final String BUTTON_NAME = "charity-";
    public static final String DONE_NAME = "charity-done";
    /** DEPTH-TICKETS: the expected-gate line (tests find it by name). */
    public static final String EXPECTED_NAME = "charity-expected";

    private CharityLetterActions() {
    }

    /** @return the actions of this letter, or null when it is not a charity invitation of the manager's club */
    public static VisTable of(SaveGame game, Message letter, Runnable refresh) {
        if (game == null || letter == null || CharityCups.ofLetter(game, letter) == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        // DEPTH-TICKETS: the expected gate of a home tie and the charity's share, before and after accepting
        Boolean given = CharityCups.answerOf(game, letter);
        String expected = Boolean.FALSE.equals(given) ? null
                : CharityCups.expectedLine(game, DatabaseLoader.getInstance().getGameData(), letter);
        if (expected != null) {
            VisLabel e = new WrapLabel(expected);
            e.setName(EXPECTED_NAME);
            e.setWrap(true);
            e.setColor(UiTheme.color("text.secondary"));
            t.add(e).left().growX().colspan(2).row();
        }
        if (!CharityCups.canAnswer(game, letter)) {
            Boolean answer = CharityCups.answerOf(game, letter);
            String key = answer == null ? "charity_answer_closed"
                    : answer ? "charity_answer_accepted" : "charity_answer_declined";
            VisLabel done = new WrapLabel(LanguageModLoader.getValue(key));
            done.setName(DONE_NAME);
            done.setColor(UiTheme.color("text.secondary"));
            t.add(done).left();
            return t;
        }
        t.add(LetterNotes.choice(button(game, true, "charity_accept", letter, refresh),
                LanguageModLoader.getValue("uxp15_charity_accept"), UiTheme.size("text.wrap") / 2f)).top();
        t.add(LetterNotes.choice(button(game, false, "charity_decline", letter, refresh),
                LanguageModLoader.getValue("uxp15_charity_decline"), UiTheme.size("text.wrap") / 2f)).top();
        return t;
    }

    private static VisTextButton button(SaveGame game, boolean accept, String key, Message letter, Runnable refresh) {
        VisTextButton b = new VisTextButton(LanguageModLoader.getValue(key));
        b.setName(BUTTON_NAME + (accept ? "accept" : "decline"));
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (CharityCups.answer(game, DatabaseLoader.getInstance().getGameData(), letter, accept)) {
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

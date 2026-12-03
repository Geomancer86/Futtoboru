package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.season.ReElectionManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ALL-01d: the two buttons under "Apply to the League?" (Apply / Not this year) and under a League loser's result
 * letter that offers the Alliance (Seek a place / Not this year), or the answer once given.
 */
public final class ApplicationLetterActions {

    public static final String TABLE_NAME = "application-actions";
    /** a button is named this + the answer ({@code apply}, {@code decline}) */
    public static final String BUTTON_NAME = "application-";
    public static final String DONE_NAME = "application-done";

    private ApplicationLetterActions() {
    }

    /** @return the actions of this letter, or null when it asks nothing of the secretary */
    public static VisTable of(SaveGame game, Message letter, Runnable refresh) {
        if (game == null || letter == null) {
            return null;
        }
        ReElection vote = ReElectionManager.voteOfLetter(game, letter);
        if (vote == null) {
            return null;
        }
        boolean seek = ReElectionManager.MSG_RESULT.equals(letter.getMessageType());
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        if (!ReElectionManager.canAnswer(game, letter)) {
            String a = vote.getOwnAnswer();
            String key = ReElection.APPLY.equals(a) ? (seek ? "reelection_answer_seek" : "reelection_answer_apply")
                    : ReElection.DECLINE.equals(a) ? "reelection_answer_decline" : "reelection_answer_closed";
            VisLabel done = new VisLabel(LanguageModLoader.getValue(key));
            done.setName(DONE_NAME);
            done.setColor(UiTheme.color("text.secondary"));
            t.add(done).left();
            return t;
        }
        t.add(button(game, ReElection.APPLY, seek ? "reelection_seek_place" : "reelection_apply", letter, refresh));
        t.add(button(game, ReElection.DECLINE, "reelection_not_this_year", letter, refresh));
        return t;
    }

    private static VisTextButton button(SaveGame game, String answer, String key, Message letter, Runnable refresh) {
        VisTextButton b = new VisTextButton(LanguageModLoader.getValue(key));
        b.setName(BUTTON_NAME + answer);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (ReElectionManager.answer(game, letter, answer)) {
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

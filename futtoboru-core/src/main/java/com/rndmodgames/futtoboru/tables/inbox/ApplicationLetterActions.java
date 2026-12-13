package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.ui.WrapLabel;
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
 * letter that offers the Alliance (Seek a place / Not this year), or the answer once given. LG-1892b: at a meeting
 * that forms a Second Division, three: First, else Second (recommended) / First only / Not this year.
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
            boolean two = vote.hasSecondBallot() && !seek;
            String key = ReElection.APPLY.equals(a)
                    ? (seek ? "reelection_answer_seek" : two ? "reelection_answer_first_else_second" : "reelection_answer_apply")
                    : ReElection.FIRST_ONLY.equals(a) ? "reelection_answer_first_only"
                    : ReElection.DECLINE.equals(a) ? "reelection_answer_decline" : "reelection_answer_closed";
            VisLabel done = new WrapLabel(LanguageModLoader.getValue(key));
            done.setName(DONE_NAME);
            done.setColor(UiTheme.color("text.secondary"));
            t.add(done).left();
            return t;
        }
        if (vote.hasSecondBallot() && !seek) { // LG-1892b: the form's Second Division clause, three answers
            t.add(noted(button(game, ReElection.APPLY, "reelection_apply_first_else_second", letter, refresh), ReElection.APPLY, seek, true)).top();
            t.add(noted(button(game, ReElection.FIRST_ONLY, "reelection_apply_first_only", letter, refresh), ReElection.FIRST_ONLY, seek, true)).top();
        } else {
            t.add(noted(button(game, ReElection.APPLY, seek ? "reelection_seek_place" : "reelection_apply", letter, refresh), ReElection.APPLY, seek, false)).top();
        }
        t.add(noted(button(game, ReElection.DECLINE, "reelection_not_this_year", letter, refresh), ReElection.DECLINE, seek, false)).top();
        return t;
    }

    /** UXP-13: the button with the one line of what it does */
    private static VisTable noted(VisTextButton button, String answer, boolean seek, boolean two) {
        String key = ReElection.DECLINE.equals(answer) ? "reelection_note_decline"
                : ReElection.FIRST_ONLY.equals(answer) ? "reelection_note_first_only"
                : two ? "reelection_note_first_else_second" : seek ? "reelection_note_seek" : "reelection_note_apply";
        return LetterNotes.choice(button, LanguageModLoader.getValue(key), UiTheme.size("text.wrap.narrow") / 2f);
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

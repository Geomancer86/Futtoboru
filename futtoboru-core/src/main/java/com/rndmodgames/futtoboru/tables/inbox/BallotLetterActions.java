package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.season.ReElectionBallot;
import com.rndmodgames.futtoboru.engine.season.ReElectionManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ER66-07: the buttons under a voting member's ballot letter before the League's annual meeting: one per club that
 * stands (the re-applying clubs and the applicants), and "Leave it to the committee". Three to a row so the letter
 * fits 960 wide. After the answer the letter says what was done.
 */
public final class BallotLetterActions {

    public static final String TABLE_NAME = "ballot-actions";
    /** a button is named this + the club id, or this + {@code committee} */
    public static final String BUTTON_NAME = "ballot-";
    public static final String DONE_NAME = "ballot-done";
    static final int PER_ROW = 3;

    private BallotLetterActions() {
    }

    /** @return the actions of this letter, or null when it is not a ballot letter */
    public static VisTable of(SaveGame game, Message letter, Runnable refresh) {
        if (game == null || letter == null || !ReElectionManager.MSG_BALLOT.equals(letter.getMessageType())) {
            return null;
        }
        ReElection vote = ReElectionBallot.voteOfLetter(game, letter);
        if (vote == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        if (!ReElectionBallot.canAnswer(game, letter)) {
            Club backed = vote.getOwnBackedId() != null ? game.getClubById(vote.getOwnBackedId()) : null;
            VisLabel done = new WrapLabel(backed != null
                    ? LanguageModLoader.format("reelection_ballot_done_backed", backed.getName())
                    : LanguageModLoader.getValue("reelection_ballot_done_committee"));
            done.setName(DONE_NAME);
            done.setColor(UiTheme.color("text.secondary"));
            t.add(done).left().growX();
            return t;
        }
        int n = 0;
        for (Long id : vote.candidates()) {
            Club c = game.getClubById(id);
            if (c == null) {
                continue;
            }
            // UXP-15b: the choices stack, each with what the paper will say
            t.add(LetterNotes.choice(button(game, letter, id,
                    LanguageModLoader.format("reelection_ballot_back", c.getName()), refresh),
                    LanguageModLoader.format("reelection_ballot_done_backed", c.getName()))).left().row();
            n++;
        }
        t.add(LetterNotes.choice(button(game, letter, null, LanguageModLoader.getValue("reelection_ballot_committee"),
                refresh), LanguageModLoader.getValue("reelection_ballot_done_committee"))).left().row();
        VisLabel why = new WrapLabel(LanguageModLoader.getValue("reelection_ballot_why"));
        why.setColor(UiTheme.color("text.secondary"));
        t.add(why).left().growX().colspan(PER_ROW);
        return t;
    }

    private static VisTextButton button(SaveGame game, Message letter, Long clubId, String label, Runnable refresh) {
        VisTextButton b = new VisTextButton(label);
        b.setName(BUTTON_NAME + (clubId != null ? clubId.toString() : "committee"));
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (ReElectionBallot.answer(game, letter, clubId)) {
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

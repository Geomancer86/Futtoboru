package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.era.Committee;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GB-2: under the League's invitation, Stand / Decline; under a committee question, one button per answer with what
 * it moves (Safety, Spectacle, Solvency, Fairness, Standing) as the why line. Once answered, the answer in words.
 */
public final class CommitteeLetterActions {

    public static final String TABLE_NAME = "committee-actions";
    /** the invitation's buttons: this + {@code stand} / {@code decline} */
    public static final String INVITE_NAME = "committee-invite-";
    /** a question's buttons: this + the answer id */
    public static final String ANSWER_NAME = "committee-answer-";
    public static final String DONE_NAME = "committee-done";

    private CommitteeLetterActions() {
    }

    /** @return the actions of this letter, or null when it is not a committee letter */
    public static VisTable of(SaveGame game, Message letter, Runnable refresh) {
        Integer year = Committee.inviteYear(letter);
        if (game == null || letter == null) {
            return null;
        }
        if (year != null) {
            return invite(game, letter, year, refresh);
        }
        Committee.Asked asked = Committee.ofLetter(game, letter);
        return asked == null ? null : question(game, letter, asked, refresh);
    }

    private static VisTable invite(SaveGame game, Message letter, int year, Runnable refresh) {
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        if (Committee.answeredInvite(game, year)) {
            done(t, LanguageModLoader.getValue(Committee.standing(game, year) ? "committee_invite_stood"
                    : "committee_invite_declined"));
            return t;
        }
        for (boolean yes : new boolean[] { true, false }) {
            String label = yes ? LanguageModLoader.getValue("committee_stand")
                    : LanguageModLoader.getValue("committee_decline");
            VisTextButton b = new VisTextButton(label);
            b.setName(INVITE_NAME + (yes ? "stand" : "decline"));
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (Committee.stand(game, year, yes)) {
                        letter.setIsRead(true);
                    }
                    if (refresh != null) {
                        refresh.run();
                    }
                }
            });
            t.add(b).left();
        }
        return t;
    }

    private static VisTable question(SaveGame game, Message letter, Committee.Asked asked, Runnable refresh) {
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        String qid = asked.question().id();
        String given = Committee.answer(game, asked.season(), qid);
        if (given != null) {
            String answerKey = "committee_q_" + qid + "_" + given;
            done(t, LanguageModLoader.format("committee_answered", LanguageModLoader.getValue(answerKey)));
            return t;
        }
        if (!Committee.seated(game)) {
            done(t, LanguageModLoader.getValue("committee_not_seated"));
            return t;
        }
        float w = UiTheme.size("col.wide") * 2;
        for (Committee.Option o : asked.question().options()) {
            VisTable row = new VisTable(true);
            VisTextButton b = new VisTextButton(LanguageModLoader.getValue(o.labelKey(qid)));
            b.setName(ANSWER_NAME + o.id());
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (Committee.answer(game, asked.season(), qid, o.id())) {
                        letter.setIsRead(true);
                    }
                    if (refresh != null) {
                        refresh.run();
                    }
                }
            });
            row.add(b).left().row();
            VisLabel why = Cards.dim(Committee.movesText(o));
            why.setWrap(true);
            row.add(why).left().width(w).row();
            t.add(row).left().row();
        }
        return t;
    }

    private static void done(VisTable t, String text) {
        VisLabel l = new WrapLabel(text);
        l.setName(DONE_NAME);
        l.setColor(UiTheme.color("text.secondary"));
        t.add(l).left();
    }
}

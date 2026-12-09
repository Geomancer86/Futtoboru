package com.rndmodgames.futtoboru.tables.inbox;

import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.era.Committee;
import com.rndmodgames.futtoboru.engine.era.Council;
import com.rndmodgames.futtoboru.engine.era.ExecSeat;
import com.rndmodgames.futtoboru.engine.era.Meetings;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.engine.era.Seat;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GB-2 and GB-3 (the FA council, the same actions with the council's words): under the League's invitation, Stand / Decline; under a committee question, one button per answer with what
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

    /** GB-2 and GB-3: the seats whose letters carry these actions. */
    static final List<Seat> SEATS = List.of(Committee.LEAGUE, Council.FA);

    /** @return the actions of this letter, or null when it is not a committee or council letter */
    public static VisTable of(SaveGame game, Message letter, Runnable refresh) {
        if (game == null || letter == null) {
            return null;
        }
        for (Seat seat : SEATS) {
            if (!seat.owns(letter)) {
                continue;
            }
            Integer year = seat.inviteYear(letter);
            if (year != null) {
                return invite(seat, game, letter, year, refresh);
            }
            Committee.Asked asked = seat.ofLetter(game, letter);
            return asked == null ? null : question(seat, game, letter, asked, refresh);
        }
        return exec(game, letter, refresh);
    }

    /** ASM-09: an executive seat's letters: the invitation's Stand / Decline (a refusal says why), then the questions. */
    private static VisTable exec(SaveGame game, Message letter, Runnable refresh) {
        LivingHistoryData data = Meetings.data();
        if (!ExecSeat.owns(letter) || data == null) {
            return null;
        }
        if (ExecSeat.MSG_QUESTION.equals(letter.getMessageType())) {
            Seat seat = ExecSeat.seatOf(data, letter);
            Committee.Asked asked = seat == null ? null : seat.ofLetter(game, letter);
            return asked == null ? null : question(seat, game, letter, asked, refresh);
        }
        String[] p = ExecSeat.invite(letter);
        LivingHistoryData.Body body = p == null ? null : data.body(p[0]);
        LivingHistoryData.Office office = body == null ? null : ExecSeat.officeOf(body);
        if (office == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        if (ExecSeat.decided(game, p[0], p[1], p[2])) {
            done(t, LanguageModLoader.getValue(ExecSeat.standing(game, p[0], p[1], p[2]) ? "exec_invite_stood"
                    : "exec_invite_declined"));
            return t;
        }
        String why = ExecSeat.mayHoldWith(game, data, body, office);
        if (why != null) {
            done(t, why);
            return t;
        }
        String labelStand = ExecSeat.PREFIX + "_stand";
        String labelDecline = ExecSeat.PREFIX + "_decline";
        for (boolean yes : new boolean[] { true, false }) {
            VisTextButton b = new VisTextButton(LanguageModLoader.getValue(yes ? labelStand : labelDecline));
            b.setName(INVITE_NAME + (yes ? "stand" : "decline"));
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    boolean ok = yes ? ExecSeat.stand(game, data, body, office, p[2],
                            ExecSeat.defaultFocus(game, data, body, office, p[2])).ok()
                            : ExecSeat.decline(game, p[0], p[1], p[2]);
                    if (ok) {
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

    private static VisTable invite(Seat seat, SaveGame game, Message letter, int year, Runnable refresh) {
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        if (seat.answeredInvite(game, year)) {
            done(t, LanguageModLoader.getValue(seat.prefix() + (seat.standing(game, year) ? "_invite_stood"
                    : "_invite_declined")));
            return t;
        }
        for (boolean yes : new boolean[] { true, false }) {
            String label = yes ? LanguageModLoader.getValue(seat.prefix() + "_stand")
                    : LanguageModLoader.getValue(seat.prefix() + "_decline");
            VisTextButton b = new VisTextButton(label);
            b.setName(INVITE_NAME + (yes ? "stand" : "decline"));
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (seat.stand(game, year, yes)) {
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

    private static VisTable question(Seat seat, SaveGame game, Message letter, Committee.Asked asked,
            Runnable refresh) {
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        String qid = asked.question().id();
        String given = seat.answer(game, asked.season(), qid);
        if (given != null) {
            String answerKey = seat.prefix() + "_q_" + qid + "_" + given;
            done(t, LanguageModLoader.format(seat.prefix() + "_answered", LanguageModLoader.getValue(answerKey)));
            return t;
        }
        if (!seat.seated(game)) {
            done(t, LanguageModLoader.getValue(seat.prefix() + "_not_seated"));
            return t;
        }
        float w = UiTheme.size("col.wide") * 2;
        for (Committee.Option o : asked.question().options()) {
            VisTable row = new VisTable(true);
            VisTextButton b = new VisTextButton(LanguageModLoader.getValue(seat.labelKey(qid, o)));
            b.setName(ANSWER_NAME + o.id());
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (seat.answer(game, asked.season(), qid, o.id())) {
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

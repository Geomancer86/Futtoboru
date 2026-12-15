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
import com.rndmodgames.futtoboru.engine.era.Exposure;
import com.rndmodgames.futtoboru.engine.era.Meetings;
import com.rndmodgames.futtoboru.engine.era.OfficeConflict;
import com.rndmodgames.futtoboru.engine.internationals.NationalJob;
import com.rndmodgames.futtoboru.engine.internationals.NationalOffers;
import com.rndmodgames.futtoboru.engine.era.Presidency;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.engine.era.Seat;
import com.rndmodgames.futtoboru.engine.era.VisionQuiz;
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
    /** ASM-10: the agenda letter's buttons: this + the question id */
    public static final String AGENDA_NAME = "pres-agenda-";
    /** ASM-10: the casting letter's buttons: this + yes / no */
    public static final String CAST_NAME = "pres-cast-";
    /** ASM-12: the vision questionnaire's answer buttons: this + question id + "-a" / "-b" */
    public static final String VISION_NAME = "pres-vision-";
    public static final String VISION_TEXT_NAME = "pres-vision-text";
    /** ASM-22: the temptation letter's buttons: this + accept / decline */
    public static final String TEMPT_NAME = "asm22-tempt-";
    public static final String CLEAN_NAME = "asm24-clean-";
    /** ASM-11: the office-conflict letter's buttons: this + take / keep */
    public static final String CONFLICT_NAME = "occ_";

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
        if (Exposure.owns(letter)) {
            return temptation(game, letter, refresh);
        }
        if (com.rndmodgames.futtoboru.engine.era.CleanTools.owns(letter)) {
            return cleanTool(game, letter, refresh);
        }
        if (Presidency.owns(letter)) {
            return pres(game, letter, refresh);
        }
        if (OfficeConflict.owns(letter)) {
            return conflict(game, letter, refresh);
        }
        return exec(game, letter, refresh);
    }

    /** ASM-22: a selfish advisor's temptation: Accept / Decline, then what was done in words. */
    private static VisTable temptation(SaveGame game, Message letter, Runnable refresh) {
        Exposure.Offer o = Exposure.offer(game, letter);
        if (o == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        if (!Exposure.OPEN.equals(o.status())) {
            done(t, LanguageModLoader.getValue(Exposure.DONE_KEY + o.status()));
            return t;
        }
        java.time.LocalDate day = game.getGameDate() == null ? o.day() : game.getGameDate().toLocalDate();
        String country = Exposure.countryOf(Meetings.data(), o.bodyId(), o.day());
        for (boolean yes : new boolean[] { true, false }) {
            button(t, TEMPT_NAME + (yes ? "accept" : "decline"), yes ? "asm22_accept" : "asm22_decline",
                    LanguageModLoader.getValue(yes ? "uxp15b_tempt_accept" : "uxp15b_tempt_decline"), () -> {
                boolean ok = yes ? Exposure.accept(game, o.key(), country, day) : Exposure.decline(game, o.key(), day);
                if (ok) {
                    letter.setIsRead(true);
                }
            }, refresh);
        }
        return t;
    }

    /** ASM-24: a clean tool offered to the chair: Adopt / Decline, then what was done in words. */
    private static VisTable cleanTool(SaveGame game, Message letter, Runnable refresh) {
        com.rndmodgames.futtoboru.engine.era.CleanTools.Entry e = com.rndmodgames.futtoboru.engine.era.CleanTools
                .offer(game, letter);
        if (e == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        if (!com.rndmodgames.futtoboru.engine.era.CleanTools.OPEN.equals(e.status())) {
            done(t, LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.era.CleanTools.DONE_KEY + e.status()));
            return t;
        }
        java.time.LocalDate day = game.getGameDate() == null ? e.offered() : game.getGameDate().toLocalDate();
        String country = Exposure.countryOf(Meetings.data(), e.bodyId(), e.offered());
        String refusal = com.rndmodgames.futtoboru.engine.era.CleanTools.refusal(game, e.key());
        if (refusal != null) {
            done(t, refusal);
            t.row();
        }
        for (boolean yes : new boolean[] { true, false }) {
            button(t, CLEAN_NAME + (yes ? "adopt" : "decline"), yes ? "asm24_accept" : "asm24_decline", null, () -> {
                boolean ok = yes
                        ? com.rndmodgames.futtoboru.engine.era.CleanTools.adopt(game, e.key(), country, day)
                        : com.rndmodgames.futtoboru.engine.era.CleanTools.decline(game, e.key(), day);
                if (ok) {
                    letter.setIsRead(true);
                }
            }, refresh);
        }
        return t;
    }

    /** ASM-10: the presidency's letters: Stand / Decline for the chair, the meeting's agenda, the casting vote on a tie. */
    private static VisTable pres(SaveGame game, Message letter, Runnable refresh) {
        LivingHistoryData data = Meetings.data();
        if (data == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        String[] inv = Presidency.invite(letter);
        if (inv != null) {
            LivingHistoryData.Body body = data.body(inv[0]);
            LivingHistoryData.Office office = Presidency.officeOf(body);
            if (office == null) {
                return null;
            }
            if (Presidency.decided(game, inv[0], inv[1], inv[2])) {
                done(t, LanguageModLoader.getValue(Presidency.standing(game, inv[0], inv[1], inv[2])
                        ? "pres_invite_stood" : "pres_invite_declined"));
                return t;
            }
            String why = Presidency.mayStand(game, data, body, office);
            if (why != null) {
                done(t, why);
                String post = ExecSeat.resignableClubPost(game, data, body, office);
                if (post != null) { // ASMR-02: the statute forbids both; he may leave the club office to stand
                    t.row();
                    done(t, ExecSeat.resignWhy(post, body, game.getGameDate() == null ? null : game.getGameDate().toLocalDate()));
                    t.row();
                    button(t, INVITE_NAME + "resign", "pres_resign_club", ExecSeat.resignWhy(post, body,
                            game.getGameDate() == null ? null : game.getGameDate().toLocalDate()), () -> {
                        com.rndmodgames.futtoboru.engine.era.ClubBoardElection.resign(game);
                    }, refresh);
                }
                return t;
            }
            for (boolean yes : new boolean[] { true, false }) {
                button(t, INVITE_NAME + (yes ? "stand" : "decline"), yes ? "pres_stand" : "pres_decline",
                        LanguageModLoader.getValue(yes ? "uxp15b_invite_stand" : "uxp15b_invite_decline"), () -> {
                    boolean ok = yes ? Presidency.stand(game, data, body, office, inv[2],
                            ExecSeat.defaultFocus(game, data, body, office, inv[2])).ok()
                            : Presidency.decline(game, inv[0], inv[1], inv[2]);
                    if (ok) {
                        letter.setIsRead(true);
                    }
                }, refresh);
            }
            return t;
        }
        String[] ag = Presidency.agenda(letter);
        if (ag != null) {
            int season = Integer.parseInt(ag[2]);
            int slot = Integer.parseInt(ag[3]);
            String chosen = Presidency.agendaChoice(game, ag[0], ag[1], season, slot);
            if (chosen != null || Presidency.answered(game, letter)) {
                done(t, chosen == null ? LanguageModLoader.getValue("pres_agenda_passed")
                        : LanguageModLoader.format("pres_agenda_chosen",
                                LanguageModLoader.getValue(ExecSeat.PREFIX + "_q_" + chosen + "_title")));
                return t;
            }
            List<String> pending = Presidency.pendingIds(game, ag[0], ag[1], season);
            counsel(t, CounselPanel.agenda(game, ag[0], season, pending,
                    q -> LanguageModLoader.getValue(ExecSeat.PREFIX + "_q_" + q + "_title"))); // ASM-16
            for (String qid : pending) {
                button(t, AGENDA_NAME + qid, ExecSeat.PREFIX + "_q_" + qid + "_title",
                        LanguageModLoader.getValue("uxp15b_agenda"), () -> {
                    if (Presidency.pickAgenda(game, ag[0], ag[1], season, slot, qid)) {
                        letter.setIsRead(true);
                    }
                }, refresh);
            }
            return t;
        }
        String[] vis = Presidency.vision(letter);
        if (vis != null) {
            vision(t, game, vis[0], letter, refresh);
            return t;
        }
        String[] c = Presidency.casting(letter);
        if (c == null) {
            return null;
        }
        if (Presidency.answered(game, letter)) {
            String[] o = Presidency.outcome(game, c[0], c[1], Integer.parseInt(c[2]), c[3]);
            done(t, o == null ? LanguageModLoader.getValue("pres_cast_given")
                    : LanguageModLoader.format("pres_cast_done",
                            LanguageModLoader.getValue(ExecSeat.PREFIX + "_q_" + c[3] + "_" + o[0])));
            return t;
        }
        LivingHistoryData.Body body = data.body(c[0]);
        LivingHistoryData.Office exec = body == null ? null : ExecSeat.officeOf(body);
        Seat seat = exec == null ? null : ExecSeat.seat(body, exec);
        Committee.Question q = seat == null ? null : seat.question(c[3]);
        if (q == null) {
            return null;
        }
        counsel(t, CounselPanel.question(game, c[0], c[3], Integer.parseInt(c[2]),
                id -> LanguageModLoader.getValue(seat.prefix() + "_q_" + c[3] + "_" + id))); // ASM-16
        for (Committee.Option o : q.options()) {
            if ("abstain".equals(o.id())) {
                continue; // a casting vote decides: yes or no
            }
            button(t, CAST_NAME + o.id(), seat.labelKey(c[3], o), moves(o), () -> {
                if (Presidency.cast(game, data, c[0], c[1], Integer.parseInt(c[2]), c[3], o.id())) {
                    letter.setIsRead(true);
                }
            }, refresh);
        }
        return t;
    }

    /** ASM-12: the vision questionnaire, one question at a time (two wrapped answers), then the stated vision in words. */
    private static void vision(VisTable t, SaveGame game, String bodyId, Message letter, Runnable refresh) {
        VisionQuiz.Question q = VisionQuiz.next(game, bodyId);
        float w = UiTheme.size("col.wide") * 2;
        if (q == null) {
            List<String> v = VisionQuiz.stated(game, bodyId);
            VisLabel l = new WrapLabel(LanguageModLoader.format("vision_done", VisionQuiz.words(v)));
            l.setName(DONE_NAME);
            l.setColor(UiTheme.color("text.secondary"));
            l.setWrap(true);
            t.add(l).left().width(w);
            return;
        }
        int n = VisionQuiz.questions().indexOf(q) + 1;
        VisLabel head = Cards.dim(LanguageModLoader.format("vision_progress", n, VisionQuiz.questions().size()));
        t.add(head).left().row();
        VisLabel text = new WrapLabel(VisionQuiz.text(q));
        text.setName(VISION_TEXT_NAME);
        text.setWrap(true);
        t.add(text).left().width(w).row();
        for (String option : new String[] { VisionQuiz.A, VisionQuiz.B }) {
            VisTextButton b = new VisTextButton(VisionQuiz.text(q, option));
            b.setName(VISION_NAME + q.id() + "-" + option);
            b.getLabel().setWrap(true);
            b.getLabelCell().width(w - 24);
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (VisionQuiz.answer(game, bodyId, q.id(), option) && VisionQuiz.complete(game, bodyId)) {
                        letter.setIsRead(true);
                    }
                    if (refresh != null) {
                        refresh.run();
                    }
                }
            });
            String leans = VisionQuiz.leans(q, option);
            t.add(LetterNotes.choice(b, leans.isEmpty() ? LanguageModLoader.getValue("uxp20_vision_none")
                    : LanguageModLoader.format("uxp20_vision_leans", leans), w)).left().width(w).row();
        }
    }

    /** one button (with an optional why line under it) that runs {@code action} then {@code refresh} */
    private static void button(VisTable t, String name, String labelKey, String why, Runnable action, Runnable refresh) {
        VisTextButton b = new VisTextButton(LanguageModLoader.getValue(labelKey));
        b.setName(name);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
                if (refresh != null) {
                    refresh.run();
                }
            }
        });
        if (why == null) {
            t.add(b).left().row();
        } else { // UXP-15b: the consequence under the button, one button to a row
            t.add(LetterNotes.choice(b, why, UiTheme.size("col.wide") * 2)).left().row();
        }
    }

    /** ASM-11: the choice letter of an office that bars a national post: leave the office for the post, or keep it. */
    private static VisTable conflict(SaveGame game, Message letter, Runnable refresh) {
        String[] p = OfficeConflict.data(letter);
        LivingHistoryData data = Meetings.data();
        if (p == null || data == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        if (OfficeConflict.answered(game, letter)) {
            done(t, LanguageModLoader.getValue(NationalJob.holds(game, p[0]) ? "occ_done_took" : "occ_done_kept"));
            return t;
        }
        for (boolean take : new boolean[] { true, false }) {
            String id = CONFLICT_NAME + (take ? "take" : "keep");
            String note;
            VisTextButton b = new VisTextButton(LanguageModLoader.getValue(id));
            b.setName(id);
            note = LanguageModLoader.getValue(take ? "uxp15b_conflict_take" : "uxp15b_conflict_keep");
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (take) {
                        OfficeConflict.take(game, data, NationalOffers.loaded(), NationalOffers.loadedBodies(), p[0],
                                game.getGameDate().toLocalDate(), null);
                    } else {
                        OfficeConflict.keep(game, p[0]);
                    }
                    letter.setIsRead(true);
                    if (refresh != null) {
                        refresh.run();
                    }
                }
            });
            t.add(LetterNotes.choice(b, note, UiTheme.size("text.wrap") / 2f)).left().top();
        }
        return t;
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
            String note = LanguageModLoader.getValue(yes ? "uxp15b_invite_stand" : "uxp15b_invite_decline");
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
            t.add(LetterNotes.choice(b, note, UiTheme.size("text.wrap") / 2f)).left().top();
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
            String note = LanguageModLoader.getValue(yes ? "uxp15b_invite_stand" : "uxp15b_invite_decline");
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
            t.add(LetterNotes.choice(b, note, UiTheme.size("text.wrap") / 2f)).left().top();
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
        if (ExecSeat.PREFIX.equals(seat.prefix())) { // ASM-16: the president's advisors speak before the vote
            counsel(t, CounselPanel.question(game, seat.bodyId(), qid, asked.season(),
                    id -> LanguageModLoader.getValue(seat.prefix() + "_q_" + qid + "_" + id)));
        }
        for (Committee.Option o : asked.question().options()) {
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
            t.add(LetterNotes.choice(b, moves(o), w)).left().row(); // UXP-15b: what it moves, under the button
        }
        return t;
    }

    /** what an answer moves, in words; an answer that moves nothing says so */
    private static String moves(Committee.Option o) {
        String t = Committee.movesText(o);
        return t.isEmpty() ? LanguageModLoader.getValue("uxp15b_moves_none") : t;
    }

    /** ASM-16: the advisors' panel above the buttons (nothing when the player has hired no one) */
    private static void counsel(VisTable t, VisTable panel) {
        if (panel != null) {
            t.add(panel).left().row();
        }
    }

    private static void done(VisTable t, String text) {
        VisLabel l = new WrapLabel(text);
        l.setName(DONE_NAME);
        l.setColor(UiTheme.color("text.secondary"));
        t.add(l).left();
    }
}

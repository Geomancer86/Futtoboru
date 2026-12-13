package com.rndmodgames.futtoboru.tables.inbox;

import java.util.Locale;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CommitteeMotion;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.messages.PressRelations;
import com.rndmodgames.futtoboru.data.PressBook;
import com.rndmodgames.futtoboru.engine.committee.TabledMotions;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.PressLetters;
import com.rndmodgames.futtoboru.engine.messages.PressRules;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * DEPTH-PRESS: the buttons under the committee's tabled motion (Support / Oppose / Amend) and under a reporter's
 * letter (Answer him / Give a team-news tip / Refuse comment / Letter to the editor), or the answer once given.
 */
public final class TabledPressLetterActions {

    public static final String TABLE_NAME = "tabled-press-actions";
    /** a tabled-motion button: this + the stance ({@code SUPPORT}, {@code OPPOSE}, {@code AMEND}) */
    public static final String TABLED_BUTTON = "tabled-";
    /** a reporter-letter button: this + the statement */
    public static final String REPORTER_BUTTON = "reporter-";
    public static final String DONE_NAME = "tabled-press-done";

    private TabledPressLetterActions() {
    }

    /** @return the actions of this letter, or null when it is neither a tabled motion nor a reporter's letter */
    public static VisTable of(SaveGame game, Message letter, MessageManager messages, Runnable refresh) {
        Club tabledClub = TabledMotions.ofLetter(game, letter);
        if (tabledClub != null) {
            return tabled(game, tabledClub, letter, messages, refresh);
        }
        Club pressClub = PressLetters.ofLetter(game, letter);
        return pressClub != null ? reporter(game, pressClub, letter, refresh) : null;
    }

    private static VisTable tabled(SaveGame game, Club club, Message letter, MessageManager messages,
            Runnable refresh) {
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        if (TabledMotions.answered(game, letter)) {
            CommitteeMotion m = TabledMotions.minuteOf(game, letter);
            String key = m == null || m.getStance() == null ? "tabled_done_unknown"
                    : (m.isPassed() ? "tabled_done_carried_" : "tabled_done_lost_")
                            + m.getStance().toLowerCase(Locale.ROOT);
            WrapLabel done = new WrapLabel(LanguageModLoader.getValue(key));
            done.setName(DONE_NAME);
            t.add(done).left();
            return t;
        }
        for (TabledMotions.Stance s : new TabledMotions.Stance[] { TabledMotions.Stance.SUPPORT,
                TabledMotions.Stance.OPPOSE, TabledMotions.Stance.AMEND }) {
            VisTextButton b = new VisTextButton(
                    LanguageModLoader.getValue(buttonKey(s)));
            b.setName(TABLED_BUTTON + s.name());
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    TabledMotions.resolve(game, club, s, game.getGameDate(), messages);
                    letter.setIsRead(true);
                    if (refresh != null) {
                        refresh.run();
                    }
                }
            });
            t.add(LetterNotes.choice(b, LanguageModLoader.getValue(switch (s) {
                case SUPPORT -> "uxp15b_tabled_support";
                case OPPOSE -> "uxp15b_tabled_oppose";
                default -> "uxp15b_tabled_amend";
            })))
                    .left().row(); // three buttons stack
        }
        return t;
    }

    /** @return {@code tabled_button_support|oppose|amend} */
    private static String buttonKey(TabledMotions.Stance s) {
        String key = "tabled_button_" + s.name().toLowerCase(Locale.ROOT);
        return key;
    }

    private static VisTable reporter(SaveGame game, Club club, Message letter, Runnable refresh) {
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        PressRules rules = PressRules.current();
        if (PressLetters.answered(game, letter)) {
            PressBook book = club.getCommittee() != null ? club.getCommittee().getPress() : null;
            String answer = book != null && letter.getId() != null && letter.getId().equals(book.getReporterLetter())
                    && book.getReporterAnswer() != null ? book.getReporterAnswer() : PressLetters.LAPSED;
            String doneKey = "press_reply_done_" + answer; // press_reply_done_<statement|lapsed>
            WrapLabel done = new WrapLabel(LanguageModLoader.getValue(doneKey));
            done.setName(DONE_NAME);
            t.add(done).left();
            return t;
        }
        for (String statement : PressLetters.ANSWERS) {
            String why = PressLetters.whyNot(club, statement, game.getGameDate(), rules);
            VisTextButton b = new VisTextButton(LanguageModLoader.getValue(PressLetters.answerKey(statement)));
            b.setName(REPORTER_BUTTON + statement);
            b.setDisabled(why != null);
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (b.isDisabled()) {
                        return;
                    }
                    if (PressLetters.answer(game, club, statement, game.getGameDate(), rules,
                            PressRules.currentPress())) {
                        letter.setIsRead(true);
                    }
                    if (refresh != null) {
                        refresh.run();
                    }
                }
            });
            String note = LanguageModLoader.getValue(switch (statement) {
                case PressRelations.PROMISE_BETTER -> "uxp15b_press_promise_better";
                case PressRelations.LEAK_RUMOUR -> "uxp15b_press_leak_rumour";
                case PressRelations.NO_COMMENT -> "uxp15b_press_no_comment";
                default -> "uxp15b_press_letter_editor";
            });
            if (why != null) { // the reason it cannot be done now replaces what it would do
                note = LanguageModLoader.getValue(why);
            }
            t.add(LetterNotes.choice(b, note)).left().row();
        }
        return t;
    }
}

package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.club.Handover;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MGR-07 (MANAGER_CAREER §6.1-2): the two buttons under the committee's handover letter (Accept the post / Decline,
 * stay as I am), a why line for each, or the answer once given (naming the man the club appointed).
 */
public final class HandoverLetterActions {

    public static final String TABLE_NAME = "handover-actions";
    /** a button is named this + {@code accept} or {@code refuse} */
    public static final String BUTTON_NAME = "handover-";
    public static final String DONE_NAME = "handover-done";

    private HandoverLetterActions() {
    }

    /** @return the actions of this letter, or null when it is not a handover letter */
    public static VisTable of(SaveGame game, Message letter, Runnable refresh) {
        Club club = Handover.clubOf(game, letter);
        if (club == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        if (!Handover.canAnswer(game, letter)) {
            String answer = Handover.answerOf(game, letter);
            Person man = Handover.appointedOf(game, club);
            String name = man == null ? "" : (man.getName() + " " + man.getLastname()).trim();
            String text;
            if (Handover.REFUSE.equals(answer)) {
                text = LanguageModLoader.format("handover_answer_refused", name);
            } else if (Handover.ACCEPT.equals(answer)) {
                text = man != null ? LanguageModLoader.format("handover_answer_accepted_secretary", name)
                        : LanguageModLoader.getValue("handover_answer_accepted");
            } else {
                text = LanguageModLoader.getValue("handover_answer_closed");
            }
            VisLabel done = new WrapLabel(text);
            done.setName(DONE_NAME);
            done.setWrap(true);
            done.setColor(UiTheme.color("text.secondary"));
            t.add(done).left().growX();
            return t;
        }
        VisTable buttons = new VisTable(true);
        buttons.add(LetterNotes.choice(button(game, true, "handover_accept", letter, refresh),
                LanguageModLoader.getValue("uxp15_handover_accept"), UiTheme.size("text.wrap") / 2f)).top();
        buttons.add(LetterNotes.choice(button(game, false, "handover_refuse", letter, refresh),
                LanguageModLoader.getValue("uxp15_handover_refuse"), UiTheme.size("text.wrap") / 2f)).top();
        t.add(buttons).left().row();
        VisLabel why = new WrapLabel(LanguageModLoader.getValue("handover_why"));
        why.setWrap(true);
        why.setColor(UiTheme.color("text.secondary"));
        t.add(why).left().growX();
        return t;
    }

    private static VisTextButton button(SaveGame game, boolean accept, String key, Message letter, Runnable refresh) {
        VisTextButton b = new VisTextButton(LanguageModLoader.getValue(key));
        b.setName(BUTTON_NAME + (accept ? Handover.ACCEPT : Handover.REFUSE));
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Handover.answer(game, letter, accept);
                if (refresh != null) {
                    refresh.run();
                }
            }
        });
        return b;
    }
}

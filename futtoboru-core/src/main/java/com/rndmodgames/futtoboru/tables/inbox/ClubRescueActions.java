package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.era.ClubDissolution;
import com.rndmodgames.futtoboru.engine.jobs.ClubStaffManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ER66-08 (Q-ER66-3): the two buttons under the creditors' letter when the player's club is about to be wound up (Pay
 * the price and keep the club / Let it go), a why line for each, or the answer once given.
 */
public final class ClubRescueActions {

    public static final String TABLE_NAME = "rescue-actions";
    /** a button is named this + {@code accept} or {@code refuse} */
    public static final String BUTTON_NAME = "rescue-";
    public static final String ACCEPT = "accept";
    public static final String REFUSE = "refuse";
    public static final String DONE_NAME = "rescue-done";

    private ClubRescueActions() {
    }

    /** @return the actions of this letter, or null when it is not a rescue letter */
    public static VisTable of(SaveGame game, EraProfile era, Message letter, ClubStaffManager staff,
            Runnable refresh) {
        if (letter == null || !ClubDissolution.MSG_RESCUE.equals(letter.getMessageType())) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        if (!ClubDissolution.canAnswer(game, letter)) {
            String answer = ClubDissolution.answerOf(game, letter);
            String key = ClubDissolution.RESCUED.equals(answer) ? "club_rescue_done_accepted"
                    : "club_rescue_done_refused";
            VisLabel done = new WrapLabel(LanguageModLoader.getValue(key));
            done.setName(DONE_NAME);
            done.setWrap(true);
            done.setColor(UiTheme.color("text.secondary"));
            t.add(done).left().growX();
            return t;
        }
        VisTable buttons = new VisTable(true);
        float half = UiTheme.size("text.wrap") / 2f;
        buttons.add(LetterNotes.choice(button(game, era, true, "club_rescue_accept", letter, staff, refresh),
                LanguageModLoader.getValue("uxp15b_rescue_accept"), half)).left().top();
        buttons.add(LetterNotes.choice(button(game, era, false, "club_rescue_refuse", letter, staff, refresh),
                LanguageModLoader.getValue("uxp15b_rescue_refuse"), half)).left().top();
        t.add(buttons).left().row();
        VisLabel why = new WrapLabel(LanguageModLoader.getValue("club_rescue_why"));
        why.setWrap(true);
        why.setColor(UiTheme.color("text.secondary"));
        t.add(why).left().growX();
        return t;
    }

    private static VisTextButton button(SaveGame game, EraProfile era, boolean accept, String key, Message letter,
            ClubStaffManager staff, Runnable refresh) {
        VisTextButton b = new VisTextButton(LanguageModLoader.getValue(key));
        b.setName(BUTTON_NAME + (accept ? ACCEPT : REFUSE));
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                ClubDissolution.answer(game, era, letter, accept, staff);
                if (refresh != null) {
                    refresh.run();
                }
            }
        });
        return b;
    }
}

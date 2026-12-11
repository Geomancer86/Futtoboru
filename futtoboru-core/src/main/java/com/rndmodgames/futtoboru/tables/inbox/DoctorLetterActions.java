package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.jobs.SuccessionCare;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SUCC-11 (Q-10): under the doctor's letter, the why line and "Hand over early", which opens SUCC-07's hand-over (the
 * choice screen opens at once), or the answer once a hand-over is open.
 */
public final class DoctorLetterActions {

    public static final String TABLE_NAME = "doctor-actions";
    public static final String BUTTON_NAME = "doctor-handover";
    public static final String DONE_NAME = "doctor-done";

    private DoctorLetterActions() {
    }

    /** @return the actions of this letter, or null when it is not the doctor's letter */
    public static VisTable of(SaveGame game, Message letter, Runnable refresh) {
        return of(game, letter, refresh, null);
    }

    /** @param openChoice opens the succession choice screen once the hand-over is open (null: nothing) */
    public static VisTable of(SaveGame game, Message letter, Runnable refresh, Runnable openChoice) {
        if (game == null || letter == null || !SuccessionCare.MSG_DOCTOR.equals(letter.getMessageType())) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        VisLabel why = new WrapLabel(LanguageModLoader.getValue("succession_doctor_why"));
        why.setWrap(true);
        why.setColor(UiTheme.color("text.secondary"));
        if (!SuccessionCare.canHandOver(game)) {
            VisLabel done = new WrapLabel(LanguageModLoader.getValue(game.getSuccession() != null
                    ? "succession_doctor_answer_open" : "succession_doctor_answer_closed"));
            done.setName(DONE_NAME);
            done.setWrap(true);
            done.setColor(UiTheme.color("text.secondary"));
            t.add(why).left().growX().row();
            t.add(done).left().growX();
            return t;
        }
        VisTextButton b = new VisTextButton(LanguageModLoader.getValue("succession_doctor_button"));
        b.setName(BUTTON_NAME);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                SuccessionCare.handOver(game);
                if (refresh != null) {
                    refresh.run();
                }
                if (openChoice != null && game.getSuccession() != null) {
                    openChoice.run();
                }
            }
        });
        t.add(LetterNotes.choice(b, LanguageModLoader.getValue("uxp15_doctor_note"))).left().row();
        t.add(why).left().growX();
        return t;
    }
}

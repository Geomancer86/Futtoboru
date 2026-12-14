package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.finances.WorksProposals;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/** ECO-ARG-B: the buttons under the socios' works proposal (Accept / A smaller sum / Keep it in the bank). */
public final class WorksLetterActions {

    public static final String TABLE_NAME = "works-actions";
    /** a button is named this + the choice */
    public static final String BUTTON_NAME = "works-";
    public static final String DONE_NAME = "works-done";
    private static final String[] CHOICES = { WorksProposals.ACCEPT, WorksProposals.SMALLER, WorksProposals.KEEP };

    private WorksLetterActions() {
    }

    /** @return the actions of this letter, or null when it is not a works proposal */
    public static VisTable of(SaveGame game, Message letter, Runnable refresh) {
        Club club = WorksProposals.ofLetter(game, letter);
        if (club == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        if (WorksProposals.answered(game, letter)) {
            WrapLabel done = new WrapLabel(LanguageModLoader.getValue("works_done"));
            done.setName(DONE_NAME);
            t.add(done).left();
            return t;
        }
        for (String choice : CHOICES) {
            VisTextButton b = new VisTextButton(LanguageModLoader.getValue(switch (choice) {
                case WorksProposals.ACCEPT -> "works_button_accept";
                case WorksProposals.SMALLER -> "works_button_smaller";
                default -> "works_button_keep";
            }));
            b.setName(BUTTON_NAME + choice);
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    WorksProposals.answer(club, choice, game.getGameDate());
                    letter.setIsRead(true);
                    if (refresh != null) {
                        refresh.run();
                    }
                }
            });
            t.add(LetterNotes.choice(b, LanguageModLoader.getValue(switch (choice) {
                case WorksProposals.ACCEPT -> "works_note_accept";
                case WorksProposals.SMALLER -> "works_note_smaller";
                default -> "works_note_keep";
            }))).top()
                    .padRight(UiTheme.space("xs"));
        }
        return t;
    }
}

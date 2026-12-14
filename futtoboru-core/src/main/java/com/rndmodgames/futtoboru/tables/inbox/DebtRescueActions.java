package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.finances.DebtRescue;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * PAR-RESCUE: under the committee's letter about the debt, three choices (a members' appeal / ask the men to take less /
 * do nothing), each with what it brings and costs. The buttons call {@link DebtRescue#answer}, the path the AI clubs use.
 */
public final class DebtRescueActions {

    public static final String TABLE_NAME = "debt-rescue-actions";
    /** a button is named this + the choice */
    public static final String BUTTON_NAME = "debt-rescue-";
    public static final String DONE_NAME = "debt-rescue-done";

    private DebtRescueActions() {
    }

    /** @return the actions of this letter, or null when it is not a debt letter */
    public static VisTable of(SaveGame game, Message letter, Runnable refresh) {
        Club club = DebtRescue.ofLetter(game, letter);
        if (club == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        if (DebtRescue.answered(game, letter)) {
            DebtRescue.Choice last = DebtRescue.lastAnswer(game);
            WrapLabel done = new WrapLabel(LanguageModLoader.getValue(DebtRescue.key(DebtRescue.DONE_PREFIX, last)));
            done.setName(DONE_NAME);
            t.add(done).left();
            return t;
        }
        java.time.LocalDate today = game.getGameDate().toLocalDate();
        DebtRescue.Offer offer = DebtRescue.offer(game, club, ContractCalendar.seasonOf(today), today);
        if (offer == null) {
            return t;
        }
        for (DebtRescue.Choice choice : DebtRescue.Choice.values()) {
            if ((choice == DebtRescue.Choice.APPEAL && !offer.canAppeal())
                    || (choice == DebtRescue.Choice.TRIM && offer.cut() == null)) {
                continue;
            }
            VisTextButton b = new VisTextButton(LanguageModLoader.getValue(DebtRescue.key(DebtRescue.BUTTON_PREFIX, choice)));
            b.setName(BUTTON_NAME + choice.name());
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (DebtRescue.answer(game, letter, choice, game.getGameDate().toLocalDate())) {
                        letter.setIsRead(true);
                    }
                    if (refresh != null) {
                        refresh.run();
                    }
                }
            });
            t.add(LetterNotes.choice(b, DebtRescue.note(club, offer, choice))).top().padRight(UiTheme.space("xs"));
        }
        return t;
    }
}

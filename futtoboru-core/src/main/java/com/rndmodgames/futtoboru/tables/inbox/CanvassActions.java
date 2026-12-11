package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.season.ReElectionCanvass;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.SpendConfirm;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RE-01: the buttons under the canvass letter before the re-election vote: write to the clubs, travel to see them,
 * promise fixtures, or do nothing. Money leaves only after the SpendConfirm question; the button is off when the club
 * cannot pay ({@link ReElectionCanvass#canChoose}). After the choice the letter says what was done.
 */
public final class CanvassActions {

    /** a choice button is named this + the choice */
    public static final String BUTTON_NAME = "canvass-";

    private CanvassActions() {
    }

    private static String doneText(String choice) {
        return LanguageModLoader.getValue(ReElectionCanvass.WRITE.equals(choice) ? "canvass_choice_write"
                : ReElectionCanvass.TRAVEL.equals(choice) ? "canvass_choice_travel"
                : ReElectionCanvass.PROMISE.equals(choice) ? "canvass_choice_promise" : "canvass_choice_none");
    }

    /** @return the actions, or null when the club is not standing in a pending vote */
    public static VisTable of(SaveGame game, Runnable refresh) {
        Club club = game != null ? game.getCurrentClub() : null;
        ReElection vote = ReElectionCanvass.pendingFor(game, club);
        if (vote == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        String chosen = vote.canvassOf(club.getId());
        if (chosen != null) {
            VisLabel done = new WrapLabel(LanguageModLoader.format("canvass_chosen",
                    doneText(chosen)));
            done.setColor(UiTheme.color("text.secondary"));
            t.add(done).left();
            return t;
        }
        for (String choice : ReElectionCanvass.choices()) {
            int pence = ReElectionCanvass.costPence(choice);
            String label = pence > 0
                    ? LanguageModLoader.format(
                            ReElectionCanvass.WRITE.equals(choice) ? "canvass_write" : "canvass_travel",
                            Money.format(Shortlists.pounds(pence)))
                    : LanguageModLoader.getValue(ReElectionCanvass.PROMISE.equals(choice) ? "canvass_promise"
                            : "canvass_none");
            VisTextButton button = new VisTextButton(label);
            button.setName(BUTTON_NAME + choice);
            button.setDisabled(!ReElectionCanvass.canChoose(game, club, choice));
            button.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (button.isDisabled()) {
                        return;
                    }
                    Runnable act = () -> {
                        ReElectionCanvass.choose(game, club, choice, game.getGameDate());
                        refresh.run();
                    };
                    if (pence > 0) {
                        SpendConfirm.spend(button.getStage(), club, pence, act);
                    } else {
                        act.run();
                    }
                }
            });
            // UXP-15b: four choices stack, each with its cost (the era's money) and what it does
            t.add(LetterNotes.choice(button, pence > 0 ? LanguageModLoader.format("uxp15b_canvass_paid",
                    Money.format(Shortlists.pounds(pence)), doneText(choice))
                    : LanguageModLoader.getValue(ReElectionCanvass.PROMISE.equals(choice) ? "uxp15b_canvass_promise"
                            : "uxp15b_canvass_none"))).left().row();
        }
        for (String choice : ReElectionCanvass.choices()) {
            int pence = ReElectionCanvass.costPence(choice);
            String why = pence > 0 ? SpendConfirm.whyNot(club, pence) : null;
            if (why != null) {
                VisLabel whyLabel = new WrapLabel(why);
                whyLabel.setColor(UiTheme.color("state.negative"));
                t.add(whyLabel).left().colspan(ReElectionCanvass.choices().size()).row();
                break;
            }
        }
        return t;
    }
}

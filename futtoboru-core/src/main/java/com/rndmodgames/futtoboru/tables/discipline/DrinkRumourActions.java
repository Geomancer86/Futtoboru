package com.rndmodgames.futtoboru.tables.discipline;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.DrinkRumour;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.discipline.DrinkRumours;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * VH-6a: the actions under a drink rumour in the inbox: how far to trust the source (words and stars, D46), then
 * have a word / set the trainer to watch him / let it be, each with its why line.
 */
public final class DrinkRumourActions {

    /** Actor name of an answer's button: this + the answer's name. */
    public static final String BUTTON = "rumour-";
    /** Actor name of the settled rumour's line. */
    public static final String DONE = "rumour-done";

    private DrinkRumourActions() {
    }

    /** @return the actions of this letter, or null when it is not a drink rumour */
    public static VisTable of(SaveGame game, Message letter, MessageManager messages, Runnable refresh) {
        DrinkRumour d = DrinkRumours.MSG_RUMOUR.equals(letter.getMessageType()) ? DrinkRumours.ofLetter(game, letter)
                : null;
        if (d == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        if (!d.isOpen()) {
            String pre = d.isHealth() ? "health_rumour_done_" : "rumour_done_"; // VH-6b
            VisLabel done = WrapLabel.wrapped(LanguageModLoader.getValue(pre + switch (d.getAnswer()) {
                case "WORD" -> "word";
                case "WATCH" -> "watch";
                default -> "ignore";
            }));
            done.setName(DONE);
            t.add(done).left();
            return t;
        }
        t.add(new WrapLabel(LanguageModLoader.getValue("rumour_trust_label"))).left();
        t.add(new WrapLabel(LanguageModLoader.getValue(DrinkRumours.trustKey(d.getTrust())))).left();
        t.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.stars(DrinkRumours.trustRating(d.getTrust()))).left().row();
        for (DrinkRumours.Answer a : DrinkRumours.Answer.values()) {
            VisTextButton b = new VisTextButton(LanguageModLoader.getValue(switch (a) {
                case WORD -> "rumour_word";
                case WATCH -> "rumour_watch";
                default -> "rumour_ignore";
            }));
            b.setName(BUTTON + a.name());
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    DrinkRumours.answer(game, d, a, game.getGameDate(), messages);
                    letter.setIsRead(true);
                    refresh.run();
                }
            });
            t.add(b).left().fillX();
            String whyPre = d.isHealth() ? "health_rumour_why_" : "rumour_why_";
            VisLabel why = WrapLabel.wrapped(LanguageModLoader.getValue(whyPre + switch (a) {
                case WORD -> "word";
                case WATCH -> "watch";
                default -> "ignore";
            }));
            why.setColor(UiTheme.color("text.secondary"));
            why.setName(com.rndmodgames.futtoboru.tables.inbox.LetterNotes.NOTE_PREFIX + b.getName()); // UXP-15b
            // ROLL-FLOW: the reason wraps (one line of it ran past the inbox's right edge at 1280 wide)
            t.add(why).left().colspan(2).row();
        }
        return t;
    }
}

package com.rndmodgames.futtoboru.tables.inbox;

import java.time.LocalDate;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.internationals.CallUps;
import com.rndmodgames.futtoboru.engine.internationals.ClubLevers;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NAT-22 (D88): the buttons of the club levers. Under the call-up letter of the player's club: "Ask the selectors to
 * spare him" (the answer comes as a letter); under an AI club's ask to the player's national side: Spare him / Keep him.
 */
public final class SpareActions {

    public static final String TABLE_NAME = "nat-spare-actions";
    public static final String ASK_NAME = "nat-spare-ask";
    public static final String SPARE_NAME = "nat-spare-grant";
    public static final String KEEP_NAME = "nat-spare-refuse";
    public static final String DONE_NAME = "nat-spare-done";

    private SpareActions() {
    }

    /** @return the actions of this letter, or null when it is neither a call-up letter nor a club's ask */
    public static VisTable of(SaveGame game, Message letter, MessageManager messages, Runnable refresh) {
        boolean callUp = CallUps.MSG_CALL_UP.equals(letter.getMessageType());
        boolean ask = ClubLevers.MSG_ASK.equals(letter.getMessageType());
        if (!callUp && !ask) {
            return null;
        }
        Player p = ClubLevers.playerOf(game, letter.getActionData());
        if (p == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        if (callUp ? ClubLevers.canAsk(game, p) : ClubLevers.ASKED.equals(p.getSpareAsk())) {
            LocalDate day = game.getGameDate().toLocalDate();
            if (callUp) {
                t.add(LetterNotes.choice(button(ASK_NAME, "nat22_ask_button", () -> ClubLevers.ask(game, p, day, messages),
                        letter, refresh), LanguageModLoader.getValue("uxp20_spare_ask"))).left();
            } else {
                t.add(LetterNotes.choice(button(SPARE_NAME, "nat22_spare_button", () -> ClubLevers.answer(p, true), letter,
                        refresh), LanguageModLoader.getValue("uxp20_spare_grant"), UiTheme.size("text.wrap") / 2f)).left().top();
                t.add(LetterNotes.choice(button(KEEP_NAME, "nat22_keep_button", () -> ClubLevers.answer(p, false), letter,
                        refresh), LanguageModLoader.getValue("uxp20_spare_keep"), UiTheme.size("text.wrap") / 2f)).left().top();
            }
            return t;
        }
        String state = p.getSpareAsk();
        boolean known = ClubLevers.GRANTED.equals(state) || ClubLevers.REFUSED.equals(state)
                || ClubLevers.OBLIGED.equals(state);
        if (!known) {
            return null;
        }
        WrapLabel done = new WrapLabel(LanguageModLoader.getValue(ClubLevers.GRANTED.equals(state) ? "nat22_state_granted"
                : ClubLevers.OBLIGED.equals(state) ? "nat22_state_obliged" : "nat22_state_refused"));
        done.setName(DONE_NAME);
        t.add(done).left();
        return t;
    }

    private static VisTextButton button(String name, String key, Runnable action, Message letter, Runnable refresh) {
        VisTextButton b = new VisTextButton(LanguageModLoader.getValue(key));
        b.setName(name);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
                letter.setIsRead(true);
                if (refresh != null) {
                    refresh.run();
                }
            }
        });
        return b;
    }
}

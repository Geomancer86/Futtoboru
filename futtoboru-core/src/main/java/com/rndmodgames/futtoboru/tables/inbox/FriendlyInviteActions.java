package com.rndmodgames.futtoboru.tables.inbox;

import java.time.LocalDate;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.internationals.NationalInvites;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/** NATARG-14: the buttons under an offer of a friendly for the player's national side: Accept / Decline, then the answer. */
public final class FriendlyInviteActions {

    public static final String TABLE_NAME = "nat-friendly-actions";
    public static final String ACCEPT_NAME = "nat-friendly-accept";
    public static final String DECLINE_NAME = "nat-friendly-decline";
    public static final String DONE_NAME = "nat-friendly-done";

    private FriendlyInviteActions() {
    }

    /** @return the actions of this letter, or null when it is not an offer */
    public static VisTable of(SaveGame game, Message letter, Runnable refresh) {
        String id = NationalInvites.MSG_INVITE.equals(letter.getMessageType()) ? NationalInvites.idOf(letter.getActionData())
                : null;
        NationalInvites.Invite invite = id == null || game == null ? null : NationalInvites.find(game, id);
        if (invite == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        if (NationalInvites.OPEN.equals(invite.state())) {
            LocalDate day = game.getGameDate().toLocalDate();
            t.add(LetterNotes.choice(button(ACCEPT_NAME, "nat14i_accept_button",
                    () -> NationalInvites.accept(game, id, day), letter, refresh),
                    LanguageModLoader.getValue("nat14i_accept_note"), UiTheme.size("text.wrap") / 2f)).left().top();
            t.add(LetterNotes.choice(button(DECLINE_NAME, "nat14i_decline_button",
                    () -> NationalInvites.decline(game, id), letter, refresh),
                    LanguageModLoader.getValue("nat14i_decline_note"), UiTheme.size("text.wrap") / 2f)).left().top();
            return t;
        }
        WrapLabel done = new WrapLabel(LanguageModLoader.getValue(NationalInvites.ACCEPTED.equals(invite.state()) ? "nat14i_state_accepted"
                : NationalInvites.DECLINED.equals(invite.state()) ? "nat14i_state_declined" : "nat14i_state_lapsed"));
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

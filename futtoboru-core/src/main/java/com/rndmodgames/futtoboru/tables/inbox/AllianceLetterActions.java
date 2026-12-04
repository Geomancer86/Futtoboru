package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.LeagueFounding;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.season.AllianceFounding;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ALL-01b: the two buttons under the Alliance invitation (Join the Alliance / Decline; "Stand for a place" when the
 * club was not on the list), or the answer once given.
 */
public final class AllianceLetterActions {

    public static final String TABLE_NAME = "alliance-actions";
    /** a button is named this + the answer ({@code join}, {@code decline}) */
    public static final String BUTTON_NAME = "alliance-";
    public static final String DONE_NAME = "alliance-done";

    private AllianceLetterActions() {
    }

    /** @return the actions of this letter, or null when it is not the Alliance invitation */
    public static VisTable of(SaveGame game, Message letter, Runnable refresh) {
        if (game == null || letter == null || !AllianceFounding.MSG_INVITATION.equals(letter.getMessageType())) {
            return null;
        }
        LeagueFounding f = game.getAllianceFounding();
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        boolean invited = AllianceFounding.invited(game);
        if (!AllianceFounding.canAnswer(game)) {
            String a = f != null ? f.getPlayerAnswer() : null;
            String key = LeagueFounding.JOIN.equals(a) ? (invited ? "alliance_answer_join" : "alliance_answer_stand")
                    : LeagueFounding.DECLINE.equals(a) ? "alliance_answer_decline" : "alliance_answer_closed";
            VisLabel done = new WrapLabel(LanguageModLoader.getValue(key));
            done.setName(DONE_NAME);
            done.setColor(UiTheme.color("text.secondary"));
            t.add(done).left();
            return t;
        }
        t.add(button(game, LeagueFounding.JOIN, invited ? "alliance_join" : "alliance_stand", letter, refresh));
        t.add(button(game, LeagueFounding.DECLINE, "alliance_decline", letter, refresh));
        return t;
    }

    private static VisTextButton button(SaveGame game, String answer, String key, Message letter, Runnable refresh) {
        VisTextButton b = new VisTextButton(LanguageModLoader.getValue(key));
        b.setName(BUTTON_NAME + answer);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (AllianceFounding.answer(game, answer)) {
                    letter.setIsRead(true);
                }
                if (refresh != null) {
                    refresh.run();
                }
            }
        });
        return b;
    }
}

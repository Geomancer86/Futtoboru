package com.rndmodgames.futtoboru.tables.morale;

import java.time.LocalDateTime;
import com.rndmodgames.futtoboru.ui.WrapLabel;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.UnrestRequest;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.morale.UnrestRequests;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MOR-02: the buttons under an unhappy man's letter in the inbox (Release him / Better terms / Promise him a place /
 * List him open to offers / Refuse). They call the same {@link UnrestRequests#answer} the AI secretaries use.
 */
public final class UnrestLetterActions {

    private UnrestLetterActions() {
    }

    /** @return the actions of this letter, or null when it is not an unhappy man's request */
    public static VisTable of(SaveGame game, Message letter, MessageManager messages, Runnable refresh) {
        UnrestRequest r = UnrestRequests.MSG_REQUEST.equals(letter.getMessageType())
                ? UnrestRequests.ofLetter(game, letter) : null;
        if (r == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        if (!r.isOpen()) {
            t.add(new WrapLabel(LanguageModLoader.getValue(done(r.getAnswer())))).left();
            return t;
        }
        VisLabel note = new WrapLabel();
        if (UnrestRequest.TRANSFER.equals(r.getKind())) { // GP-02: only list him or refuse
            t.add(button("gp02_btn_list", UnrestRequests.Answer.LIST, game, r, letter, messages, refresh, note));
            t.add(button("unrest_btn_refuse", UnrestRequests.Answer.REFUSE, game, r, letter, messages, refresh, note));
            t.row();
            t.add(note).colspan(2).left();
            return t;
        }
        t.add(button("unrest_btn_release", UnrestRequests.Answer.RELEASE, game, r, letter, messages, refresh, note));
        t.add(button("unrest_btn_terms", UnrestRequests.Answer.TERMS, game, r, letter, messages, refresh, note));
        t.add(button("unrest_btn_promise", UnrestRequests.Answer.PROMISE, game, r, letter, messages, refresh, note));
        t.add(button("unrest_btn_list", UnrestRequests.Answer.LIST, game, r, letter, messages, refresh, note));
        t.add(button("unrest_btn_refuse", UnrestRequests.Answer.REFUSE, game, r, letter, messages, refresh, note));
        t.row();
        t.add(note).colspan(5).left();
        return t;
    }

    private static String done(String answer) {
        if (answer == null) {
            return "unrest_done_refuse";
        }
        return switch (UnrestRequests.Answer.valueOf(answer)) {
            case RELEASE -> "unrest_done_release";
            case TERMS -> "unrest_done_terms";
            case PROMISE -> "unrest_done_promise";
            case LIST -> "unrest_done_list";
            case VOID -> "unrest_done_void";
            default -> "unrest_done_refuse";
        };
    }

    private static VisTextButton button(String textKey, UnrestRequests.Answer answer, SaveGame game, UnrestRequest r,
            Message letter, MessageManager messages, Runnable refresh, VisLabel note) {
        VisTextButton b = new VisTextButton(LanguageModLoader.getValue(textKey));
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                LocalDateTime today = game.getGameDate();
                String why = UnrestRequests.answer(game, r, answer, today, messages);
                if (why != null) {
                    note.setText(LanguageModLoader.getValue(why)); // the action could not be done: the letter stays open
                    return;
                }
                letter.setIsRead(true);
                refresh.run();
            }
        });
        return b;
    }
}

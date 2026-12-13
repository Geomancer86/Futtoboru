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

    /** Actor name of an answer's button: this + the answer's name. */
    public static final String BUTTON_NAME = "unrest-";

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
            stack(t, "gp02_btn_list", UnrestRequests.Answer.LIST, game, r, letter, messages, refresh, note);
            stack(t, "unrest_btn_refuse", UnrestRequests.Answer.REFUSE, game, r, letter, messages, refresh, note);
            t.add(note).left();
            return t;
        }
        for (UnrestRequests.Answer a : new UnrestRequests.Answer[] { UnrestRequests.Answer.RELEASE,
                UnrestRequests.Answer.TERMS, UnrestRequests.Answer.PROMISE, UnrestRequests.Answer.LIST,
                UnrestRequests.Answer.REFUSE }) {
            stack(t, "unrest_btn_" + a.name().toLowerCase(java.util.Locale.ROOT), a, game, r, letter, messages, refresh,
                    note);
        }
        t.add(note).left();
        return t;
    }

    /** UXP-15b: the answers stack, each with what it does (fixed text per answer) */
    private static void stack(VisTable t, String textKey, UnrestRequests.Answer a, SaveGame game, UnrestRequest r,
            Message letter, MessageManager messages, Runnable refresh, VisLabel note) {
        t.add(com.rndmodgames.futtoboru.tables.inbox.LetterNotes.choice(button(textKey, a, game, r, letter, messages, refresh, note),
                LanguageModLoader.getValue(switch (a) {
                    case RELEASE -> "uxp15b_unrest_release";
                    case TERMS -> "uxp15b_unrest_terms";
                    case PROMISE -> "uxp15b_unrest_promise";
                    case LIST -> "uxp15b_unrest_list";
                    default -> "uxp15b_unrest_refuse";
                }))).left().row();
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
        b.setName(BUTTON_NAME + answer.name());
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

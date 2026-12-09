package com.rndmodgames.futtoboru.tables.contracts;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.WageClaim;
import com.rndmodgames.futtoboru.engine.contracts.WageRush;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRF-17: the buttons under a man's claim for new terms after the maximum wage went (Accept / Negotiate / Refuse).
 * They call the same {@link WageRush#answer} the AI clubs and the committee use; once answered the letter shows the
 * outcome and its why line instead.
 */
public final class WageClaimLetterActions {

    /** Actor name of an answer's button: this + the answer's name. */
    public static final String BUTTON_NAME = "wage-claim-";
    /** Actor name of the answered claim's line. */
    public static final String DONE_NAME = "wage-claim-done";

    private WageClaimLetterActions() {
    }

    /** @return the actions of this letter, or null when it is not a claim for new terms */
    public static VisTable of(SaveGame game, Message letter, MessageManager messages, RandomSource root,
            Runnable refresh) {
        WageClaim w = WageRush.ofLetter(game, letter);
        if (w == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        if (!w.isOpen()) {
            VisLabel done = WrapLabel.wrapped(WageRush.doneText(game, w));
            done.setName(DONE_NAME);
            t.add(done).left().growX();
            return t;
        }
        VisLabel note = WrapLabel.wrapped("");
        note.setColor(UiTheme.color("text.secondary"));
        t.add(button("trf17_btn_accept", WageRush.Answer.ACCEPT, game, w, letter, messages, root, refresh, note));
        t.add(button("trf17_btn_negotiate", WageRush.Answer.NEGOTIATE, game, w, letter, messages, root, refresh, note));
        t.add(button("trf17_btn_refuse", WageRush.Answer.REFUSE, game, w, letter, messages, root, refresh, note));
        t.row();
        t.add(note).colspan(3).left().growX();
        return t;
    }

    private static VisTextButton button(String textKey, WageRush.Answer answer, SaveGame game, WageClaim w,
            Message letter, MessageManager messages, RandomSource root, Runnable refresh, VisLabel note) {
        VisTextButton b = new VisTextButton(LanguageModLoader.getValue(textKey));
        b.setName(BUTTON_NAME + answer.name());
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                String why = WageRush.answer(game, w, answer, game.getGameDate(), root, messages);
                if (why != null) {
                    note.setText(LanguageModLoader.getValue(why)); // could not be done: the letter stays open
                    return;
                }
                letter.setIsRead(true);
                if (refresh != null) {
                    refresh.run();
                }
            }
        });
        return b;
    }
}

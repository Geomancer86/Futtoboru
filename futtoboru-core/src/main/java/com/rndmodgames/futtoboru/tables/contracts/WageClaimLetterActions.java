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
import com.rndmodgames.futtoboru.tables.inbox.LetterNotes;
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
        // UXP-15b: three answers stack, each with what it costs and risks (the wage in the club's own money)
        String asked = com.rndmodgames.futtoboru.engine.recruitment.Signings.money(w.getClubId(), w.getAskedPence());
        String half = com.rndmodgames.futtoboru.engine.recruitment.Signings.money(w.getClubId(),
                WageRush.halfWayPence(game.getClubById(w.getClubId()), WageRush.playerOf(game, w), w));
        t.add(LetterNotes.choice(button("trf17_btn_accept", WageRush.Answer.ACCEPT, game, w, letter, messages, root,
                refresh, note), LanguageModLoader.format("uxp15b_wage_accept", asked))).left().row();
        t.add(LetterNotes.choice(button("trf17_btn_negotiate", WageRush.Answer.NEGOTIATE, game, w, letter, messages,
                root, refresh, note), LanguageModLoader.format("uxp15b_wage_half", half))).left().row();
        t.add(LetterNotes.choice(button("trf17_btn_refuse", WageRush.Answer.REFUSE, game, w, letter, messages, root,
                refresh, note), LanguageModLoader.getValue("uxp15b_wage_refuse"))).left().row();
        t.add(note).left().growX();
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

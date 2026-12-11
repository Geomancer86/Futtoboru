package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.SupportersMood;
import com.rndmodgames.futtoboru.engine.fans.SupportersPetitions;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * DEL-01a: the three buttons under a supporters' petition in the inbox (Receive their deputation / Promise to
 * strengthen the side / Stand by the men), or the answer once given.
 */
public final class PetitionLetterActions {

    public static final String TABLE_NAME = "petition-actions";
    /** a button is named this + the answer ({@code HEAR}, {@code PROMISE}, {@code STAND}) */
    public static final String BUTTON_NAME = "petition-";

    private PetitionLetterActions() {
    }

    /** @return the actions of this letter, or null when it is not a petition */
    public static VisTable of(SaveGame game, Message letter, MessageManager messages, Runnable refresh) {
        Club club = SupportersPetitions.ofLetter(game, letter);
        if (club == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        if (SupportersPetitions.answered(game, letter)) {
            SupportersMood s = club.getSupporters();
            String answer = s != null && letter.getId() != null && letter.getId().equals(s.getPetitionLetter())
                    && s.getPetitionAnswer() != null ? s.getPetitionAnswer() : SupportersPetitions.Answer.LAPSED.name();
            t.add(new WrapLabel(LanguageModLoader.getValue(switch (answer) {
                case "HEAR" -> "petition_done_hear";
                case "PROMISE" -> "petition_done_promise";
                case "STAND" -> "petition_done_stand";
                default -> "petition_done_lapsed";
            }))).left();
            return t;
        }
        for (SupportersPetitions.Answer a : new SupportersPetitions.Answer[] { SupportersPetitions.Answer.HEAR,
                SupportersPetitions.Answer.PROMISE, SupportersPetitions.Answer.STAND }) {
            VisTextButton b = button(a, game, club, letter, messages, refresh);
            t.add(LetterNotes.choice(b, consequence(a))).left().row();
        }
        return t;
    }

    /**
     * UXP-15: what an answer earns, read off the same gain the press uses at the two ends of the standing, so the line
     * says when it pays without telling the secretary how his eleven truly stands.
     */
    static String consequence(SupportersPetitions.Answer a) {
        boolean low = SupportersPetitions.gain(a, -1) > 0;
        boolean high = SupportersPetitions.gain(a, 1) > 0;
        return LanguageModLoader.getValue(low && high ? "uxp15_petition_always" : low ? "uxp15_petition_low"
                : high ? "uxp15_petition_high" : "uxp15_petition_flat");
    }

    private static VisTextButton button(SupportersPetitions.Answer a, SaveGame game, Club club, Message letter,
            MessageManager messages, Runnable refresh) {
        VisTextButton b = new VisTextButton(LanguageModLoader.getValue(switch (a) {
            case PROMISE -> "petition_promise";
            case STAND -> "petition_stand";
            default -> "petition_hear";
        }));
        b.setName(BUTTON_NAME + a.name());
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                SupportersPetitions.answer(game, club, a, game.getGameDate(), messages);
                letter.setIsRead(true);
                if (refresh != null) {
                    refresh.run();
                }
            }
        });
        return b;
    }
}

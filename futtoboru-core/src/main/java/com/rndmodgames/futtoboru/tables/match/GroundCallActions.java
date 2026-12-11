package com.rndmodgames.futtoboru.tables.match;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.GroundCall;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.GroundCalls;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * WEATHER-01: the actions under the ground letter in the inbox: play, ask the referee to inspect, or call it off, each
 * with its why line; once answered, one line says what was chosen.
 */
public final class GroundCallActions {

    /** Actor name of an answer's button: this + the answer's name. */
    public static final String BUTTON = "groundcall-";
    /** Actor name of the settled call's line. */
    public static final String DONE = "groundcall-done";

    private GroundCallActions() {
    }

    /** @return the actions of this letter, or null when it is not a ground letter */
    public static VisTable of(SaveGame game, Message letter, MessageManager messages, RandomSource root,
            Runnable refresh) {
        GroundCall c = GroundCalls.MSG_CALL.equals(letter.getMessageType()) ? GroundCalls.ofLetter(game, letter) : null;
        if (c == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        if (!c.isOpen()) {
            VisLabel done = new WrapLabel(LanguageModLoader.getValue(switch (c.getResult() != null ? c.getResult() : "") {
                case "referee_fit" -> "ground_call_done_referee_fit";
                case "referee_off" -> "ground_call_done_referee_off";
                case "club_off" -> "ground_call_done_club_off";
                default -> "ground_call_done_played";
            }));
            done.setName(DONE);
            t.add(done).left();
            return t;
        }
        for (GroundCalls.Answer a : GroundCalls.Answer.values()) {
            VisTextButton b = new VisTextButton(LanguageModLoader.getValue(switch (a) {
                case PLAY -> "ground_call_btn_play";
                case INSPECT -> "ground_call_btn_inspect";
                default -> "ground_call_btn_off";
            }));
            b.setName(BUTTON + a.name());
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    GroundCalls.answer(game, c, a, root, game.getGameDate(),
                            messages != null ? messages::deliverMessage : null);
                    letter.setIsRead(true);
                    refresh.run();
                }
            });
            t.add(b).left().fillX();
            VisLabel why = new WrapLabel(LanguageModLoader.getValue(switch (a) {
                case PLAY -> "ground_call_why_play";
                case INSPECT -> "ground_call_why_inspect";
                default -> "ground_call_why_off";
            }));
            why.setColor(UiTheme.color("text.secondary"));
            why.setName(com.rndmodgames.futtoboru.tables.inbox.LetterNotes.NOTE_PREFIX + b.getName()); // UXP-15b
            t.add(why).left().row();
        }
        return t;
    }
}

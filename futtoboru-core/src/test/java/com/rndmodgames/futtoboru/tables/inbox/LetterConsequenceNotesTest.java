package com.rndmodgames.futtoboru.tables.inbox;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.club.ClubRoles;
import com.rndmodgames.futtoboru.engine.club.Handover;
import com.rndmodgames.futtoboru.engine.fans.SupportersPetitions;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-15 (D46 headless): the buttons of the letter kinds covered so far carry a consequence line under each, with no
 * raw key, at 1920x1080 and 1280x720.
 */
@Tag("slow")
class LetterConsequenceNotesTest extends ScreenHarness {

    private static final float[][] SIZES = { { 1920, 1080, 1 }, { 1280, 720, 1 } };

    private SaveGame save;
    private Message letter;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        Club mine = save.getCurrentClub();
        LocalDateTime day = save.getGameDate();
        StaffRoles.ensure(save, day, application.random());
        save.getWorld().put(WorldOptions.WORLD_MODE, WorldMode.SANDBOX.id());
        save.getWorld().put(ClubRoles.SANDBOX_RUNG_KEY + mine.getDataId(), "secretary-manager");
        save.setGameDate(day.plusDays(1));
        StaffRoles.ensure(save, save.getGameDate(), application.random());
        for (Message m : save.getAllMessages()) {
            if (Handover.MSG_LETTER.equals(m.getMessageType()) && mine.getId().equals(m.getActionData())) {
                letter = m;
            }
        }
        assertNotNull(letter, "the handover letter arrived");
    }

    private static void noteOf(VisTable actions, String button, String where) {
        assertNotNull(actions.findActor(button), where + ": " + button);
        Label note = actions.findActor(LetterNotes.NOTE_PREFIX + button);
        assertNotNull(note, where + ": consequence under " + button);
        String text = note.getText().toString();
        assertFalse(text.isBlank() || text.startsWith("uxp15_") || text.contains("{") || text.contains("???"),
                where + ": " + text);
    }

    @Test
    void handoverButtonsHaveConsequences() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                VisTable actions = HandoverLetterActions.of(save, letter, () -> {
                });
                place(stage, size, actions);
                assertFits(stage, actions, where("handover", size));
                noteOf(actions, HandoverLetterActions.BUTTON_NAME + Handover.ACCEPT, where("handover", size));
                noteOf(actions, HandoverLetterActions.BUTTON_NAME + Handover.REFUSE, where("handover", size));
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void petitionAndAskNotesNeverLeakRawKeys() {
        for (SupportersPetitions.Answer a : new SupportersPetitions.Answer[] { SupportersPetitions.Answer.HEAR,
                SupportersPetitions.Answer.PROMISE, SupportersPetitions.Answer.STAND }) {
            String text = PetitionLetterActions.consequence(a);
            assertFalse(text.startsWith("uxp15_") || text.contains("???"), a + ": " + text);
        }
        for (String key : new String[] { "uxp15_ask_up", "uxp15_ask_down", "uxp15_ask_flat", "uxp15_doctor_note",
                "uxp15_charity_accept", "uxp15_charity_decline", "uxp15_cup_enter", "uxp15_cup_decline" }) {
            String text = LanguageModLoader.getValue(key);
            assertTrue(text != null && !text.startsWith("uxp15_") && !text.contains("???") && !text.isBlank(),
                    key + ": " + text);
        }
    }
}

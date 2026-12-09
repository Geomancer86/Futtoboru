package com.rndmodgames.futtoboru.tables.inbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.club.ClubRoles;
import com.rndmodgames.futtoboru.engine.club.Handover;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/**
 * MGR-07 (D46 headless): the handover letter's choice (Accept the post / Decline) builds and fits at 1280x720 and
 * 960x540; Decline goes through the engine and the rebuilt letter names the man appointed; another letter gets none.
 */
@Tag("slow")
class HandoverLetterLayoutTest extends ScreenHarness {

    private static final float[][] FIT_SIZES = { { 1280, 720, 1 }, { 960, 540, 1 } };

    private SaveGame save;
    private Club mine;
    private Message letter;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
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

    @Test
    void theChoiceFitsAndDeclineIsRecorded() {
        for (float[] size : FIT_SIZES) {
            Stage stage = stage();
            try {
                VisTable actions = HandoverLetterActions.of(save, letter, () -> {
                });
                assertNotNull(actions);
                place(stage, size, actions);
                assertFits(stage, actions, where("handover letter", size));
                assertNotNull(actions.findActor(HandoverLetterActions.BUTTON_NAME + Handover.ACCEPT));
                assertNotNull(actions.findActor(HandoverLetterActions.BUTTON_NAME + Handover.REFUSE));
                assertTrue(text(actions).contains("Accept the post"), text(actions));
            } finally {
                stage.dispose();
            }
        }
        Stage stage = stage();
        try {
            VisTable actions = HandoverLetterActions.of(save, letter, () -> {
            });
            place(stage, FIT_SIZES[1], actions);
            press((Button) actions.findActor(HandoverLetterActions.BUTTON_NAME + Handover.REFUSE));
            assertEquals(Handover.REFUSE, Handover.answerOf(save, letter));
            VisTable done = HandoverLetterActions.of(save, letter, () -> {
            });
            place(stage, FIT_SIZES[1], done);
            assertFits(stage, done, where("handover answered", FIT_SIZES[1]));
            assertNotNull(done.findActor(HandoverLetterActions.DONE_NAME));
            assertNull(done.findActor(HandoverLetterActions.BUTTON_NAME + Handover.ACCEPT));
            String name = Handover.appointedOf(save, mine).getLastname();
            assertTrue(text(done).contains(name), text(done));
        } finally {
            stage.dispose();
        }
        Message other = new Message();
        other.setMessageType("LEAGUE_COMPLETE");
        assertNull(HandoverLetterActions.of(save, other, null));
    }
}

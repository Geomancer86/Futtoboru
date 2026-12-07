package com.rndmodgames.futtoboru.tables.inbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.era.ClubDissolution;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/**
 * ER66-08 (D46 headless): the creditors' letter's choice (Pay the price and keep the club / Let it go) builds and fits
 * at 1280x720 and 960x540; Pay is recorded, Let it go ends the tenure; another letter gets no actions.
 */
@Tag("slow")
class ClubRescueLetterLayoutTest extends ScreenHarness {

    private static final float[][] FIT_SIZES = { { 1280, 720, 1 }, { 960, 540, 1 } };
    private static final String BASELINE = "{\"date\":\"1888-09-08\",\"parameters\":{\"rules\":{\"x\":1}}}";

    private SaveGame save;
    private Club mine;
    private EraProfile era;
    private Message letter;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
        era = EraProfile.parse(BASELINE, List.of("[{\"id\":\"test-fold\",\"kind\":\"authority\",\"authority\":\"press\","
                + "\"announced\":\"1895-06-07\",\"effective\":\"1895-06-07\",\"effects\":[],\"clubOps\":[{\"op\":"
                + "\"club.dissolved\",\"club\":\"" + mine.getDataId() + "\",\"rescue\":{\"letter\":\"1895-04-03\","
                + "\"cost\":40000}}],\"message\":{\"key\":\"era.scotland-1967-third-lanark\"}}]"));
        save.setGameDate(LocalDate.of(1895, 4, 3).atTime(12, 0));
        ClubDissolution.daily(save, LocalDate.of(1895, 4, 3), era, application.getGameEngine().getMessageManager(), null);
        for (Message m : save.getAllMessages()) {
            if (ClubDissolution.MSG_RESCUE.equals(m.getMessageType())) {
                letter = m;
            }
        }
        assertNotNull(letter, "the creditors' letter arrived");
    }

    @Test
    void theChoiceFitsAndLettingGoEndsTheTenure() {
        for (float[] size : FIT_SIZES) {
            Stage stage = stage();
            try {
                VisTable actions = ClubRescueActions.of(save, era, letter, null, () -> {
                });
                assertNotNull(actions);
                place(stage, size, actions);
                assertFits(stage, actions, where("club rescue letter", size));
                assertNotNull(actions.findActor(ClubRescueActions.BUTTON_NAME + ClubRescueActions.ACCEPT));
                assertNotNull(actions.findActor(ClubRescueActions.BUTTON_NAME + ClubRescueActions.REFUSE));
                assertTrue(text(actions).contains("Pay the price and keep the club"), text(actions));
            } finally {
                stage.dispose();
            }
        }
        assertTrue(letter.getPlainTextMessage().contains("debts stand at"), letter.getPlainTextMessage());
        Stage stage = stage();
        try {
            VisTable actions = ClubRescueActions.of(save, era, letter, null, () -> {
            });
            place(stage, FIT_SIZES[1], actions);
            press((Button) actions.findActor(ClubRescueActions.BUTTON_NAME + ClubRescueActions.REFUSE));
            assertEquals(ClubDissolution.REFUSED, ClubDissolution.answerOf(save, letter));
            assertNull(save.getOwner().getCurrentClubId(), "he has left his post");
            VisTable done = ClubRescueActions.of(save, era, letter, null, () -> {
            });
            place(stage, FIT_SIZES[1], done);
            assertFits(stage, done, where("club rescue answered", FIT_SIZES[1]));
            assertNotNull(done.findActor(ClubRescueActions.DONE_NAME));
            assertNull(done.findActor(ClubRescueActions.BUTTON_NAME + ClubRescueActions.ACCEPT));
        } finally {
            stage.dispose();
        }
        Message other = new Message();
        other.setMessageType("LEAGUE_COMPLETE");
        assertNull(ClubRescueActions.of(save, era, other, null, null));
    }

    @Test
    void payingKeepsTheClub() {
        Stage stage = stage();
        try {
            VisTable actions = ClubRescueActions.of(save, era, letter, null, () -> {
            });
            place(stage, FIT_SIZES[0], actions);
            press((Button) actions.findActor(ClubRescueActions.BUTTON_NAME + ClubRescueActions.ACCEPT));
            assertEquals(ClubDissolution.RESCUED, ClubDissolution.answerOf(save, letter));
            assertEquals(mine.getId(), save.getOwner().getCurrentClubId());
        } finally {
            stage.dispose();
        }
    }
}

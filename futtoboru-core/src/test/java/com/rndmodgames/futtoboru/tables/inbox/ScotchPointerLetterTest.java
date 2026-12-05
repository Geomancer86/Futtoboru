package com.rndmodgames.futtoboru.tables.inbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.recruitment.ScotchProfessors;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SCOT-PRO2, headless: the committee's letter pointing at the Scots opens in the inbox inside the viewport, its button
 * reads "Look at the Scots" and a click follows the letter's link (Candidates on a Scottish region).
 */
@Tag("slow")
class ScotchPointerLetterTest extends ScreenHarness {

    @Test
    void theLetterFitsAndItsButtonOpensTheScots() {
        application.setSeed(1888L);
        SaveGame save = NewGameFixture.newGame(application);
        Club mine = save.getCurrentClub();
        mine.setClubBalance(new BigDecimal("200"));
        LocalDateTime aug = LocalDateTime.of(1890, 8, 4, 4, 0);
        save.setGameDate(aug);
        Message letter = ScotchProfessors.pointer(save, aug);
        assertNotNull(letter, "the pointer letter for an English club in August 1890");
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                InboxScreenTable screen = new InboxScreenTable(application);
                place(stage, size, screen);
                screen.updateDynamicComponents();
                List<Message> opened = new ArrayList<>();
                screen.setActionHandler(opened::add);
                screen.openLetter(letter);
                settle(stage);
                String where = where("scotch pointer letter", size);
                TextButton action = screen.findActor("inbox-action");
                assertNotNull(action, where + ": the letter links somewhere");
                assertEquals(LanguageModLoader.getValue("scotpro2_letter_button"), action.getText().toString(), where);
                assertFits(stage, screen, where);
                press(action);
                assertEquals(List.of(letter), opened, where + ": the click follows the link");
                assertEquals(ScotchProfessors.scottishRegion(), opened.get(0).getActionData(), where);
            } finally {
                stage.dispose();
            }
        }
    }
}

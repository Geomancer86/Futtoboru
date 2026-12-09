package com.rndmodgames.futtoboru.tables.inbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.cup.ContinentalPress;
import com.rndmodgames.futtoboru.engine.cup.ContinentalPressTests;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * CONT-15 (D46 headless): the block under a continental entry letter (competition, why, field) and under a draw
 * letter (the opponent's card: club, country, strength as a word with stars, last season's honours, the legs) builds
 * and fits at 1280x720 and 960x540; another letter gets none.
 */
class ContinentalLetterCardLayoutTest extends ScreenHarness {

    private static final float[][] FIT_SIZES = { { 1280, 720, 1 }, { 960, 540, 1 } };

    private SaveGame save;

    @BeforeEach
    void career() throws Exception {
        save = ContinentalPressTests.foreignTieCareer();
    }

    @AfterEach
    void release() {
        ContinentalPressTests.release();
    }

    private Message letter(String type) {
        for (Message m : save.getAllMessages()) {
            if (type.equals(m.getMessageType())) {
                return m;
            }
        }
        return null;
    }

    @Test
    void theEntryAndDrawLettersFit() {
        for (String type : ContinentalPressTests.CARD_LETTERS) {
            Message m = letter(type);
            assertNotNull(m, type);
            for (float[] size : FIT_SIZES) {
                Stage stage = stage();
                try {
                    VisTable card = ContinentalLetterCard.of(save, m);
                    assertNotNull(card, type);
                    place(stage, size, card);
                    assertFits(stage, card, where(type, size));
                } finally {
                    stage.dispose();
                }
            }
        }
        VisTable entry = ContinentalLetterCard.of(save, letter(ContinentalPress.MSG_ENTRY));
        assertNotNull(entry.findActor("cont-entry-why"));
        assertTrue(text(entry).contains(ContinentalPress.whyOf(letter(ContinentalPress.MSG_ENTRY))), text(entry));

        Message draw = letter(ContinentalPress.MSG_DRAW);
        VisTable card = ContinentalLetterCard.of(save, draw);
        for (String name : new String[] { "cont-opponent-name", "cont-opponent-country", "cont-opponent-strength",
                "cont-opponent-honours", "cont-opponent-legs" }) {
            assertNotNull(card.findActor(name), name);
        }
        PerceptionStars.Rating stars = ContinentalLetterCard.stars(save, draw);
        assertTrue(stars.seen(), "the strength is a word with stars (D46)");

        Message other = new Message();
        other.setMessageType("LEAGUE_COMPLETE");
        assertNull(ContinentalLetterCard.of(save, other));
        assertEquals(1, save.getAllMessages().stream()
                .filter(m -> ContinentalPress.MSG_DRAW.equals(m.getMessageType())).count());
    }
}

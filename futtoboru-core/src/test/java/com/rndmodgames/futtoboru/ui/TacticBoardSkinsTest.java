package com.rndmodgames.futtoboru.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.PreferencesManager;

/** TB-11: the board skins come from data; the default is the pitch with today's colours; a pick is kept. */
class TacticBoardSkinsTest {

    @BeforeAll
    static void memoryPrefs() {
        System.setProperty(PreferencesManager.MEMORY_PROPERTY, "true");
    }

    @Test
    void shippedFileHoldsPitchChalkboardAndMagneticBoard() {
        TacticBoardSkins skins = TacticBoardSkins.shipped();
        for (String id : new String[] { "pitch", "chalkboard", "magnetic" }) {
            assertNotNull(skins.byId(id), id);
        }
        assertEquals("tb_skin_chalkboard", skins.byId("chalkboard").nameKey());
        assertNotNull(skins.byId("magnetic").stripes());
    }

    @Test
    void theEraPicksTheDefaultSkinFromData() {
        TacticBoardSkins skins = TacticBoardSkins.shipped();
        assertEquals("pitch", skins.forEra(null).id());
        assertEquals("chalkboard", skins.forEra(LocalDate.of(1888, 9, 8)).id());
        assertEquals("chalkboard", skins.forEra(LocalDate.of(1939, 12, 31)).id());
        assertEquals("pitch", skins.forEra(LocalDate.of(1950, 1, 1)).id());
        assertEquals("magnetic", skins.forEra(LocalDate.of(1965, 8, 21)).id());
        assertEquals("magnetic", skins.forEra(LocalDate.of(2000, 1, 1)).id());
    }

    @Test
    void thePitchSkinKeepsTodaysColoursAndTheNewFieldsAreRead() {
        TacticBoardSkins.Skin s = TacticBoardSkins.shipped().byId("pitch");
        assertEquals("pitch.grass", s.ground().token());
        assertEquals(0.55f, s.groundScale(), 0f);
        assertEquals("pitch.line", s.line().token());
        assertNull(s.discFill());
        assertNotNull(s.runoff());
        assertEquals(12, s.stripes().count());
        assertTrue(TacticBoardSkins.shipped().byId("chalkboard").chalk());
        assertTrue(TacticBoardSkins.shipped().byId("magnetic").frame());
        assertTrue(!TacticBoardSkins.shipped().byId("pitch").chalk());
    }

    @Test
    void aDatedRowPicksTheLatestSkinOnOrBeforeTheDay() {
        TacticBoardSkins skins = TacticBoardSkins.parse("{\"skins\":[{\"id\":\"pitch\",\"nameKey\":\"a\","
                + "\"ground\":\"#102030\",\"line\":\"#FFFFFF\",\"discRim\":\"#FFFFFF\",\"labelPlace\":\"#FFFFFF\","
                + "\"labelMan\":\"#FFFFFF\",\"labelRole\":\"#FFFFFF\"},{\"id\":\"b\",\"nameKey\":\"b\","
                + "\"ground\":\"#000000\",\"line\":\"#FFFFFF\",\"discRim\":\"#FFFFFF\",\"labelPlace\":\"#FFFFFF\","
                + "\"labelMan\":\"#FFFFFF\",\"labelRole\":\"#FFFFFF\"}],\"eras\":[{\"from\":\"1900-01-01\","
                + "\"skin\":\"pitch\"},{\"from\":\"1950-01-01\",\"skin\":\"b\"}]}");
        assertEquals("pitch", skins.forEra(LocalDate.of(1949, 12, 31)).id());
        assertEquals("b", skins.forEra(LocalDate.of(1950, 1, 1)).id());
        assertEquals("pitch", skins.forEra(LocalDate.of(1800, 1, 1)).id());
    }

    @Test
    void aPickedSkinIsKeptAndAnUnknownOneFallsBackToTheEra() {
        TacticBoardSkins skins = TacticBoardSkins.shipped();
        LocalDate day = LocalDate.of(1965, 8, 21);
        assertNull(TacticBoardSkins.savedPick());
        TacticBoardSkins.savePick("chalkboard");
        assertEquals("chalkboard", TacticBoardSkins.savedPick());
        assertEquals("chalkboard", skins.choose(TacticBoardSkins.savedPick(), day).id());
        TacticBoardSkins.savePick("nonsense");
        assertEquals("magnetic", skins.choose(TacticBoardSkins.savedPick(), day).id());
        TacticBoardSkins.savePick(null);
        assertNull(TacticBoardSkins.savedPick());
        assertTrue(skins.choose(null, null).id().equals("pitch"));
    }
}

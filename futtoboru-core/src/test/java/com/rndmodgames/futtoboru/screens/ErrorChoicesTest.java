package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

/** POL-12a: the states of the error screen's autosave button. */
class ErrorChoicesTest {

    private static final LocalDateTime DATE = LocalDateTime.of(1965, 8, 21, 15, 0);

    @Test
    void anAutosaveIsOfferedWithItsDate() {
        ErrorChoices c = ErrorChoices.of(true, DATE, false);
        assertTrue(c.autosaveEnabled());
        assertEquals(DATE, c.date());
        assertTrue(ErrorScreen.why(c).contains(com.rndmodgames.localization.GameFormat.weekdayDate(DATE)), ErrorScreen.why(c));
    }

    @Test
    void noAutosaveSwitchesTheButtonOffWithAReason() {
        ErrorChoices c = ErrorChoices.of(false, DATE, false);
        assertFalse(c.autosaveEnabled());
        assertEquals(ErrorChoices.Autosave.MISSING, c.autosave());
    }

    @Test
    void anErrorDuringTheAutosavesOwnLoadSwitchesItOff() {
        File autosave = new File("saves/autosave.json.gz");
        ErrorChoices.loadStarted(autosave);
        assertTrue(ErrorChoices.crashedLoading(autosave));
        assertFalse(ErrorChoices.crashedLoading(new File("saves/other.json.gz")));
        ErrorChoices c = ErrorChoices.of(true, DATE, ErrorChoices.crashedLoading(autosave));
        assertFalse(c.autosaveEnabled());
        assertEquals(ErrorChoices.Autosave.FAILED_ITS_OWN_LOAD, c.autosave());
        ErrorChoices.reset();
        assertFalse(ErrorChoices.crashedLoading(autosave));
    }

    @Test
    void aLoadThatSurvivesItsFramesIsForgotten() {
        File autosave = new File("saves/autosave.json.gz");
        ErrorChoices.loadStarted(autosave);
        for (int i = 0; i < 130; i++) {
            ErrorChoices.frameSurvived();
        }
        assertFalse(ErrorChoices.crashedLoading(autosave));
    }
}

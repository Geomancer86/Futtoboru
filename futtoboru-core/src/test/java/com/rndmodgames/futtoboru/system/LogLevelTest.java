package com.rndmodgames.futtoboru.system;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** PT-B06: the game's log file takes WARN and above, unless the run is verbose. */
class LogLevelTest {

    @Test
    void playersGetWarnAndErrorOnly() {
        assertFalse(LogFile.accepts("INFO", false));
        assertFalse(LogFile.accepts("DEBUG", false));
        assertTrue(LogFile.accepts("WARN", false));
        assertTrue(LogFile.accepts("ERROR", false));
    }

    @Test
    void verboseRunsGetEverything() {
        assertTrue(LogFile.accepts("INFO", true));
        assertTrue(LogFile.accepts("DEBUG", true));
    }
}

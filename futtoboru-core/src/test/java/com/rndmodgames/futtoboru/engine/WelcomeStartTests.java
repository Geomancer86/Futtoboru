package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

/** REV-SCO65: the league welcome names the first fixture's day (Wed 25 Aug 1965), not the calendar's Saturday. */
class WelcomeStartTests {

    @Test
    void welcomeNamesTheFirstFixtureDay() {
        LocalDateTime sat = LocalDateTime.of(1965, 8, 28, 15, 0);
        LocalDateTime wed = LocalDateTime.of(1965, 8, 25, 15, 0);
        LocalDateTime today = LocalDateTime.of(1965, 4, 1, 4, 0);
        assertEquals(wed, ScriptsManager.welcomeStart(sat, wed, today));
        assertEquals(sat, ScriptsManager.welcomeStart(sat, null, today));
    }
}

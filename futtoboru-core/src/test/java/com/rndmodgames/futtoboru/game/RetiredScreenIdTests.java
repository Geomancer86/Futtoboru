package com.rndmodgames.futtoboru.game;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** E-21m: retired and unknown screen ids fall back to the main menu, never a blank screen. */
public class RetiredScreenIdTests {

    @Test
    void retiredAndUnknownIdsAreNotLive() {
        assertFalse(Futtoboru.isLiveScreen(Futtoboru.MATCH_ENGINE_DEBUG_SCREEN));
        assertFalse(Futtoboru.isLiveScreen(Futtoboru.MATCH_ENGINE_SCREEN));
        assertFalse(Futtoboru.isLiveScreen(-1));
        assertFalse(Futtoboru.isLiveScreen(9999));
    }

    @Test
    void liveIdsStayLive() {
        assertTrue(Futtoboru.isLiveScreen(Futtoboru.MENU_SCREEN));
        assertTrue(Futtoboru.isLiveScreen(Futtoboru.GAME_SCREEN));
        assertTrue(Futtoboru.isLiveScreen(Futtoboru.SETTINGS_SCREEN));
    }
}

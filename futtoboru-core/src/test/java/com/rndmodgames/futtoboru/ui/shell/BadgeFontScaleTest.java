package com.rndmodgames.futtoboru.ui.shell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** U-20 polish: club initials that would overflow the round badge ("WBA") are drawn smaller; short ones keep size. */
class BadgeFontScaleTest {

    @Test
    void initialsThatFitKeepTheirSize() {
        assertEquals(1f, ShellSkin.badgeFontScale(20f, 34f), 1e-6);
        assertEquals(1f, ShellSkin.badgeFontScale(34f * ShellSkin.BADGE_TEXT_SHARE, 34f), 1e-6);
        assertEquals(1f, ShellSkin.badgeFontScale(0f, 34f), 1e-6);
    }

    @Test
    void wideInitialsShrinkToTheRoomInsideTheRing() {
        float scale = ShellSkin.badgeFontScale(32f, 34f);
        assertTrue(scale < 1f);
        assertEquals(34f * ShellSkin.BADGE_TEXT_SHARE, 32f * scale, 1e-4);
    }

    @Test
    void neverBelowHalf() {
        assertEquals(0.5f, ShellSkin.badgeFontScale(500f, 34f), 1e-6);
    }
}

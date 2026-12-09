package com.rndmodgames.futtoboru.ui.shell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/** U-20d: the settings window's pending values, apart from the widgets (headless) */
class PendingSettingsTest {

    private static PendingSettings model() {
        return new PendingSettings()
                .add("display", "window_mode", "windowed", "fullscreen")
                .add("display", "resolution", "1280x720", "1280x720")
                .add("look", "theme", "pavilion", "pavilion")
                .add("look", "reduce_motion", "false", null);
    }

    @Test
    void aChangeIsPendingUntilCommitted() {
        PendingSettings m = model();
        assertEquals(0, m.pendingCount());

        m.set("theme", "ledger");
        m.set("resolution", "1920x1080");
        assertEquals(2, m.pendingCount());
        assertEquals(List.of("resolution", "theme"), m.pendingKeys(), "in the order they were added");
        assertEquals("pavilion", m.saved("theme"));
        assertEquals("ledger", m.get("theme"));

        m.commit("theme");
        assertEquals("ledger", m.saved("theme"));
        assertEquals(List.of("resolution"), m.pendingKeys());
    }

    @Test
    void settingTheValueInUseAgainIsNotAChange() {
        PendingSettings m = model();
        m.set("theme", "ledger");
        m.set("theme", "pavilion");
        assertEquals(0, m.pendingCount());
    }

    @Test
    void theDotFollowsTheDefaultNotTheValueInUse() {
        PendingSettings m = model();
        assertTrue(m.isChanged("window_mode"), "fullscreen in use, windowed is the default");
        assertFalse(m.isPending("window_mode"));
        assertFalse(m.isChanged("reduce_motion"), "no value in use counts as the default");
        assertTrue(m.tabChanged("display"));
        assertFalse(m.tabChanged("look"));
    }

    @Test
    void restoreTabShowsTheDefaultsOfThatTabOnly() {
        PendingSettings m = model();
        m.set("theme", "broadsheet");
        m.restoreTab("display");
        assertEquals("windowed", m.get("window_mode"));
        assertTrue(m.isPending("window_mode"), "restored defaults wait for Apply too");
        assertEquals("broadsheet", m.get("theme"), "other tabs keep their values");
        assertFalse(m.tabChanged("display"));
    }

    @Test
    void discardShowsTheValuesInUse() {
        PendingSettings m = model();
        m.set("theme", "broadsheet");
        m.set("window_mode", "windowed");
        m.discard();
        assertEquals(0, m.pendingCount());
        assertEquals("fullscreen", m.get("window_mode"));
    }

    @Test
    void revertPutsTheOldValueInUseAndOnShow() {
        PendingSettings m = model();
        m.set("window_mode", "windowed");
        m.commit("window_mode");
        m.revert("window_mode", "fullscreen");
        assertEquals("fullscreen", m.saved("window_mode"));
        assertEquals("fullscreen", m.get("window_mode"));
        assertEquals(0, m.pendingCount());
    }

    @Test
    void unknownKeyFails() {
        assertThrows(IllegalArgumentException.class, () -> model().get("vsync"));
    }

    @Test
    void tabsGoRoundTheEnds() {
        assertEquals(1, PendingSettings.nextTab(0, 1, 4));
        assertEquals(0, PendingSettings.nextTab(3, 1, 4));
        assertEquals(3, PendingSettings.nextTab(0, -1, 4));
        assertEquals(0, PendingSettings.nextTab(0, 1, 0));
    }

    @Test
    void countdownShowsWholeSecondsAndRunsOut() {
        PendingSettings.Countdown c = new PendingSettings.Countdown(15);
        assertEquals(15, c.secondsLeft());
        assertFalse(c.advance(0.4f));
        assertEquals(15, c.secondsLeft(), "14.6 s left shows 15");
        assertFalse(c.advance(13.7f));
        assertEquals(1, c.secondsLeft());
        assertTrue(c.advance(1f));
        assertEquals(0, c.secondsLeft());
    }
}

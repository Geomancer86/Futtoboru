package com.rndmodgames.futtoboru.ui.gfx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** CRAM-MATCH-UI: the saved Match settings reach the viewer's quality level and switches (G-1 included). */
class MatchGraphicsTest {

    @AfterEach
    void clearProperty() {
        System.clearProperty(GraphicsQuality.QUALITY_PROPERTY);
    }

    private static UnaryOperator<String> saved(String... pairs) {
        Map<String, String> m = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            m.put(MatchGraphics.prefKey(pairs[i]), pairs[i + 1]);
        }
        return m::get;
    }

    @Test
    void nothingSavedIsHighAndEverythingOn() {
        GraphicsQuality q = GraphicsQuality.load();
        assertEquals(GraphicsQuality.HIGH, MatchGraphics.apply(q, saved(), "NVIDIA GeForce"));
        for (String module : q.modules()) {
            assertTrue(q.on(module), module);
        }
    }

    @Test
    void autoDropsToLowOnASoftwareRendererButAChosenLevelWins() {
        GraphicsQuality q = GraphicsQuality.load();
        assertEquals(GraphicsQuality.LOW, MatchGraphics.apply(q, saved(), "llvmpipe (LLVM 15)"));
        assertEquals(GraphicsQuality.MEDIUM, MatchGraphics.apply(q, saved(MatchGraphics.QUALITY, "medium"), "llvmpipe"));
        assertEquals(GraphicsQuality.LOW, MatchGraphics.apply(q, saved(MatchGraphics.QUALITY, "low"), "GeForce"));
        assertEquals(GraphicsQuality.HIGH, MatchGraphics.apply(q, saved(MatchGraphics.QUALITY, "bogus"), null));
    }

    @Test
    void theCommandLineLevelStillWins() {
        System.setProperty(GraphicsQuality.QUALITY_PROPERTY, "medium");
        assertEquals(GraphicsQuality.MEDIUM,
                MatchGraphics.apply(GraphicsQuality.load(), saved(MatchGraphics.QUALITY, "low"), "llvmpipe"));
    }

    @Test
    void aSavedSwitchReachesItsModules() {
        GraphicsQuality q = GraphicsQuality.load();
        MatchGraphics.apply(q, saved(MatchGraphics.WEATHER, "false", MatchGraphics.GROUND, "false",
                MatchGraphics.SHADOWS, "false"), null);
        for (String module : new String[] { "weather", "fog", "touchline", "skyline", "smoke", "shadows" }) {
            assertFalse(q.switches().module(module), module);
            assertFalse(q.on(module), module);
        }
        assertTrue(q.on("crowd"));
        assertTrue(q.on("marks"));
        assertTrue(q.on("camera_fx"));
    }

    @Test
    void everySwitchNamesRealModules() {
        GraphicsQuality q = GraphicsQuality.load();
        for (String id : MatchGraphics.SWITCHES) {
            for (String module : MatchGraphics.modules(id)) {
                assertTrue(q.switches().hasSwitch(module), id + " -> " + module);
            }
        }
    }

    @Test
    void shakeNeedsTheSwitchOnAndReduceMotionOff() {
        assertTrue(MatchGraphics.shakeAllowed(saved(), false));
        assertFalse(MatchGraphics.shakeAllowed(saved(), true));
        assertFalse(MatchGraphics.shakeAllowed(saved(MatchGraphics.SHAKE, "false"), false));
    }

    @Test
    void cameraAndPixelSizeReadWithDefaults() {
        assertEquals(MatchGraphics.CLOSE, MatchGraphics.camera(null));
        assertEquals(MatchGraphics.WIDE, MatchGraphics.camera("wide"));
        assertEquals(0, MatchGraphics.magnification(null));
        assertEquals(0, MatchGraphics.magnification("9"));
        assertEquals(2, MatchGraphics.magnification("2"));
    }
}

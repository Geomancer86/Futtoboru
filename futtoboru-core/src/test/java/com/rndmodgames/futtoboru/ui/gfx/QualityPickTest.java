package com.rndmodgames.futtoboru.ui.gfx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.Test;

/** VIEW-QPICK: frame times to a quality level, the probe, the thresholds file, and how Auto uses the suggestion. */
class QualityPickTest {

    private static final QualityPick.Thresholds T = QualityPick.Thresholds.DEFAULTS;

    @Test
    void workTimePicksTheLevel() {
        assertEquals("ultra", QualityPick.pick(T, 1.0, 16.7));
        assertEquals("ultra", QualityPick.pick(T, 3.0, 16.7));
        assertEquals("high", QualityPick.pick(T, 3.1, 16.7));
        assertEquals("high", QualityPick.pick(T, 7.0, 16.7));
        assertEquals("medium", QualityPick.pick(T, 7.1, 16.7));
        assertEquals("medium", QualityPick.pick(T, 12.0, 16.7));
        assertEquals("low", QualityPick.pick(T, 12.1, 16.7));
    }

    @Test
    void aSlowDisplayRateCapsTheLevel() {
        assertEquals("medium", QualityPick.pick(T, 1.0, 30.0), "under 40 fps: medium at most");
        assertEquals("medium", QualityPick.pick(T, 9.0, 30.0));
        assertEquals("low", QualityPick.pick(T, 13.0, 30.0));
        assertEquals("low", QualityPick.pick(T, 1.0, 60.0), "under 20 fps: low");
    }

    @Test
    void theProbeWaitsOutTheWarmUpThenDecidesOnce() {
        List<String> stored = new ArrayList<>();
        QualityPick.Probe probe = new QualityPick.Probe(T, stored::add);
        for (int i = 0; i < T.warmupFrames(); i++) {
            probe.sample(0.0167, 40_000_000L); // slow warm-up frames are not counted
        }
        for (int i = 0; i < T.sampleFrames() - 1; i++) {
            probe.sample(0.0167, 5_000_000L);
            assertFalse(probe.done());
        }
        probe.sample(0.0167, 5_000_000L);
        assertTrue(probe.done());
        assertEquals("high", probe.result());
        probe.sample(0.0167, 40_000_000L);
        assertEquals(List.of("high"), stored, "stored once, later frames change nothing");
    }

    @Test
    void theProbeIgnoresHitchesAndUsesTheNinetiethPercentile() {
        QualityPick.Probe probe = new QualityPick.Probe(T, level -> {
        });
        for (int i = 0; i < T.warmupFrames(); i++) {
            probe.sample(0.0167, 1_000_000L);
        }
        int taken = 0;
        for (int i = 0; taken < T.sampleFrames(); i++) {
            if (i % 50 == 0) {
                probe.sample(1.5, 900_000_000L); // a loading hitch: skipped
                continue;
            }
            // 8 in 10 frames fast, 2 in 10 slow: the 90th percentile is the slow one
            probe.sample(0.0167, (taken % 10 < 8 ? 2_000_000L : 9_000_000L));
            taken++;
        }
        assertEquals("medium", probe.result());
    }

    @Test
    void noProbeWithoutARealWindow() {
        assertNull(QualityPick.firstOpen(GraphicsQuality.load()), "headless and the test run measure nothing");
    }

    @Test
    void theShippedThresholdsAreRead() {
        assertEquals(T, GraphicsQuality.load().autoPick());
    }

    @Test
    void thresholdsAreStrict() {
        String base = "{\"schemaVersion\":1,\"default\":\"high\",\"modules\":{},\"autoPick\":%s}";
        String good = "{\"warmupFrames\":10,\"sampleFrames\":50,\"workMs\":{\"ultra\":2,\"high\":5,\"medium\":9},"
                + "\"slowFrameMs\":25,\"lowFrameMs\":50}";
        assertEquals(2.0, GraphicsQuality.parse(base.formatted(good)).autoPick().ultraMs());
        assertThrows(IllegalArgumentException.class, () -> GraphicsQuality.parse(base.formatted(
                good.replace("\"ultra\":2", "\"ultra\":6"))), "ultra above high");
        assertThrows(IllegalArgumentException.class, () -> GraphicsQuality.parse(base.formatted(
                good.replace("\"slowFrameMs\":25,", ""))), "a missing field");
        assertThrows(IllegalArgumentException.class, () -> GraphicsQuality.parse(base.formatted(
                good.replace("\"lowFrameMs\"", "\"extra\":1,\"lowFrameMs\""))), "an unknown field");
    }

    @Test
    void autoFollowsTheSuggestionButTheChoiceAndTheRendererWin() {
        String key = MatchGraphics.prefKey(QualityPick.SUGGESTED);
        UnaryOperator<String> suggestedLow = k -> k.equals(key) ? "low" : null;
        GraphicsQuality q = GraphicsQuality.load();
        assertEquals("low", MatchGraphics.apply(q, suggestedLow, "GeForce"), "Auto uses the suggestion");

        GraphicsQuality ultra = GraphicsQuality.load();
        assertEquals("ultra", MatchGraphics.apply(ultra, k -> k.equals(key) ? "ultra" : null, "GeForce"));

        GraphicsQuality own = GraphicsQuality.load();
        UnaryOperator<String> chosen = k -> k.equals(key) ? "low" : k.equals(MatchGraphics.prefKey(MatchGraphics.QUALITY))
                ? "high" : null;
        assertEquals("high", MatchGraphics.apply(own, chosen, "GeForce"), "their own choice wins");

        GraphicsQuality cpu = GraphicsQuality.load();
        assertEquals("low", MatchGraphics.apply(cpu, k -> k.equals(key) ? "ultra" : null, "llvmpipe"),
                "a CPU renderer stays Low");

        GraphicsQuality none = GraphicsQuality.load();
        assertNotNull(MatchGraphics.apply(none, k -> k.equals(key) ? "" : null, "GeForce"));
        assertEquals("high", none.quality(), "an empty suggestion is none");
    }
}

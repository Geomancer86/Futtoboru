package com.rndmodgames.futtoboru.ui.gfx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

/** GFX-FALLBACK: why a Match setting is marked Reduced, at each tier, on a CPU renderer and with the kill flag. */
class GfxFallbackReasonTest {

    private static final String LLVMPIPE = "llvmpipe (LLVM 15.0.7, 256 bits)";

    private static GraphicsQuality at(String level, boolean forcedOff) {
        try (InputStream in = GraphicsQuality.class.getClassLoader().getResourceAsStream(GraphicsQuality.PATH)) {
            GraphicsQuality q = GraphicsQuality.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8), forcedOff);
            q.select(level);
            return q;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void highAndUltraReduceNothing() {
        for (String level : List.of(GraphicsQuality.HIGH, GraphicsQuality.ULTRA)) {
            GraphicsQuality q = at(level, false);
            for (String id : MatchGraphics.SWITCHES) {
                assertNull(GfxFallback.reason(q, id, true, false, null), level + " " + id);
            }
            assertNull(GfxFallback.lightReason(q, false, false, null), level);
        }
    }

    @Test
    void lowReducesEveryEffectThatHasALevel() {
        GraphicsQuality q = at(GraphicsQuality.LOW, false);
        for (String id : MatchGraphics.SWITCHES) {
            String expected = MatchGraphics.SHAKE.equals(id) ? null : GfxFallback.QUALITY;
            assertEquals(expected, GfxFallback.reason(q, id, true, false, null), id);
        }
        assertEquals(GfxFallback.QUALITY, GfxFallback.lightReason(q, false, false, null), "no light map at low");
        assertEquals(GraphicsQuality.LOW, q.quality(), "asking never changes the level");
    }

    @Test
    void mediumReducesCrowdWeatherShadowsWearAndGround() {
        GraphicsQuality q = at(GraphicsQuality.MEDIUM, false);
        for (String id : List.of(MatchGraphics.CROWD, MatchGraphics.WEATHER, MatchGraphics.SHADOWS, MatchGraphics.MARKS,
                MatchGraphics.GROUND)) {
            assertEquals(GfxFallback.QUALITY, GfxFallback.reason(q, id, true, false, null), id);
        }
        for (String id : List.of(MatchGraphics.SHAKE, MatchGraphics.BALL_AIDS, MatchGraphics.CARRIER_RING,
                MatchGraphics.PLATE)) {
            assertNull(GfxFallback.reason(q, id, true, false, null), id);
        }
    }

    @Test
    void autoOnACpuRendererSaysWhy() {
        GraphicsQuality q = at(GraphicsQuality.HIGH, false);
        assertEquals(GraphicsQuality.LOW, MatchGraphics.apply(q, key -> null, LLVMPIPE), "Auto on llvmpipe is Low");
        assertEquals(GfxFallback.SOFTWARE, GfxFallback.reason(q, MatchGraphics.CROWD, true, true, LLVMPIPE));
        assertEquals(GfxFallback.SOFTWARE, GfxFallback.lightReason(q, false, true, LLVMPIPE));
        // Low chosen by hand: the level is the reason, not the card
        assertEquals(GfxFallback.QUALITY, GfxFallback.reason(q, MatchGraphics.CROWD, true, false, LLVMPIPE));
        assertEquals(GfxFallback.QUALITY, GfxFallback.reason(q, MatchGraphics.CROWD, true, true, "GeForce RTX"));
    }

    @Test
    void aSwitchThePlayerTurnedOffIsAChoiceNotAReduction() {
        GraphicsQuality q = at(GraphicsQuality.LOW, false);
        assertNull(GfxFallback.reason(q, MatchGraphics.CROWD, false, false, null));
    }

    @Test
    void theKillFlagAndABrokenLightMapAreNamed() {
        GraphicsQuality off = at(GraphicsQuality.HIGH, true);
        for (String id : MatchGraphics.SWITCHES) {
            assertEquals(GfxFallback.FORCED, GfxFallback.reason(off, id, true, false, null), id);
            assertEquals(GfxFallback.FORCED, GfxFallback.reason(off, id, false, false, null), id);
        }
        assertEquals(GfxFallback.FORCED, GfxFallback.lightReason(off, true, false, null));
        assertEquals(GfxFallback.LIGHT_FAILED, GfxFallback.lightReason(at(GraphicsQuality.HIGH, false), true, false,
                null));
    }
}

package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/** FUT-03 C-12 (cloud shadows follow the sim wind, high tier only) and E-04 (the town's lamps at dusk). */
class SkyLampsCloudsTest {

    private static ViewFrame cloudy(String level) {
        long seed = 0;
        while (CloudPass.cover(seed, ViewWeather.Kind.CLEAR, 0) <= 0) {
            seed++;
        }
        ViewFrame frame = new ViewFrame(GraphicsQuality.load());
        frame.quality().select(level);
        frame.setVfxSeed(seed);
        frame.setWetness(PitchConditions.DRY);
        frame.setSurface(Surface.DRY);
        frame.setTickSeconds(1.0 / 30);
        return frame;
    }

    @Test
    void cloudShadowsAreHighTierOnly() {
        for (String level : new String[] { GraphicsQuality.LOW, GraphicsQuality.MEDIUM }) {
            CloudPass pass = new CloudPass(cloudy(level));
            pass.update();
            assertEquals(0, pass.active(), level);
        }
        CloudPass high = new CloudPass(cloudy(GraphicsQuality.HIGH));
        high.update();
        assertTrue(high.active() > 0);
    }

    @Test
    void cloudsDriftWithTheSimWind() {
        ViewFrame frame = cloudy(GraphicsQuality.HIGH);
        frame.setWind(3, 0); // toward east
        CloudPass pass = new CloudPass(frame);
        pass.update();
        double x0 = pass.cloudX(0);
        double y0 = pass.cloudY(0);
        frame.begin(1.0 / 60, 1.0, 300);
        pass.update();
        double dx = pass.cloudX(0) - x0;
        assertTrue(dx > 0 || dx < -50, "drifts east (or wraps): " + dx);
        assertEquals(y0, pass.cloudY(0), 1e-9, "no cross drift in a wind along x");
    }

    @Test
    void lampsLightOneAfterAnotherAtDuskAndNeverByDay() {
        assertEquals(0, SkylineLamps.lit(10, 40, 0.1));
        assertEquals(1, SkylineLamps.lit(10, 40, 1.0));
        double first = SkylineLamps.lit(0, 40, 0.4);
        double last = SkylineLamps.lit(39, 40, 0.4);
        assertTrue(first > last, "the round starts at the first lamp");
        for (int n = 1; n < 40; n++) {
            assertTrue(SkylineLamps.lit(n, 40, 0.5) <= SkylineLamps.lit(n - 1, 40, 0.5));
        }
        LocalDateTime noon = LocalDateTime.of(1889, 6, 15, 12, 0);
        assertEquals(0, SkylineLamps.dusk(noon, 0, Double.NaN, Double.NaN), 1e-9);
        assertEquals(0, SkylineLamps.dusk(null, 0, Double.NaN, Double.NaN));
        LocalDateTime late = LocalDateTime.of(1889, 12, 14, 15, 45);
        assertTrue(SkylineLamps.dusk(late, 45 * 60, Double.NaN, Double.NaN) > SkylineLamps.FIRST_DUSK);
    }

    @Test
    void lampPlacementIsFixedAndInsideTheStrip() {
        for (int i = 0; i < SkylineLamps.MAX_LAMPS; i++) {
            int c = SkylineLamps.column(i, SkylineArt.WIDTH);
            assertTrue(c >= 0 && c < SkylineArt.WIDTH);
            assertEquals(c, SkylineLamps.column(i, SkylineArt.WIDTH));
            int h = SkylineLamps.height(i);
            assertTrue(h >= SkylineLamps.HEIGHT_MIN && h <= SkylineLamps.HEIGHT_MAX);
        }
    }
}

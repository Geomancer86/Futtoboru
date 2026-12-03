package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/** FUT-03 C-04: the light list, its budget per quality level and the no-GL fallback flag of the light map. */
class ViewLightsTest {

    private static final LocalDateTime DECEMBER = LocalDateTime.of(1888, 12, 22, 15, 0);

    @BeforeEach
    void startClean() {
        LightMap.setFailed(false);
    }

    @AfterEach
    void clearFlag() {
        LightMap.setFailed(false);
    }

    @Test
    void lampsAreDarkInDaylightAndComeUpWithTheDusk() {
        assertEquals(0, ViewLights.lampFade(0), 1e-9);
        assertEquals(0, ViewLights.lampFade(ViewLights.LAMP_DARKNESS), 1e-9);
        assertEquals(1, ViewLights.lampFade(1), 1e-9);
        double mid = ViewLights.lampFade(ViewLights.LAMP_DARKNESS + ViewLights.LAMP_RAMP / 2);
        assertEquals(0.5, mid, 1e-9);
        ViewLights l = new ViewLights();
        l.begin(32);
        l.addLamps(50, 30, 8, 0);
        assertEquals(0, l.size(), "no fade, no lamp");
        l.addLamps(50, 30, 8, 1);
        assertEquals(8, l.size());
        assertEquals(36, Math.abs(l.get(0, 1)), 1e-4, "a lamp behind a touchline");
        assertTrue(l.get(0, 3) > l.get(0, 5), "gaslight is warm: red over blue");
    }

    @Test
    void theListIsCappedAndRefusesLightsThatGiveNothing() {
        ViewLights l = new ViewLights();
        l.begin(2);
        assertTrue(l.add(0, 0, 5, 0xFFFFFF, 1, 0));
        assertFalse(l.add(1, 0, 0, 0xFFFFFF, 1, 0), "no reach");
        assertFalse(l.add(1, 0, 5, 0xFFFFFF, 0, 0), "no intensity");
        assertTrue(l.add(2, 0, 5, 0xFFFFFF, 1, 0));
        assertFalse(l.add(3, 0, 5, 0xFFFFFF, 1, 0), "over the cap");
        l.begin(1000);
        assertEquals(0, l.size());
        for (int i = 0; i < ViewLights.MAX + 5; i++) {
            l.add(i, 0, 5, 0xFFFFFF, 1, 0);
        }
        assertEquals(ViewLights.MAX, l.size(), "the hard limit holds");
    }

    @Test
    void flickerIsAFunctionOfTimeAndPlaceOnly() {
        ViewLights a = new ViewLights();
        ViewLights b = new ViewLights();
        a.begin(4);
        b.begin(4);
        a.add(3, 4, 9, ViewLights.GAS_RGB, 1, 0.12);
        b.add(3, 4, 9, ViewLights.GAS_RGB, 1, 0.12);
        for (double t = 0; t < 5; t += 0.37) {
            assertEquals(a.wave(0, t), b.wave(0, t), 0f);
            assertTrue(a.wave(0, t) >= 0.88f - 1e-6 && a.wave(0, t) <= 1f);
        }
        a.add(30, 4, 9, ViewLights.GAS_RGB, 1, 0);
        assertEquals(1f, a.wave(1, 2.5), 0f, "a steady light does not waver");
    }

    @Test
    void theMapKnobsFollowTheQualityLevel() {
        GraphicsQuality q = GraphicsQuality.load();
        q.select(GraphicsQuality.LOW);
        assertEquals(0, q.knob(LightPass.MODULE, LightPass.MAP_KNOB), "the light map is off at low");
        assertEquals(0, q.knob(LightPass.MODULE, LightPass.CAP_KNOB));
        float last = 0;
        for (String level : new String[] { GraphicsQuality.MEDIUM, GraphicsQuality.HIGH, GraphicsQuality.ULTRA }) {
            q.select(level);
            assertEquals(1, q.knob(LightPass.MODULE, LightPass.MAP_KNOB), level);
            float cap = q.knob(LightPass.MODULE, LightPass.CAP_KNOB);
            assertTrue(cap >= last && cap <= ViewLights.MAX, level + " cap " + cap);
            last = cap;
            assertTrue(q.knob(LightPass.MODULE, LightPass.RESOLUTION_KNOB) <= 0.5f);
        }
    }

    @Test
    void thePassCollectsLampsAtDuskAndNothingAtLowOrByDay() {
        GraphicsQuality q = GraphicsQuality.load();
        ViewFrame view = new ViewFrame(q);
        view.setDaylight(DECEMBER, Double.NaN, Double.NaN);
        view.setExhibition(true);
        LightPass pass = new LightPass(view);
        long fullTime = (long) (90 * 60 / view.tickSeconds());

        q.select(GraphicsQuality.HIGH);
        view.begin(0.016, 0, 0);
        pass.draw(null);
        assertEquals(0, pass.lights().size(), "kick-off is still light: no lamp");

        view.begin(0.016, 0, fullTime);
        pass.draw(null);
        assertTrue(pass.alpha() > 0.5);
        assertEquals(LightPass.LAMPS, pass.lights().size(), "the lamps are lit at full time");
        assertFalse(pass.mapDrawn(), "headless: no GL, no map, and that is not a failure");
        assertFalse(LightMap.failed());

        q.select(GraphicsQuality.LOW);
        view.begin(0.016, 0, fullTime);
        pass.draw(null);
        assertEquals(0, pass.lights().size(), "no light list at low");

        q.select(GraphicsQuality.MEDIUM);
        view.begin(0.016, 0, fullTime);
        pass.draw(null);
        assertEquals((int) q.knob(LightPass.MODULE, LightPass.CAP_KNOB), pass.lights().size(), "capped at medium");
    }

    @Test
    void anOrdinaryDuskHasNoPitchLampsAnExhibitionNightHas() {
        GraphicsQuality q = GraphicsQuality.load();
        q.select(GraphicsQuality.HIGH);
        ViewFrame view = new ViewFrame(q);
        view.setDaylight(DECEMBER, Double.NaN, Double.NaN);
        LightPass pass = new LightPass(view);
        view.begin(0.016, 0, (long) (90 * 60 / view.tickSeconds()));
        pass.draw(null);
        assertTrue(pass.alpha() > 0.5);
        assertEquals(0, pass.lights().size(), "ordinary dusk: no lamps, the flat wash stays");
        assertFalse(pass.mapDrawn());
        view.setExhibition(true);
        pass.draw(null);
        assertEquals(LightPass.LAMPS, pass.lights().size(), "exhibition dusk: lamps");
    }

    @Test
    void aMapThatCannotBeMadeIsRememberedAndTheMapSizeIsSane() {
        assertFalse(LightMap.failed());
        if (Gdx.gl == null) { // another test may have left a mock GL behind
            assertFalse(new LightMap().ready(64, 32), "no GL context here");
            assertFalse(LightMap.failed(), "no context is not a failure of the machine");
        }
        LightMap.setFailed(true);
        assertTrue(LightMap.failed());
        int[] s = LightMap.size(480, 270, 0.25);
        assertEquals(120, s[0]);
        assertEquals(68, s[1], 1);
        assertEquals(8, LightMap.size(1, 1, 0.25)[0], "never smaller than 8 px");
    }
}

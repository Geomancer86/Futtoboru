package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.ExhibitionPlan;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/** FUT-03 C-05 / C-07: the lamps of an exhibition night, their failures, four shadows and the moths. */
class ExhibitionLampsTest {

    private static final LocalDateTime SEPTEMBER = LocalDateTime.of(1888, 9, 26, 18, 30);
    private static final LocalDateTime DECEMBER = LocalDateTime.of(1888, 12, 22, 15, 0);

    private static ExhibitionPlan plan(String kind, int lamps) {
        return new ExhibitionPlan(kind, lamps, 100);
    }

    @Test
    void arcTowersStandOnTheCornersAndWellsLightsAlongTheTouchlines() {
        ExhibitionLamps l = new ExhibitionLamps();
        l.set(plan("arc-light", 4), 50, 30);
        assertEquals(4, l.size());
        for (int i = 0; i < 4; i++) {
            assertEquals(42.5, Math.abs(l.x(i)), 1e-9);
            assertTrue(Math.abs(l.y(i)) > 30, "behind the touchline");
        }
        assertTrue(l.spec().height() > 10, "a tower");
        l.set(plan("wells-light", 14), 50, 30);
        assertEquals(14, l.size());
        assertEquals(-50, l.x(0), 1e-9);
        assertEquals(50, l.x(12), 1e-9);
        assertTrue(l.spec().rgb() != ExhibitionLamps.spec("arc-light").rgb(), "each kind has its own light");
        assertEquals("default", ExhibitionLamps.spec("no-such-kind").id());
    }

    @Test
    void failuresDimTheLampsAsAClosedFormOfMatchTime() {
        ExhibitionPlan none = plan("arc-light", 4);
        assertEquals(1, ExhibitionLamps.level(none, 0, 3000), 0);
        ExhibitionPlan total = plan("arc-light", 4);
        total.setFailure(ExhibitionPlan.Failure.TOTAL, 40, 0);
        assertEquals(1, ExhibitionLamps.level(total, 2, 40 * 60 - 1), 0);
        assertEquals(0.5, ExhibitionLamps.level(total, 2, 40 * 60 + ExhibitionLamps.FADE_SECONDS / 2), 1e-9);
        assertEquals(0, ExhibitionLamps.level(total, 2, 41 * 60), 0);
        ExhibitionPlan partial = plan("wells-light", 14);
        partial.setFailure(ExhibitionPlan.Failure.PARTIAL, 30, 0b101);
        assertEquals(0, ExhibitionLamps.level(partial, 0, 35 * 60), 0);
        assertEquals(1, ExhibitionLamps.level(partial, 1, 35 * 60), 0);
        assertEquals(0, ExhibitionLamps.level(partial, 2, 35 * 60), 0);
        ExhibitionPlan flicker = plan("wells-light", 14);
        flicker.setFailure(ExhibitionPlan.Failure.FLICKER, 20, 0);
        double min = 1;
        for (double s = 20 * 60; s < 20 * 60 + 120; s += 0.17) {
            double v = ExhibitionLamps.level(flicker, 3, s);
            assertEquals(v, ExhibitionLamps.level(flicker, 3, s), 0, "deterministic");
            assertTrue(v > 0 && v <= 1);
            min = Math.min(min, v);
        }
        assertTrue(min < 0.7, "it visibly stutters");
        assertEquals(1, ExhibitionLamps.level(flicker, 3, 20 * 60 + ExhibitionLamps.FLICKER_SECONDS + 1), 0);
        assertEquals(1, ExhibitionLamps.level(flicker, 3, 10 * 60), 0);
    }

    @Test
    void theLightListFollowsThePlanAndItsFailure() {
        GraphicsQuality q = GraphicsQuality.load();
        q.select(GraphicsQuality.HIGH);
        ViewFrame view = new ViewFrame(q);
        view.setDaylight(DECEMBER, Double.NaN, Double.NaN);
        ExhibitionPlan p = plan("arc-light", 4);
        p.setFailure(ExhibitionPlan.Failure.PARTIAL, 20, 0b0011);
        view.setExhibitionPlan(p);
        LightPass pass = new LightPass(view);
        long full = (long) (90 * 60 / view.tickSeconds());
        view.begin(0.016, 0, 0);
        pass.draw(null);
        assertEquals(0, pass.lights().size(), "no lamp before the dusk");
        view.begin(0.016, 0, full);
        pass.draw(null);
        assertEquals(2, pass.lights().size(), "two arc lamps are out, the dark ones give nothing");
        assertEquals(ExhibitionLamps.spec("arc-light").rgb() >> 16, Math.round(pass.lights().get(0, 3) * 255), 1);
    }

    @Test
    void underFourArcTowersAManThrowsFourShadows() {
        ExhibitionLamps l = new ExhibitionLamps();
        l.set(plan("arc-light", 4), 50, 30);
        CastShadow.Lights lights = new CastShadow.Lights();
        ExhibitionLamps.Spec s = l.spec();
        for (int i = 0; i < l.size(); i++) {
            lights.addPoint(l.x(i), l.y(i), s.height(), s.intensity(), s.shadowReach(), 1);
        }
        int[] index = new int[4];
        double[] alpha = new double[4];
        assertEquals(4, lights.pick(0, 0, 4, index, alpha));
        double sum = 0;
        double[] ray = new double[4];
        for (int k = 0; k < 4; k++) {
            sum += alpha[k];
            assertTrue(lights.throwOf(index[k], 0, 0, 1.7, ray), "the lamp is above the head");
            assertTrue(ray[2] > 0);
        }
        assertTrue(sum <= CastShadow.A_MAX + 1e-9);
        assertEquals(1, lights.pick(0, 0, 1, index, alpha), "the lights knob limits the count");
    }

    @Test
    void mothsOrbitTheirLampsDeterministically() {
        VfxCatalog.Moths m = VfxCatalog.load().moths();
        double[] a = new double[4];
        double[] b = new double[4];
        double reach = m.orbitRadius() + 2 * m.wobble() / (2 * Math.PI * m.wobbleHz()) + 1e-6;
        for (double t = 0; t < 10; t += 0.31) {
            ExhibitionLamps.moth(m, 1, 2, 10, 20, 6, t, a);
            ExhibitionLamps.moth(m, 1, 2, 10, 20, 6, t, b);
            assertEquals(a[0], b[0], 0);
            assertEquals(a[2], b[2], 0);
            assertTrue(Math.hypot(a[0] - 10, a[1] - 20) < reach, "within reach of the lamp");
            assertTrue(a[3] >= 0 && a[3] <= 1);
        }
        ExhibitionLamps.moth(m, 1, 3, 10, 20, 6, 1, b);
        ExhibitionLamps.moth(m, 1, 2, 10, 20, 6, 1, a);
        assertTrue(a[0] != b[0] || a[1] != b[1], "each moth has its own path");
    }

    @Test
    void mothsShowOnMildClearExhibitionDuskOnly() {
        GraphicsQuality q = GraphicsQuality.load();
        q.select(GraphicsQuality.HIGH);
        ViewFrame view = new ViewFrame(q);
        view.setDaylight(SEPTEMBER, Double.NaN, Double.NaN);
        view.setExhibitionPlan(plan("arc-light", 4));
        ParticlePass.Emissive e = new ParticlePass.Emissive(view, new ParticlePass(view));
        long full = (long) (90 * 60 / view.tickSeconds());
        view.begin(0.016, 0, full);
        e.collectMoths();
        assertEquals(4 * 4, e.mothCount(), "four moths per lamp at high");
        q.select(GraphicsQuality.LOW);
        e.collectMoths();
        assertEquals(0, e.mothCount(), "none at low");
        q.select(GraphicsQuality.HIGH);
        view.setDaylight(LocalDateTime.of(1888, 9, 26, 14, 0), Double.NaN, Double.NaN);
        view.begin(0.016, 0, 0);
        e.collectMoths();
        assertEquals(0, e.mothCount(), "not by daylight");
        view.setDaylight(DECEMBER, Double.NaN, Double.NaN);
        view.begin(0.016, 0, full);
        e.collectMoths();
        assertEquals(0, e.mothCount(), "not in the cold months");
        view.setDaylight(SEPTEMBER, Double.NaN, Double.NaN);
        view.setExhibition(false);
        view.begin(0.016, 0, full);
        e.collectMoths();
        assertEquals(0, e.mothCount(), "no moths on an ordinary match");
    }

    @Test
    void aTotalFailurePutsTheMothsOut() {
        GraphicsQuality q = GraphicsQuality.load();
        q.select(GraphicsQuality.ULTRA);
        ViewFrame view = new ViewFrame(q);
        view.setDaylight(SEPTEMBER, Double.NaN, Double.NaN);
        ExhibitionPlan p = plan("arc-light", 4);
        p.setFailure(ExhibitionPlan.Failure.TOTAL, 30, 0);
        view.setExhibitionPlan(p);
        ParticlePass.Emissive e = new ParticlePass.Emissive(view, new ParticlePass(view));
        view.begin(0.016, 0, (long) (90 * 60 / view.tickSeconds()));
        e.collectMoths();
        assertEquals(0, e.mothCount());
    }
}

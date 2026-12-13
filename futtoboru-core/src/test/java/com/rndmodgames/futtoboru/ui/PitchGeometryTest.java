package com.rndmodgames.futtoboru.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.graphics.Pixmap;

/** TB-R1: the pitch's markings stand at their real proportions, scaled to the board; the chalk mask is seeded. */
class PitchGeometryTest {

    @Test
    void theBoxIsThePitchPlusItsRunOffAtRealProportions() {
        assertEquals(68f / 105f, PitchGeometry.WIDTH / PitchGeometry.LENGTH, 1e-6);
        assertEquals(76f, PitchGeometry.BOX_WIDTH, 0f);
        assertEquals(115f, PitchGeometry.BOX_LENGTH, 0f);
        assertEquals(40.32f / 16.5f, PitchGeometry.AREA_WIDTH / PitchGeometry.AREA_DEPTH, 1e-6);
        assertEquals(11f, PitchGeometry.SPOT, 0f);
        assertEquals(9.15f, PitchGeometry.CIRCLE, 0f);
    }

    @Test
    void thePitchFitsAnyBoxKeepingItsShapeAndStaysCentred() {
        for (float[] box : new float[][] { { 400, 606 }, { 520, 480 }, { 300, 900 }, { 1200, 1818 } }) {
            PitchGeometry.Fit f = PitchGeometry.fit(box[0], box[1]);
            assertEquals(68f / 105f, f.pitchW() / f.pitchH(), 1e-4, "shape in " + box[0] + "x" + box[1]);
            assertTrue(f.boxW() <= box[0] + 1e-3 && f.boxH() <= box[1] + 1e-3);
            assertEquals(box[0] / 2f, f.pitchX() + f.pitchW() / 2f, 1e-3, "centred across");
            assertEquals(box[1] / 2f, f.pitchY() + f.pitchH() / 2f, 1e-3, "centred along");
            assertEquals(f.scale() * 105f, f.y(105f) - f.y(0f), 1e-3);
        }
    }

    @Test
    void theSpotsOfTheShapeSpreadOverTheWholePitch() {
        PitchGeometry.Fit f = PitchGeometry.fit(400, 606);
        float keeper = PitchGeometry.yOfDepth(f, 0), front = PitchGeometry.yOfDepth(f, 1);
        float six = f.y(PitchGeometry.SIX_DEPTH), area = f.y(PitchGeometry.AREA_DEPTH), half = f.y(52.5f);
        assertTrue(keeper > f.y(0) && keeper < area, "the keeper stands in his own box");
        assertTrue(keeper > six, "and off his line");
        assertTrue(front > half && front < f.y(105f - PitchGeometry.AREA_DEPTH), "the front line is in their half, short of their box");
        assertEquals(f.pitchX() + f.pitchW() / 2f, PitchGeometry.xOfLateral(f, 0), 1e-3);
        assertTrue(PitchGeometry.xOfLateral(f, 1) < PitchGeometry.xOfLateral(f, 0), "positive lateral is the left");
        assertTrue(PitchGeometry.xOfLateral(f, -1) < f.pitchX() + f.pitchW());
    }

    @Test
    void theTextureIsBucketedAndCapped() {
        int[] a = PitchTexture.bucket(606), b = PitchTexture.bucket(620);
        assertEquals(a[1], 640);
        assertEquals(a[1], b[1], "a small resize stays in the bucket");
        assertEquals(76f / 115f, a[0] / (float) a[1], 0.01f);
        int[] huge = PitchTexture.bucket(100000);
        assertTrue((long) huge[0] * huge[1] <= PitchTexture.MAX_PIXELS);
    }

    @Test
    void theMarkingsLandWhereTheGeometrySaysAndEverySkinDrawsThem() {
        for (String id : new String[] { "pitch", "chalkboard", "magnetic" }) {
            TacticBoardSkins.Skin skin = TacticBoardSkins.shipped().byId(id);
            int w = 380, h = 575;
            Pixmap pm = PitchTexture.render(skin, w, h);
            try {
                PitchGeometry.Fit f = PitchGeometry.fit(w, h);
                int cx = Math.round(f.x(34f)), halfY = h - 1 - Math.round(f.y(52.5f));
                int ground = pm.getPixel(Math.round(f.x(10f)), Math.round(f.y(30f)) );
                // the halfway line, the centre circle's top and the penalty spot differ from the grass beside them
                assertNotEquals(pm.getPixel(Math.round(f.x(5f)), halfY), pm.getPixel(Math.round(f.x(5f)), halfY - 12), id + " halfway line");
                assertNotEquals(pm.getPixel(cx, h - 1 - Math.round(f.y(52.5f + 9.15f))), pm.getPixel(cx, h - 1 - Math.round(f.y(52.5f + 12f))), id + " centre circle");
                assertNotEquals(pm.getPixel(cx, h - 1 - Math.round(f.y(PitchGeometry.SPOT))), pm.getPixel(cx + 8, h - 1 - Math.round(f.y(PitchGeometry.SPOT))), id + " penalty spot");
                assertNotEquals(pm.getPixel(Math.round(f.x(34f - 20.16f)), h - 1 - Math.round(f.y(8f))), ground, id + " box side");
                // the run-off outside the pitch is not the pitch colour
                assertNotEquals(pm.getPixel(1, h / 2), pm.getPixel(Math.round(f.pitchX() + 3 * f.scale()), Math.round(f.y(20f))), id + " run-off");
            } finally {
                pm.dispose();
            }
        }
    }

    @Test
    void theChalkMaskIsSeededNotRandom() {
        for (int x = 0; x < 40; x++) {
            for (int y = 0; y < 40; y++) {
                assertEquals(PitchTexture.chalk(x, y), PitchTexture.chalk(x, y), 0f);
            }
        }
        float lo = 1, hi = 0;
        for (int x = 0; x < 60; x++) {
            float m = PitchTexture.chalk(x, 17);
            lo = Math.min(lo, m);
            hi = Math.max(hi, m);
        }
        assertTrue(lo < 0.6f && hi > 0.9f, "the chalk has gaps and solid runs");
        TacticBoardSkins.Skin skin = TacticBoardSkins.shipped().byId("chalkboard");
        Pixmap a = PitchTexture.render(skin, 190, 288), b = PitchTexture.render(skin, 190, 288);
        try {
            for (int i = 0; i < 190; i += 3) {
                assertEquals(a.getPixel(i, 144), b.getPixel(i, 144));
            }
        } finally {
            a.dispose();
            b.dispose();
        }
    }
}

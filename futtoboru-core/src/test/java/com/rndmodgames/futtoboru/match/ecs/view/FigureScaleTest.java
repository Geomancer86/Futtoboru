package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * VIEW-SCALE (E-21n part 2): through the camera projection, every figure at one pitch depth is drawn the same size
 * (players, officials, trainers, touchline people), within the modelled height spread; farther is smaller.
 */
class FigureScaleTest {

    /** Screen pixels per metre a figure is drawn at: texel size times the drawn sheet's pixels per metre. */
    private static double drawn(ViewCamera cam, double y, int maxSheet) {
        double p = cam.scale(y);
        int mag = cam.magnification();
        int sheet = SpriteScale.sheet(SpriteScale.choose(p, mag, maxSheet, cam.pixelsPerMetre()));
        return SpriteScale.figureSize(p, mag, maxSheet, cam.pixelsPerMetre()) * SpriteScale.BASE_PIXELS_PER_METRE * sheet;
    }

    /** The old trainer / touchline path: whole screen pixels per texel. */
    private static double drawnWholePixel(ViewCamera cam, double y, int maxSheet) {
        int choice = SpriteScale.choose(cam.scale(y), cam.magnification(), maxSheet, cam.pixelsPerMetre());
        return SpriteScale.drawnPixelsPerMetre(choice, cam.magnification()) * cam.magnification();
    }

    @Test
    void figuresAtOneDepthAreDrawnAlikeAndShrinkWithDepth() {
        for (int mag = 1; mag <= 3; mag++) {
            for (boolean wide : new boolean[] { false, true }) {
                ViewCamera cam = ViewCameraTest.camera();
                cam.setMagnification(mag);
                cam.setWide(wide);
                double last = Double.POSITIVE_INFINITY;
                for (double y = -cam.halfWidth() - 3; y <= cam.halfWidth() + 3; y += 0.05) {
                    double player = drawn(cam, y, 2);
                    double oneSheetFigure = drawn(cam, y, 1);
                    double expected = cam.scale(y) * mag;
                    assertEquals(expected, player, 1e-3 * expected, "player at y=" + y + " @" + mag + " wide " + wide);
                    assertEquals(player, oneSheetFigure, 1e-3 * player, "1x-only figure beside a 2x one at y=" + y);
                    assertTrue(player < last, "farther is smaller at y=" + y);
                    last = player;
                }
            }
        }
    }

    @Test
    void theOldWholePixelPathDrewNeighboursAtDifferentSizes() {
        // the bug this lane fixed: a trainer or touchline man beside a player drew at up to half / 4/3 his size
        ViewCamera cam = ViewCameraTest.camera();
        cam.setMagnification(2);
        double worst = 1;
        for (double y = -cam.halfWidth(); y <= cam.halfWidth(); y += 0.05) {
            double r = drawnWholePixel(cam, y, 2) / drawn(cam, y, 2);
            worst = Math.max(worst, Math.max(r, 1 / r));
        }
        assertTrue(worst > 1.2, "the whole-pixel texel is not a figure size (" + worst + ")");
    }

    @Test
    void theHeightSpreadIsSmall() {
        for (long id = 1; id < 5000; id++) {
            float h = ManLook.heightScale(ManLook.of(id, 17 + (int) (id % 20), id % 11 == 0));
            assertTrue(h >= 0.95f && h <= 1.05f, "height spread within 5% (" + h + ")");
        }
    }
}

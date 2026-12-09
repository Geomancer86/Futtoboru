package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** E-21n: drawn sprite size depends only on depth, continuously (no whole-pixel steps between neighbours). */
class SpriteSizeTest {

    private static final double VIEW = ViewCamera.PIXELS_PER_METRE;

    /** Screen pixels per metre a man is drawn at, as the viewer picks sheet and texel size. */
    private static double drawnScreenPerMetre(double artPixelsPerMetre, int mag, int maxSheet, double view) {
        int sheet = SpriteScale.sheet(SpriteScale.choose(artPixelsPerMetre, mag, maxSheet, view));
        return SpriteScale.size(artPixelsPerMetre, mag, sheet) * SpriteScale.BASE_PIXELS_PER_METRE * sheet;
    }

    @Test
    void menAFewCentimetresApartAreDrawnTheSameSize() {
        // the old rounding: 7.45 art px/m @2 = 14.9 screen px/m drew at 1 px per texel, 7.55 (15.1) at 2
        double a = drawnScreenPerMetre(7.45, 2, 2, VIEW);
        double b = drawnScreenPerMetre(7.55, 2, 2, VIEW);
        assertEquals(1.0, b / a, 0.02, "neighbours in depth: no half/double size jump");
    }

    @Test
    void drawnSizeIsExactlyThePerspectiveScaleForEverySheetAndView() {
        for (double p = 3; p < 25; p += 0.13) {
            for (int m = 1; m <= 4; m++) {
                for (int maxSheet = 1; maxSheet <= 2; maxSheet++) {
                    for (double view : new double[] { VIEW, ViewCamera.WIDE_PIXELS_PER_METRE }) {
                        assertEquals(p * m, drawnScreenPerMetre(p, m, maxSheet, view), 1e-3 * p * m,
                                p + " @" + m + " sheet<=" + maxSheet + " view " + view);
                    }
                }
            }
        }
    }

    @Test
    void sizeGrowsSmoothlyAndMonotonicallyWithTheScale() {
        double last = 0;
        for (double p = 5; p < 22; p += 0.01) {
            double d = drawnScreenPerMetre(p, 2, 2, VIEW);
            assertTrue(d > last, "monotonic at " + p);
            assertTrue(last == 0 || d / last < 1.01, "no step at " + p);
            last = d;
        }
    }

    @Test
    void oneXOnlySheetsMatchTheTwoXFiguresBeside() {
        assertEquals(2 * SpriteScale.size(9.3, 2, 2), SpriteScale.size(9.3, 2, 1), 1e-5);
    }

    @Test
    void ballKeepsThePlayersTexelSizeInTheDefaultView() {
        for (double p : new double[] { 6.6, 10, 14.9, 15.1, 20.7 }) {
            for (int m = 1; m <= 4; m++) {
                assertEquals(SpriteScale.size(p, m, 2), SpriteScale.ballSize(p, m, VIEW), 1e-5);
            }
        }
        // wide view at magnification 1: the 1x ball at its perspective size
        assertEquals(SpriteScale.size(5, 1, 1), SpriteScale.ballSize(5, 1, ViewCamera.WIDE_PIXELS_PER_METRE), 1e-5);
    }
}

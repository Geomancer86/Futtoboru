package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;

/**
 * CROWD-ROW (FUT-04 P-3 A): the near-touchline spectators are one row of silhouettes at 0.8 of a man at halfway,
 * feet on the bottom edge, see-through where they rise over the near touchline, never opaque over a man or the ball,
 * and thinned out around the ball's screen x.
 */
class CrowdPassRowTest {

    /** Texels above the feet: the 1x crowd figure (14 rows, feet on the bottom row) and the 1x doll (17 - 3). */
    private static final int CROWD_TALL = 14;
    private static final int DOLL_TALL = 14;

    private static List<ViewCamera> cameras() {
        List<ViewCamera> out = new ArrayList<>();
        for (int[] size : new int[][] { { 1280, 720 }, { 1920, 1080 }, { 2560, 1440 }, { 1024, 600 } }) {
            for (boolean wide : new boolean[] { false, true }) {
                for (double lens : new double[] { 1, ViewCamera.MAX_LENS }) {
                    ViewCamera cam = new ViewCamera(50, 32, 32 + ViewCamera.BEHIND_TOUCHLINE_M, ViewCamera.HEIGHT_M);
                    cam.setWide(wide);
                    cam.setLens(lens);
                    cam.resize(size[0], size[1]);
                    out.add(cam);
                }
            }
        }
        return out;
    }

    @Test
    void nearFiguresAreNoTallerThanAPlayer() {
        for (ViewCamera cam : cameras()) {
            assertTrue(CrowdPass.nearScale(cam) <= cam.scale(0) + 1e-9, "no bigger than a man at halfway");
            assertTrue(CrowdPass.nearScale(cam) < cam.scale(-cam.halfWidth()), "smaller than a man at the near line");
            int mag = cam.magnification();
            double figure = CROWD_TALL * CrowdPass.nearTexel(cam) / mag;
            double halfwayMan = DOLL_TALL * SpriteScale.size(cam.scale(0), mag, 1) / mag;
            assertTrue(figure <= halfwayMan + 1e-6, "figure " + figure + " px vs man " + halfwayMan + " px");
            assertTrue(CrowdPass.nearScale(cam) >= 0.79 * cam.pixelsPerMetre(), "no smaller than 0.8 of a halfway man");
        }
    }

    @Test
    void figuresNearTheBallAreHiddenOrFaded() {
        assertEquals(0f, CrowdPass.nearAlpha(0));
        assertEquals(0f, CrowdPass.nearAlpha(CrowdPass.NEAR_CLEAR_M));
        float mid = CrowdPass.nearAlpha((CrowdPass.NEAR_CLEAR_M + CrowdPass.NEAR_FADE_M) / 2);
        assertTrue(mid > 0f && mid < 1f, "fading in: " + mid);
        assertEquals(1f, CrowdPass.nearAlpha(CrowdPass.NEAR_FADE_M));
        assertEquals(1f, CrowdPass.nearAlpha(40));
        float last = 0f;
        for (double m = 0; m < 10; m += 0.25) {
            float a = CrowdPass.nearAlpha(m);
            assertTrue(a >= last, "never thicker nearer the ball");
            last = a;
        }
    }

    @Test
    void nearFiguresStandWholeAndOnlyTheirTopsRiseOverTheTouchline() {
        for (ViewCamera cam : cameras()) {
            double touchline = cam.screenY(-cam.halfWidth(), 0);
            int mag = cam.magnification();
            for (int tall : new int[] { CROWD_TALL, CrowdPass.PLACEHOLDER_TEXELS }) {
                for (double drop : new double[] { -1, 0, 0.5, 1, 2 }) {
                    double art = tall * CrowdPass.nearTexel(cam) / mag;
                    double feet = CrowdPass.nearFeetY(cam, art, drop);
                    assertTrue(feet >= 0, "feet on or above the bottom edge: " + feet);
                    if (art + CrowdPass.NEAR_GAP_PX + CrowdPass.NEAR_DROP_PX <= touchline) {
                        assertTrue(feet + art <= touchline - CrowdPass.NEAR_GAP_PX + 1e-9, "fits under the line");
                    }
                }
            }
        }
        assertEquals(0, CrowdPass.rowsOver(10, 12, 2, 14), "under the line: nothing over the pitch");
        assertEquals(1, CrowdPass.rowsOver(13, 12, 2, 14));
        assertEquals(3, CrowdPass.rowsOver(18, 12, 2, 14));
        assertEquals(14, CrowdPass.rowsOver(100, 12, 2, 14), "never more rows than the frame");
        assertTrue(CrowdPass.NEAR_OVER_PITCH_ALPHA >= 0.55 && CrowdPass.NEAR_OVER_PITCH_ALPHA <= 0.65);
    }

    /** One draw of a TextureRegion while the batch carried the silhouette tint. */
    private record Rect(float x, float y, float w, float h, float alpha) {
    }

    /** Records the rects drawn in the near row's silhouette tone (real sprites, no GL). */
    private static final class RowRecorder {
        final List<Rect> rects = new ArrayList<>();
        float r = 1;
        float g = 1;
        float b = 1;
        float a = 1;
        final Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> {
                    if (method.getName().equals("setColor") && args != null && args.length == 4) {
                        r = (Float) args[0];
                        g = (Float) args[1];
                        b = (Float) args[2];
                        a = (Float) args[3];
                    } else if (method.getName().equals("draw") && args != null && args.length == 5
                            && args[0] instanceof TextureRegion && silhouette()) {
                        rects.add(new Rect((Float) args[1], (Float) args[2], (Float) args[3], (Float) args[4], a));
                    }
                    Class<?> type = method.getReturnType();
                    if (type == boolean.class) {
                        return false;
                    }
                    if (type == float.class) {
                        return 0f;
                    }
                    if (type == int.class) {
                        return 0;
                    }
                    return null;
                });

        private boolean silhouette() {
            int rgb = CrowdPass.NEAR_SILHOUETTE;
            return Math.abs(r - ((rgb >> 16) & 0xFF) / 255f) < 1e-4 && Math.abs(g - ((rgb >> 8) & 0xFF) / 255f) < 1e-4
                    && Math.abs(b - (rgb & 0xFF) / 255f) < 1e-4;
        }
    }

    @Test
    void theViewerDrawsOneThinnedRowUnderTheTouchline() {
        NoGl.install();
        try {
            MatchWorld headless = SpriteViewerTest.bodiesWorld();
            headless.runTicks(60);
            MatchWorld w = SpriteViewerTest.bodiesWorld();
            RowRecorder rec = new RowRecorder();
            MatchViewer v = SpriteViewerTest.viewer(w, rec.batch, new IndexActorSprites());
            v.view().setCrowdCapacity(10000);
            v.view().setCrowdSize(9000);
            w.setDrawGuard(true);
            while (w.tickCount() < 60) {
                rec.rects.clear();
                v.frame(1.0 / 60);
            }
            assertEquals(headless.stateHash(), w.stateHash(), "the near row is view only");
            CrowdPass near = w.engine().getSystem(CrowdPass.Near.class);
            ViewCamera cam = v.view().viewCamera();
            double hw = cam.halfWidth();
            for (int i = 0; i < near.figures(); i++) {
                assertTrue(near.figureY(i) > -hw - CrowdPass.NEAR_FRONT_M - CrowdPass.NEAR_ROW_M * 0.5,
                        "one row at the rope: " + near.figureY(i));
            }
            assertFalse(Double.isNaN(v.view().ballViewX()), "the camera hands the ball to the crowd");
            assertTrue(near.thinned() > 0, "spectators across from the ball step aside");
            assertFalse(rec.rects.isEmpty(), "the row is drawn");
            double touchline = cam.screenY(-hw, 0);
            double ballSx = cam.screenX(v.view().ballViewX(), v.view().ballViewY());
            double ground = cam.scale(-hw);
            double man = DOLL_TALL * SpriteScale.size(cam.scale(0), cam.magnification(), 1) / cam.magnification();
            for (Rect r : rec.rects) {
                if (r.y() + r.h() > touchline + 1e-3) {
                    assertTrue(r.alpha() <= CrowdPass.NEAR_OVER_PITCH_ALPHA + 1e-4,
                            "see-through over the pitch: " + r + " vs " + touchline);
                }
                assertTrue(r.y() >= -1e-3, "whole figure, feet on the bottom edge at worst: " + r);
                assertTrue(r.h() <= man + 1e-3, "no taller than a man at halfway: " + r);
                double centre = r.x() + r.w() / 2;
                assertTrue(Math.abs(centre - ballSx) / ground > CrowdPass.NEAR_CLEAR_M - 0.6,
                        "clear of the ball: " + r + " ball " + ballSx);
                assertTrue(r.alpha() > 0f);
            }
            v.dispose();
        } finally {
            NoGl.uninstall();
        }
    }
}

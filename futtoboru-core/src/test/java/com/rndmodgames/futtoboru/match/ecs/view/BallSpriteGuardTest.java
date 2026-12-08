package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;

/**
 * FIX-VIEW-BALL-LINES: the ball (leather and the white ball of the era rule) and its shadow are atlas sprites at every
 * picture quality, every sprite region the view asks for of a loaded sheet exists in the atlas, and the code-drawn
 * fallback ball is never a filled square.
 */
class BallSpriteGuardTest {

    private static final String[] KINDS = { "officials", "people", "ball", "crowd", "touchline", HawkerArt.KIND };

    @Test
    void everyRegionTheViewAsksForIsInTheAtlasAndTheBallIsASpriteAtEveryQuality() {
        NoGl.install();
        IndexActorSprites sprites = new IndexActorSprites();
        ViewFrame frame = new ViewFrame(GraphicsQuality.load());
        try {
            frame.setSprites(sprites);
            ViewArt art = frame.art();
            assertTrue(sprites.loaded());
            SpriteIndex index = SpriteIndex.load();
            for (String kind : KINDS) {
                for (SpriteIndex.Sheet sheet : index.sheets()) {
                    if (!kind.equals(sheet.kind())) {
                        continue;
                    }
                    SpriteIndex.Layout layout = index.layout(sheet.layout());
                    for (SpriteIndex.Animation a : layout.animations().values()) {
                        int dirs = a.dirs() > 0 ? ActorSprites.DIRECTIONS : 1;
                        for (int d = 0; d < dirs; d++) {
                            for (int f = 0; f < a.frames(); f++) {
                                String name = index.regionName(a, d, f);
                                ActorSprites.Sprite s = sprites.sprite(kind, name, sheet.scale());
                                assertNotNull(s, sheet.id() + " " + name);
                                assertNotNull(s.region, sheet.id() + " " + name);
                                if ("ball".equals(kind)) {
                                    assertNotNull(sprites.sprite(IndexActorSprites.WHITE_BALL_KIND, name, sheet.scale()),
                                            "white ball " + sheet.id() + " " + name);
                                }
                            }
                        }
                    }
                }
            }
            for (String quality : GraphicsQuality.QUALITIES) {
                assertTrue(frame.quality().select(quality));
                frame.begin(1.0 / 60, 1, 0);
                sprites.begin(frame);
                assertNotNull(art.ellipse(), quality + ": the shadow piece");
                assertNotNull(art.white(), quality);
                for (double d = ViewArt.BALL_MIN; d <= ViewArt.BALL_MAX; d++) {
                    assertNotNull(art.ball(d), quality + " code ball " + d);
                    assertNotNull(art.whiteBall(d), quality + " code white ball " + d);
                }
                ActorSprites.Pose p = new ActorSprites.Pose().clear();
                for (double ppm : new double[] { 2, 3.3, 5, 6.6, 10.3, 16 }) {
                    for (int mag = 1; mag <= 4; mag++) {
                        for (double view : new double[] { 0, ViewCamera.WIDE_PIXELS_PER_METRE }) {
                            for (double z : new double[] { 0, 4 }) {
                                for (double wet : new double[] { 0, 0.2, 0.5, 0.9 }) {
                                    p.clear();
                                    p.role = SpawnRole.BALL;
                                    p.pixelsPerMetre = ppm;
                                    p.magnification = mag;
                                    p.viewPixelsPerMetre = view;
                                    p.z = z;
                                    p.saturation = wet;
                                    String at = quality + " ppm " + ppm + " x" + mag + " view " + view + " z " + z
                                            + " wet " + wet;
                                    ActorSprites.Frame leather = sprites.ball(p);
                                    assertNotNull(leather, "leather ball sprite, " + at);
                                    assertNotNull(leather.sprite.region, at);
                                    ActorSprites.Frame white = sprites.whiteBall(p);
                                    assertNotNull(white, "white ball sprite, " + at);
                                    assertNotNull(white.sprite.region, at);
                                    assertEquals(leather.animation, white.animation, at);
                                }
                            }
                        }
                    }
                }
            }
        } finally {
            frame.disposeArt();
            NoGl.uninstall();
        }
    }

    @Test
    void theWhiteBallIsLeatherRepaintedWhiteAndTheCodeBallHasRoundCorners() {
        int leather = 152 << 24 | 98 << 16 | 54 << 8 | 0xFF;
        int white = IndexActorSprites.whiteLeather(leather);
        assertEquals(0xFF, white & 0xFF, "opaque stays opaque");
        assertTrue((white >>> 24) > 200 && (white >>> 16 & 0xFF) > 200 && (white >>> 8 & 0xFF) > 190, "light leather is white");
        assertEquals(0, IndexActorSprites.whiteLeather(0), "transparent stays transparent");
        for (int d = 3; d <= ViewArt.BALL_MAX; d++) {
            int[] px = ViewArt.ballPixels(d);
            assertEquals(0, px[0], d + " px ball: top-left corner clear");
            assertEquals(0, px[d - 1], d + " px ball: top-right corner clear");
            assertEquals(0, px[(d - 1) * d], d + " px ball: bottom-left corner clear");
            assertEquals(0, px[d * d - 1], d + " px ball: bottom-right corner clear");
            assertFalse(px[(d / 2) * d + d / 2] == 0, d + " px ball: filled in the middle");
        }
    }
}

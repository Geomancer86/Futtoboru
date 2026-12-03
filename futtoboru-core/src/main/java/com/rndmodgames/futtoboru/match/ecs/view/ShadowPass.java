package com.rndmodgames.futtoboru.match.ecs.view;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.FloatArray;
import com.badlogic.gdx.utils.IntArray;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.ui.shell.AccessOptions;

/**
 * Contact shadows (E-21c lite; the pattern of DarkBlade's contact shadow system: one flat ellipse per standing actor,
 * dark violet at 50 %, drawn over the ground and under everything standing). The ball's shadow stays on the ground
 * under it and shrinks and fades as the ball climbs, which is what tells the eye how high it is.
 *
 * <p>Module {@code shadows} off: nothing is drawn. {@link #collect()} fills the frame's quads also headless (tests).
 */
public final class ShadowPass extends EntitySystem implements DrawPass {

    public static final String MODULE = "shadows";
    /** FUT-03 D-06: ball rim, trail, bounce squash and drop line (the drop line and trail are drawn here). */
    public static final String BALL_AIDS_MODULE = "ball_aids";
    /** FUT-03 D-04: the thin ground ellipse in the ball carrier's shirt colour. */
    public static final String CARRIER_MODULE = "carrier_ring";
    /** Carrier marker shapes (FUT-03 D-05): a ring, or a bar when colour-blind safe marks the visitors. */
    public static final int SHAPE_RING = 0;
    public static final int SHAPE_BAR = 1;
    /** Carrier ring width on the ground, metres (placeholder, D30). */
    static final double RING_WIDTH_M = 1.3;
    static final int RING_POINTS = 20;
    static final float RING_ALPHA = 0.9f;
    /** The pale of the ball rim, trail and drop line. */
    static final int PALE = 0xF4F0E0;

    /** Shadow colour: dark violet (shadows run to blue, never grey). */
    static final float RED = 0.06f;
    static final float GREEN = 0.04f;
    static final float BLUE = 0.14f;
    static final float PERSON_ALPHA = 0.5f;
    static final float BALL_ALPHA = 0.45f;
    /** Shadow width of a standing person, metres. */
    static final double PERSON_WIDTH_M = 0.7;
    /** Shadow width of the ball on the ground, metres (the drawn ball is enlarged, BA2). */
    static final double BALL_WIDTH_M = 0.5;
    /** Height at which the ball's shadow is half its ground width. */
    static final double BALL_HALF_HEIGHT_M = 4;
    /** Height at which the ball's shadow has faded to its faintest. */
    static final double BALL_FADE_HEIGHT_M = 15;

    private final ViewFrame view;
    private final InterpolationPass interpolation;
    private final ComponentMapper<IdentityComponent> ids = ComponentMapper.getFor(IdentityComponent.class);
    /** This frame's shadows: x, y, width, height, alpha (art pixels). */
    private final FloatArray quads = new FloatArray(5 * 32);
    /** This frame's ball aids and carrier marker, flat rectangles: x, y, w, h, alpha with their colour in {@link #aidColours}. */
    private final FloatArray aids = new FloatArray(5 * 64);
    private final IntArray aidColours = new IntArray(64);
    private final double[] px = new double[48];
    private final double[] py = new double[48];
    private final int[] pteam = new int[48];
    private int carrierTeam = -1;

    public ShadowPass(ViewFrame view, InterpolationPass interpolation) {
        super(SystemPriority.DRAW_SHADOWS);
        this.view = view;
        this.interpolation = interpolation;
    }

    @Override
    public void draw(FrameContext frame) {
        collect();
        if (!view.draws() || quads.size == 0 && aids.size == 0) {
            return;
        }
        ViewArt art = view.art();
        TextureRegion ellipse = art.ellipse();
        Batch batch = view.batch();
        batch.begin();
        for (int i = 0; i < quads.size; i += 5) {
            batch.setColor(RED, GREEN, BLUE, quads.get(i + 4));
            batch.draw(ellipse, quads.get(i), quads.get(i + 1), quads.get(i + 2), quads.get(i + 3));
        }
        TextureRegion white = art.white();
        for (int i = 0; i < aids.size; i += 5) {
            ViewColors.set(batch, aidColours.get(i / 5), aids.get(i + 4));
            batch.draw(white, aids.get(i), aids.get(i + 1), aids.get(i + 2), aids.get(i + 3));
        }
        ViewColors.white(batch);
        batch.end();
    }

    /** Fills this frame's shadow quads from the interpolated transforms. */
    public void collect() {
        quads.clear();
        aids.clear();
        aidColours.clear();
        carrierTeam = -1;
        boolean shadows = view.quality().on(MODULE);
        boolean ballAids = view.quality().on(BALL_AIDS_MODULE);
        boolean ring = view.quality().on(CARRIER_MODULE);
        ViewCamera cam = view.viewCamera();
        ViewTransform ball = null;
        int men = 0;
        for (int i = 0; i < interpolation.size(); i++) {
            ViewTransform t = interpolation.get(i);
            IdentityComponent id = ids.get(t.entity);
            if (id == null || id.role == SpawnRole.CROWD_SECTION) {
                continue;
            }
            if (id.role == SpawnRole.BALL) {
                if (ball == null) {
                    ball = t;
                }
                if (shadows) {
                    double z = Math.max(0, t.z);
                    double k = 1 / (1 + z / BALL_HALF_HEIGHT_M);
                    double fade = Math.max(0.25, 1 - z / BALL_FADE_HEIGHT_M);
                    add(cam, t.x, t.y, BALL_WIDTH_M * k, (float) (BALL_ALPHA * fade));
                }
            } else {
                if (shadows) {
                    add(cam, t.x, t.y, PERSON_WIDTH_M, PERSON_ALPHA);
                }
                if ((id.role == SpawnRole.HOME_PLAYER || id.role == SpawnRole.AWAY_PLAYER) && men < px.length) {
                    px[men] = t.x;
                    py[men] = t.y;
                    pteam[men++] = id.role == SpawnRole.HOME_PLAYER ? 0 : 1;
                }
            }
        }
        if (ball == null) {
            return;
        }
        if (ballAids) {
            view.ballAids().update(view.viewSeconds(), ball.x, ball.y, Math.max(0, ball.z));
        } else {
            view.ballAids().reset();
        }
        if (ring) {
            int carrier = ActorLabels.carrier(px, py, men, ball.x, ball.y, ball.z);
            if (carrier >= 0) {
                carrierTeam = pteam[carrier];
                carrierMark(cam, px[carrier], py[carrier], carrierTeam);
            }
        }
        if (ballAids) {
            trail(cam);
            dropLine(cam, ball);
        }
    }

    /** The marker shape for a side: a ring, or a bar for the visitors when colour-blind-safe is on (FUT-03 D-05). */
    static int carrierShape(int team, boolean colourBlindSafe) {
        return colourBlindSafe && team == 1 ? SHAPE_BAR : SHAPE_RING;
    }

    /** The thin ellipse (or bar) in the carrier's post-clash shirt colour on the ground at his feet. */
    private void carrierMark(ViewCamera cam, double x, double y, int team) {
        int rgb = view.sideColour(team);
        double scale = cam.scale(y);
        int w = (int) Math.max(3, Math.round(RING_WIDTH_M * scale));
        int h = (int) Math.max(2, Math.round(RING_WIDTH_M * scale * cam.height() / cam.depth(y)));
        float cx = (float) Math.round(cam.screenX(x, y));
        float cy = (float) Math.round(cam.screenY(y, 0));
        if (carrierShape(team, AccessOptions.colourBlindSafe()) == SHAPE_BAR) {
            rect(cx - w / 2, cy - 1, w, 2, RING_ALPHA, rgb);
            return;
        }
        for (int k = 0; k < RING_POINTS; k++) {
            double a = 2 * Math.PI * k / RING_POINTS;
            rect(Math.round(cx + Math.cos(a) * w / 2.0), Math.round(cy + Math.sin(a) * h / 2.0), 1, 1, RING_ALPHA, rgb);
        }
    }

    private void trail(ViewCamera cam) {
        BallAids aid = view.ballAids();
        for (int i = 0; i < aid.trailSize() - 1; i++) {
            double x = aid.trailX(i);
            double y = aid.trailY(i);
            int d = (int) Math.max(1, Math.round(ActorPass.BALL_DRAWN_M * cam.scale(y) * (0.4 + 0.5 * aid.trailAlpha(i))));
            rect(Math.round(cam.screenX(x, y)) - d / 2, Math.round(cam.screenY(y, aid.trailZ(i))) + d / 2, d, d,
                    (float) (0.5 * aid.trailAlpha(i)), PALE);
        }
    }

    /** Dots from the flying ball down to its shadow. */
    private void dropLine(ViewCamera cam, ViewTransform ball) {
        if (!BallAids.dropLine(ball.z)) {
            return;
        }
        float x = Math.round(cam.screenX(ball.x, ball.y));
        int top = (int) Math.round(cam.screenY(ball.y, ball.z));
        int ground = (int) Math.round(cam.screenY(ball.y, 0));
        for (int y = ground; y < top - 1; y += 3) {
            rect(x, y, 1, 1, 0.7f, PALE);
        }
    }

    private void rect(float x, float y, float w, float h, float alpha, int rgb) {
        aids.add(x);
        aids.add(y);
        aids.add(w);
        aids.add(h);
        aids.add(alpha);
        aidColours.add(rgb);
    }

    /** The side whose man carries the ball in the last frame (0 home, 1 away), -1 for none. */
    public int carrierTeam() {
        return carrierTeam;
    }

    /** Rectangles of the ball aids and carrier marker in the last frame. */
    public int aidCount() {
        return aids.size / 5;
    }

    /**
     * One ground ellipse {@code widthM} across at (x, y): a circle on the ground seen from the camera's height, so it is
     * flattened by height / depth.
     */
    private void add(ViewCamera cam, double x, double y, double widthM, float alpha) {
        double scale = cam.scale(y);
        float w = (float) Math.max(1, Math.round(widthM * scale));
        float h = (float) Math.max(1, Math.round(widthM * scale * cam.height() / cam.depth(y)));
        float sx = (float) Math.round(cam.screenX(x, y) - w / 2);
        float sy = (float) Math.round(cam.screenY(y, 0) - h / 2);
        quads.add(sx);
        quads.add(sy);
        quads.add(w);
        quads.add(h);
        quads.add(alpha);
    }

    /** Shadows collected in the last frame. */
    public int count() {
        return quads.size / 5;
    }

    /** Quad {@code i}: x, y, width, height, alpha. */
    public float quad(int i, int field) {
        return quads.get(i * 5 + field);
    }
}

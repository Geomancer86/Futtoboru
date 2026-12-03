package com.rndmodgames.futtoboru.match.ecs.view;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.FloatArray;
import com.badlogic.gdx.utils.IntArray;
import com.rndmodgames.futtoboru.data.ExhibitionPlan;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import com.rndmodgames.futtoboru.ui.shell.AccessOptions;

/**
 * Contact shadows (E-21c lite; the pattern of DarkBlade's contact shadow system: one flat ellipse per standing actor,
 * dark violet at 50 %, drawn over the ground and under everything standing). The ball's shadow stays on the ground
 * under it and shrinks and fades as the ball climbs, which is what tells the eye how high it is.
 *
 * <p>FUT-03 C-01/C-02/C-03: under a sun (or, later, lamps) each man also throws his own sprite silhouette on the
 * ground ({@link CastShadow}): one sheared quad per (man, light) for the {@link #LIGHTS_KNOB} strongest lights of the
 * quality level, the frame taken from {@link ActorPass#prepare} so the pose matches the drawn one. A man with no sprite
 * throws a stretched ellipse. The contact ellipse stays (a little fainter under a full shadow). The ball's drop shadow
 * never moves or dims (the height cue); a high ball adds a faint cast ellipse along the sun.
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
    /** Knob of the shadows module: cast shadows per man (0 / 1 / 2 / 4 by quality). */
    public static final String LIGHTS_KNOB = "lights";
    /** The ball throws a cast shadow only above this height (metres). */
    static final double BALL_CAST_MIN_Z = 0.3;
    /** Share of the light's strength the ball's cast shadow gets: fainter than the men's. */
    static final double BALL_CAST_SHARE = 0.5;
    /** Height of a man with no sprite (metres), for his stretched-ellipse shadow. */
    static final double PERSON_HEIGHT_M = 1.75;
    /** Floats per cast quad: four screen corners (B0, T0, T1, B1), feet alpha, head alpha. */
    static final int CAST_STRIDE = 10;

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
    /** FUT-03 C-01: this frame's cast shadows ({@link #CAST_STRIDE} floats each) and their sprites (null = ellipse). */
    private final FloatArray casts = new FloatArray(CAST_STRIDE * 64);
    private final Array<ActorSprites.Sprite> castSprites = new Array<>(true, 64);
    private final CastShadow.Lights lights = new CastShadow.Lights();
    private final ExhibitionLamps lamps = new ExhibitionLamps();
    private final double[] corner = new double[8];
    private final double[] ray = new double[4];
    private final double[] sunDir = new double[2];
    private final int[] pickIndex = new int[8];
    private final double[] pickAlpha = new double[8];
    private final float[] verts = new float[20];
    private double sunElevation = Double.NaN;
    private double sunAzimuth = Double.NaN;

    public ShadowPass(ViewFrame view, InterpolationPass interpolation) {
        super(SystemPriority.DRAW_SHADOWS);
        this.view = view;
        this.interpolation = interpolation;
    }

    @Override
    public void draw(FrameContext frame) {
        collect();
        if (!view.draws() || quads.size == 0 && aids.size == 0 && casts.size == 0) {
            return;
        }
        ViewArt art = view.art();
        TextureRegion ellipse = art.ellipse();
        Batch batch = view.batch();
        batch.begin();
        for (int i = 0; i < casts.size; i += CAST_STRIDE) {
            ActorSprites.Sprite sprite = castSprites.get(i / CAST_STRIDE);
            drawCast(batch, sprite == null ? ellipse : sprite.region, sprite, i);
        }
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

    /** One cast quad: the region's texels tinted shadow violet, alpha fading from the feet to the head end. */
    private void drawCast(Batch batch, TextureRegion region, ActorSprites.Sprite sprite, int i) {
        float u0 = region.getU();
        float u1 = region.getU2();
        float vTop = region.getV();
        float vFoot = region.getV2();
        if (sprite != null && sprite.height > 0) {
            vFoot = region.getV2() + (region.getV() - region.getV2()) * sprite.footY / sprite.height;
        }
        float feet = Color.toFloatBits(RED, GREEN, BLUE, casts.get(i + 8));
        float head = Color.toFloatBits(RED, GREEN, BLUE, casts.get(i + 9));
        float[] v = verts;
        vertex(v, 0, casts.get(i), casts.get(i + 1), feet, u0, vFoot);
        vertex(v, 5, casts.get(i + 2), casts.get(i + 3), head, u0, vTop);
        vertex(v, 10, casts.get(i + 4), casts.get(i + 5), head, u1, vTop);
        vertex(v, 15, casts.get(i + 6), casts.get(i + 7), feet, u1, vFoot);
        batch.draw(region.getTexture(), v, 0, 20);
    }

    private static void vertex(float[] v, int at, float x, float y, float colour, float u, float vv) {
        v[at] = x;
        v[at + 1] = y;
        v[at + 2] = colour;
        v[at + 3] = u;
        v[at + 4] = vv;
    }

    /** Fills this frame's shadow quads from the interpolated transforms. */
    public void collect() {
        quads.clear();
        aids.clear();
        aidColours.clear();
        casts.clear();
        castSprites.clear();
        carrierTeam = -1;
        boolean shadows = view.quality().on(MODULE);
        int perMan = shadows ? lightsPerMan() : 0;
        ActorPass actors = shadows ? actors() : null;
        if (actors != null) {
            actors.prepare(); // C-01: the frame choice of this frame, shared with the actor pass
        }
        fillLights(shadows);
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
                    float alpha = PERSON_ALPHA;
                    if (perMan > 0 && lights.size() > 0 && lights.pick(t.x, t.y, 1, pickIndex, pickAlpha) > 0) {
                        alpha = CastShadow.contactAlpha(PERSON_ALPHA, pickAlpha[0]);
                    }
                    add(cam, t.x, t.y, PERSON_WIDTH_M, alpha);
                }
                if ((id.role == SpawnRole.HOME_PLAYER || id.role == SpawnRole.AWAY_PLAYER) && men < px.length) {
                    px[men] = t.x;
                    py[men] = t.y;
                    pteam[men++] = id.role == SpawnRole.HOME_PLAYER ? 0 : 1;
                }
            }
        }
        if (perMan > 0 && lights.size() > 0) {
            casts(cam, actors, perMan);
            if (ball != null) {
                ballCast(cam, ball);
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

    /** Cast shadows per man at the current quality level ({@link #LIGHTS_KNOB}; 0 when the knob is absent). */
    private int lightsPerMan() {
        GraphicsQuality q = view.quality();
        return q.knobs(MODULE).contains(LIGHTS_KNOB) ? Math.max(0, Math.round(q.knob(MODULE, LIGHTS_KNOB))) : 0;
    }

    /** The actor pass of this engine (its frame choice), or null when there is none (bare tests). */
    private ActorPass actors() {
        return getEngine() == null ? null : getEngine().getSystem(ActorPass.class);
    }

    /**
     * C-02: the lights of this frame. The sun (light zero) from the kick-off, match clock and the ground's place and
     * bearing; none on an overcast day, in the dusk, or for a scene with no date. Lamps come with the light map.
     */
    private void fillLights(boolean shadows) {
        lights.clear();
        sunElevation = Double.NaN;
        sunAzimuth = Double.NaN;
        if (!shadows || view.kickOff() == null) {
            return;
        }
        double seconds = view.tick() * view.tickSeconds();
        sunElevation = LightGrade.elevationAt(view.kickOff(), seconds, view.latitude(), view.longitude());
        sunAzimuth = LightGrade.azimuthAt(view.kickOff(), seconds, view.latitude(), view.longitude());
        boolean weather = view.quality().on(WeatherPass.MODULE);
        ViewWeather.Kind kind = weather ? ViewWeather.of(view.wetness(), view.surface()) : ViewWeather.Kind.CLEAR;
        double fog = view.quality().on(FogPass.MODULE) ? ViewWeather.fog(view.wetness(), view.surface()) : 0;
        double night = LightGrade.darkness(sunElevation - LightGrade.weatherDim(kind, fog));
        double strength = CastShadow.sunStrength(sunElevation, CastShadow.overcast(kind, fog), night);
        CastShadow.sunDirection(sunAzimuth, view.groundBearing(), sunDir);
        lights.addSun(sunDir[0], sunDir[1], sunElevation, strength);
        addLamps(night);
    }

    /**
     * C-05: on an exhibition night each lit lamp is a point light of the shadow list, so under four arc towers a man
     * throws up to four shadows (the {@link #LIGHTS_KNOB} of the quality level). Dimmed by the plan's failure.
     */
    private void addLamps(double night) {
        ExhibitionPlan plan = view.exhibitionPlan();
        if (plan == null || !view.exhibition() || view.pitch() == null) {
            return;
        }
        double fade = ViewLights.lampFade(night);
        if (fade <= 0) {
            return;
        }
        lamps.set(plan, view.pitch().halfLength(), view.pitch().halfWidth());
        ExhibitionLamps.Spec spec = lamps.spec();
        double seconds = view.tick() * view.tickSeconds();
        for (int i = 0; i < lamps.size(); i++) {
            lights.addPoint(lamps.x(i), lamps.y(i), spec.height(), spec.intensity()
                    * ExhibitionLamps.level(plan, i, seconds), spec.shadowReach(), fade);
        }
    }

    /** C-01: each man's silhouette (or an ellipse when he has no sprite) thrown by his strongest lights. */
    private void casts(ViewCamera cam, ActorPass actors, int perMan) {
        if (actors == null) {
            return;
        }
        int n = Math.min(perMan, pickIndex.length);
        for (int i = 0; i < actors.size(); i++) {
            if (actors.kindAt(i) != ActorPass.ACTOR) {
                continue;
            }
            ViewTransform t = actors.transformAt(i);
            ActorSprites.Frame f = actors.frameAt(i);
            ActorSprites.Sprite sprite = f == null ? null : f.sprite;
            double h;
            double left;
            double right;
            if (sprite != null) {
                // metres per texel: what SpriteScale.draw puts on screen, divided by the perspective scale
                double k = f.texel / (double) Math.max(1, cam.magnification()) / cam.scale(t.y);
                double kx = k * f.widthScale;
                h = (sprite.height - sprite.footY) * k;
                left = -sprite.pivotX * kx;
                right = (sprite.width - sprite.pivotX) * kx;
            } else {
                h = PERSON_HEIGHT_M;
                left = -PERSON_WIDTH_M / 2;
                right = PERSON_WIDTH_M / 2;
            }
            int picked = lights.pick(t.x, t.y, n, pickIndex, pickAlpha);
            for (int k = 0; k < picked; k++) {
                if (!lights.throwOf(pickIndex[k], t.x, t.y, h, ray) || ray[2] <= 0) {
                    continue;
                }
                CastShadow.corners(t.x, t.y, left, right, ray[0], ray[1], ray[2], ray[3], corner);
                cast(cam, sprite, (float) pickAlpha[k], (float) (pickAlpha[k] * CastShadow.HEAD_FADE));
            }
        }
    }

    /**
     * C-03: a ball above {@link #BALL_CAST_MIN_Z} adds a faint ellipse where the strongest sun throws it; its drop
     * shadow (the height cue) is untouched.
     */
    private void ballCast(ViewCamera cam, ViewTransform ball) {
        double z = ball.z;
        if (z < BALL_CAST_MIN_Z) {
            return;
        }
        int best = -1;
        double strength = 0;
        for (int i = 0; i < lights.size(); i++) {
            if (lights.isSun(i) && lights.strength(i, ball.x, ball.y) > strength) {
                best = i;
                strength = lights.strength(i, ball.x, ball.y);
            }
        }
        if (best < 0 || !lights.throwOf(best, ball.x, ball.y, z, ray)) {
            return;
        }
        double width = BALL_WIDTH_M / (1 + z / BALL_HALF_HEIGHT_M);
        double e = Math.toRadians(Math.max(lights.elevation(best), CastShadow.E_MIN));
        double length = Math.min(width / Math.sin(e), CastShadow.LEN_MAX * width);
        double cx = ball.x + ray[0] * ray[2];
        double cy = ball.y + ray[1] * ray[2];
        CastShadow.corners(cx - ray[0] * length / 2, cy - ray[1] * length / 2, -width / 2, width / 2, ray[0], ray[1],
                length, 1, corner);
        float a = (float) (strength * BALL_CAST_SHARE);
        cast(cam, null, a, a);
    }

    /** Projects this frame's {@link #corner} ground points and stores one cast quad. */
    private void cast(ViewCamera cam, ActorSprites.Sprite sprite, float feet, float head) {
        for (int c = 0; c < 8; c += 2) {
            if (cam.depth(corner[c + 1]) <= 0.5) {
                return; // a corner behind the lens: skip the shadow
            }
        }
        for (int c = 0; c < 8; c += 2) {
            casts.add((float) cam.screenX(corner[c], corner[c + 1]));
            casts.add((float) cam.screenY(corner[c + 1], 0));
        }
        casts.add(feet);
        casts.add(head);
        castSprites.add(sprite);
    }

    /** Cast shadows collected in the last frame (C-01, C-03). */
    public int castCount() {
        return casts.size / CAST_STRIDE;
    }

    /** Cast quad {@code i}: fields 0-7 the screen corners B0, T0, T1, B1 (x, y), 8 feet alpha, 9 head alpha. */
    public float cast(int i, int field) {
        return casts.get(i * CAST_STRIDE + field);
    }

    /** The sun's elevation in the last frame (degrees; NaN with no sun or shadows off). */
    public double sunElevation() {
        return sunElevation;
    }

    /** The sun's azimuth in the last frame (degrees from north; NaN with no sun or shadows off). */
    public double sunAzimuth() {
        return sunAzimuth;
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

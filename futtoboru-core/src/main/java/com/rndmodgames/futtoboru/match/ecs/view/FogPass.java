package com.rndmodgames.futtoboru.match.ecs.view;

import java.time.LocalDate;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/**
 * Fog v2 and the overcast tint (E-21g, D26 W1/W2; FUT-03 C-11 and E-07; the pattern of DarkBlade's {@code FogSystem}
 * and {@code SceneTint}). Four layers, all drawn after the actors and before the dusk grade:
 * <ol>
 * <li><b>Depth haze</b>: horizontal strips over the pitch rows, {@code a(y) = F (1 - exp(-k (depth(y) - depth(near))))},
 * so the far touchline is hazier than the near one, plus two strips over the skyline.</li>
 * <li><b>Breathing banks</b>: patches of fog on the ground rows and the old banks along the horizon, whose strength
 * follows value noise of the view time (a closed form: no state, a replay or a seek gives the same fog).</li>
 * <li><b>Smog</b>: the fog colour goes from pale grey-blue toward sulphur brown by the town's smoke level and the
 * year ({@link FogClimate}); on some winter days in smoky towns an extra haze appears that the sim's weather did not
 * ask for (view only, never read by the simulation).</li>
 * <li><b>The readability floor</b>: within {@link #FLOOR_M} of the ball the fog alpha is capped at
 * {@link #FLOOR_ALPHA}, easing back to full by {@link #FEATHER_M}, and in thick fog (over {@link #RIM_FOG}) the ball
 * gets four pale ticks so it never vanishes. The nearest men are inside that circle.</li>
 * </ol>
 * Then one flat wash tints the whole frame: cool grey-blue for rain, pale for snow. The tint is all that is drawn at
 * {@code low} quality (W2). Fog is module {@code fog} (knobs {@code strips} and {@code patches}), tint module
 * {@code weather}. Numbers are placeholders (D30).
 */
public final class FogPass extends EntitySystem implements DrawPass {

    public static final String MODULE = "fog";

    /** Alpha cap inside the readability circle around the ball. */
    public static final double FLOOR_ALPHA = 0.15;
    /** Radius (m) of the circle where fog is held to {@link #FLOOR_ALPHA}, and where it is back to full. */
    public static final double FLOOR_M = 12;
    public static final double FEATHER_M = 20;
    /** Fog thickness above which the ball gets its pale ticks. */
    public static final double RIM_FOG = 0.3;
    /** Highest haze alpha of any strip: stacked with dusk and grade it must not become mud. */
    static final double MAX_HAZE = 0.45;

    private static final int BANKS = 7;
    private static final int SKY_STRIPS = 2;
    private static final int FOG_RGB = FogClimate.MIST_RGB;

    private final ViewFrame view;
    private final InterpolationPass interpolation;
    private final ComponentMapper<IdentityComponent> ids = ComponentMapper.getFor(IdentityComponent.class);
    private final Floor floorState = new Floor();
    private ViewTransform ball;
    private int banksDrawn;
    private int stripsDrawn;
    private int patchesDrawn;
    private float tintAlpha;
    private double fog;
    private double smog;

    public FogPass(ViewFrame view, InterpolationPass interpolation) {
        super(SystemPriority.DRAW_ATMOSPHERE);
        this.view = view;
        this.interpolation = interpolation;
    }

    // ---- the maths (pure, tested headless) -------------------------------------------------------------------------

    /**
     * Depth haze at a ground line: {@code F (1 - exp(-k d))} where {@code d} is the depth beyond the near touchline and
     * {@code k} makes the far touchline ({@code span} deeper) reach 80 % of {@code F}; {@code F} is 70 % of the fog
     * thickness. Never over {@link #MAX_HAZE}.
     */
    public static double hazeAlpha(double thickness, double depthBeyondNear, double span) {
        if (thickness <= 0 || span <= 0) {
            return 0;
        }
        double f = thickness * 0.7;
        double k = 1.6 / span;
        return Math.min(MAX_HAZE, f * (1 - Math.exp(-k * Math.max(0, depthBeyondNear))));
    }

    /** The readability floor: fog alpha at {@code distM} metres from the ball (capped inside {@link #FLOOR_M}). */
    public static double floorAlpha(double alpha, double distM) {
        double cap = Math.min(alpha, FLOOR_ALPHA);
        if (distM <= FLOOR_M) {
            return cap;
        }
        if (distM >= FEATHER_M) {
            return alpha;
        }
        return cap + (alpha - cap) * (distM - FLOOR_M) / (FEATHER_M - FLOOR_M);
    }

    /** Slow breathing of a bank 0.3..1, a closed form of the view time (value noise), per bank. */
    public static double breath(int seed, int bank, double viewSeconds) {
        return 0.3 + 0.7 * ArtMath.noise(viewSeconds * 0.06 + bank * 5.7, bank * 1.3, seed);
    }

    // ---- drawing ---------------------------------------------------------------------------------------------------

    @Override
    public void draw(FrameContext frame) {
        GraphicsQuality q = view.quality();
        ViewWeather.Kind kind = ViewWeather.of(view.wetness(), view.surface());
        tintAlpha = q.on(WeatherPass.MODULE) ? (float) kind.tint : 0;
        FogClimate climate = FogClimate.shipped();
        LocalDate day = view.kickOff() == null ? null : view.kickOff().toLocalDate();
        smog = climate.smog(view.place(), day);
        boolean fogOn = q.on(MODULE) && !GraphicsQuality.LOW.equals(q.quality());
        fog = fogOn ? Math.max(ViewWeather.fog(view.wetness(), view.surface()),
                climate.ambientFog(view.place(), day, view.groundSeed())) : 0;
        banksDrawn = 0;
        stripsDrawn = 0;
        patchesDrawn = 0;
        if (!view.draws() || (tintAlpha <= 0 && fog <= 0)) {
            return;
        }
        ViewCamera cam = view.viewCamera();
        ViewArt art = view.art();
        TextureRegion ellipse = art.ellipse();
        TextureRegion white = art.white();
        float w = (float) cam.orthoWidth();
        float h = (float) cam.orthoHeight();
        float horizon = (float) cam.horizonY();
        double t = view.viewSeconds();
        int seed = (int) (view.groundSeed() ^ (view.groundSeed() >>> 32));
        int rgb = FogClimate.colour(smog);
        Batch batch = view.batch();
        batch.begin();
        if (fog > 0) {
            if (ball == null) {
                ball = findBall();
            }
            Floor floor = floor(cam);
            drawStrips(batch, cam, white, floor, q, rgb, w, h);
            drawPatches(batch, cam, ellipse, floor, q, rgb, seed, t, w);
            for (int i = 0; i < BANKS; i++) {
                float bw = w * (0.45f + 0.1f * (i % 3));
                float bh = h * (0.16f + 0.04f * (i % 2));
                double speed = 0.012 + 0.004 * (i % 3);
                float px = (float) (((i / (double) BANKS + t * speed) % 1.0) * (w + bw) - bw);
                float py = horizon - bh * 0.5f + h * 0.05f * (i % 4) - h * 0.08f;
                float away = Math.abs(px + bw / 2 - w / 2) / (w * 0.35f);
                float clear = Math.min(1f, away * away + 0.25f);
                double a = fog * 0.55 * clear * (0.55 + 0.45 * breath(seed, 100 + i, t));
                ViewColors.set(batch, rgb, (float) floor.alpha(a, px + bw / 2, py + bh / 2));
                batch.draw(ellipse, px, py, bw, bh);
                banksDrawn++;
            }
            if (fog > RIM_FOG && floor.on) {
                drawRim(batch, cam, white);
            }
        }
        if (tintAlpha > 0) {
            ViewColors.set(batch, kind == ViewWeather.Kind.SNOW ? ViewWeather.SNOW_TINT_RGB : ViewWeather.TINT_RGB,
                    tintAlpha);
            batch.draw(white, 0, 0, w, h);
        }
        ViewColors.white(batch);
        batch.end();
    }

    /** The readability circle in art pixels: an ellipse round the ball (rows are compressed, men stand up). */
    private static final class Floor {
        boolean on;
        double sx;
        double sy;
        double rx12;
        double ry12;
        double rx20;
        double ry20;

        /** Fog alpha at a screen point under the floor rule (full when there is no ball). */
        double alpha(double a, double px, double py) {
            if (!on) {
                return a;
            }
            double u = Math.hypot((px - sx) / rx12, (py - sy) / ry12);
            return floorAlpha(a, FLOOR_M * u);
        }

        /** Half-width of the ellipse of radius {@code (rx, ry)} at a row {@code dy} from the ball; 0 outside. */
        static double half(double rx, double ry, double dy) {
            return dy >= ry ? 0 : rx * Math.sqrt(1 - (dy / ry) * (dy / ry));
        }
    }

    private Floor floor(ViewCamera cam) {
        Floor f = floorState;
        f.on = false;
        if (ball == null) {
            return f;
        }
        double s = cam.scale(ball.y);
        f.on = true;
        f.sx = cam.screenX(ball.x, ball.y);
        f.sy = cam.screenY(ball.y, Math.max(0, ball.z)) + ActorPass.BALL_DRAWN_M * s / 2;
        f.rx12 = FLOOR_M * s;
        f.ry12 = 0.5 * FLOOR_M * s + 2 * s;
        f.rx20 = FEATHER_M * s;
        f.ry20 = 0.5 * FEATHER_M * s + 2 * s;
        return f;
    }

    private void drawStrips(Batch batch, ViewCamera cam, TextureRegion white, Floor floor, GraphicsQuality q, int rgb,
            float w, float h) {
        int n = Math.round(q.knob(MODULE, "strips"));
        if (n <= 0) {
            return;
        }
        double near = -cam.halfWidth();
        double span = 2 * cam.halfWidth();
        double smogBoost = 1 + 0.3 * smog;
        for (int i = 0; i < n; i++) {
            double ya = near + span * i / n;
            double yb = near + span * (i + 1) / n;
            double a = Math.min(MAX_HAZE, hazeAlpha(fog, (ya + yb) / 2 - near, span) * smogBoost);
            band(batch, white, floor, rgb, a, cam.screenY(ya, 0), cam.screenY(yb, 0), w);
        }
        // the skyline and the sky above the far touchline: the thickest haze, strongest in smoke
        double farHaze = Math.min(MAX_HAZE, hazeAlpha(fog, span, span) * (1 + 0.5 * smog));
        double from = cam.screenY(near + span, 0);
        double mid = from + (h - from) * 0.45;
        band(batch, white, floor, rgb, farHaze, from, mid, w);
        band(batch, white, floor, rgb, farHaze * 0.55, mid, h, w);
    }

    /** One full-width strip between two rows, with the readability floor cut into it near the ball. */
    private void band(Batch batch, TextureRegion white, Floor floor, int rgb, double a, double bottom, double top,
            float w) {
        float hgt = (float) (top - bottom);
        if (hgt <= 0 || a <= 0.003) {
            return;
        }
        stripsDrawn++;
        double dy = !floor.on ? Double.MAX_VALUE
                : floor.sy < bottom ? bottom - floor.sy : floor.sy > top ? floor.sy - top : 0;
        double c12 = floor.on ? Floor.half(floor.rx12, floor.ry12, dy) : 0;
        double c20 = floor.on ? Floor.half(floor.rx20, floor.ry20, dy) : 0;
        if (c20 <= 0 || a <= FLOOR_ALPHA) {
            ViewColors.set(batch, rgb, (float) a);
            batch.draw(white, 0, (float) bottom, w, hgt);
            return;
        }
        double cap = floorAlpha(a, 0);
        double mid = (a + cap) / 2;
        double l20 = Math.max(0, floor.sx - c20);
        double l12 = Math.max(0, floor.sx - c12);
        double r12 = Math.min(w, floor.sx + c12);
        double r20 = Math.min(w, floor.sx + c20);
        piece(batch, white, rgb, a, 0, l20, bottom, hgt);
        piece(batch, white, rgb, mid, l20, l12, bottom, hgt);
        if (c12 > 0) {
            piece(batch, white, rgb, cap, l12, r12, bottom, hgt);
        }
        piece(batch, white, rgb, mid, r12, r20, bottom, hgt);
        piece(batch, white, rgb, a, r20, w, bottom, hgt);
    }

    private static void piece(Batch batch, TextureRegion white, int rgb, double a, double x0, double x1, double bottom,
            float hgt) {
        if (x1 - x0 <= 0) {
            return;
        }
        ViewColors.set(batch, rgb, (float) a);
        batch.draw(white, (float) x0, (float) bottom, (float) (x1 - x0), hgt);
    }

    private void drawPatches(Batch batch, ViewCamera cam, TextureRegion ellipse, Floor floor, GraphicsQuality q,
            int rgb, int seed, double t, float w) {
        int n = Math.round(q.knob(MODULE, "patches"));
        double hl = cam.halfLength();
        double hw = cam.halfWidth();
        double lane = 2 * hl + 80;
        for (int i = 0; i < n; i++) {
            double wy = -0.5 * hw + ArtMath.hash(i, 1, seed) * 1.9 * hw;
            double speed = 0.2 + 0.4 * ArtMath.hash(i, 2, seed);
            double wx = ((ArtMath.hash(i, 3, seed) * lane + t * speed) % lane) - lane / 2;
            double fade = Math.min(1, Math.min(wx + lane / 2, lane / 2 - wx) / 10);
            double sc = cam.scale(wy);
            float pw = (float) ((26 + 30 * ArtMath.hash(i, 4, seed)) * sc);
            float ph = (float) ((3 + 2 * ArtMath.hash(i, 5, seed)) * sc);
            double sx = cam.screenX(wx, wy);
            double sy = cam.screenY(wy, 0);
            if (sx + pw / 2 < 0 || sx - pw / 2 > w) {
                continue;
            }
            double a = fog * 0.5 * breath(seed, i, t) * fade * (1 + 0.3 * smog);
            a = floor.alpha(Math.min(MAX_HAZE, a), sx, sy);
            ViewColors.set(batch, rgb, (float) a);
            batch.draw(ellipse, (float) (sx - pw / 2), (float) (sy - ph * 0.3), pw, ph);
            patchesDrawn++;
        }
    }

    /** Four pale ticks round the ball in thick fog, so it stays an object even where the haze is deepest. */
    private void drawRim(Batch batch, ViewCamera cam, TextureRegion white) {
        double s = cam.scale(ball.y);
        double drawn = Math.max(3, ActorPass.BALL_DRAWN_M * s);
        float cx = Math.round(cam.screenX(ball.x, ball.y));
        float cy = Math.round(cam.screenY(ball.y, Math.max(0, ball.z)) + drawn / 2);
        float r = Math.round(drawn / 2 + 1.5);
        ViewColors.set(batch, ShadowPass.PALE, 0.7f);
        batch.draw(white, cx - 1, cy + r, 2, 1);
        batch.draw(white, cx - 1, cy - r - 1, 2, 1);
        batch.draw(white, cx + r, cy - 1, 1, 2);
        batch.draw(white, cx - r - 1, cy - 1, 1, 2);
    }

    private ViewTransform findBall() {
        for (int i = 0; i < interpolation.size(); i++) {
            ViewTransform t = interpolation.get(i);
            IdentityComponent id = ids.get(t.entity);
            if (id != null && id.role == SpawnRole.BALL) {
                return t;
            }
        }
        return null;
    }

    /** Fog banks drawn in the last frame (0 headless). */
    public int banksDrawn() {
        return banksDrawn;
    }

    /** Haze strips drawn in the last frame (0 headless). */
    public int stripsDrawn() {
        return stripsDrawn;
    }

    /** Ground patches drawn in the last frame (0 headless). */
    public int patchesDrawn() {
        return patchesDrawn;
    }

    /** Overcast alpha of the last frame. */
    public float tintAlpha() {
        return tintAlpha;
    }

    /** Fog thickness of the last frame (the sim's own or the day's smog haze, whichever is thicker). */
    public double fog() {
        return fog;
    }

    /** Smog level 0..1 of the last frame (the colour of the fog). */
    public double smog() {
        return smog;
    }
}

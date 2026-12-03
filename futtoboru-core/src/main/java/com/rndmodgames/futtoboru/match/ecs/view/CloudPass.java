// Pattern of DarkBlade's CloudShadowSystem (soft shadows drifting with the wind), ported under D23/D24.
package com.rndmodgames.futtoboru.match.ecs.view;

import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/**
 * Cloud shadows (E-21g, VIEW-SURFACE): on a dry day with broken cloud, a few soft shadows drift slowly across the
 * pitch with the wind. Whether the day has broken cloud, the clouds' shapes, the wind's heading and speed all come from
 * the match's {@link ViewFrame#vfxSeed()} and the weather of {@link ViewWeather}; positions are a pure function of the
 * match clock, so the same match moment always looks the same, also after a pause. Overcast rain or snow (no sun) and
 * fog give no shadows; the dusk of {@link LightGrade} fades them as the sun goes. Drawn on the ground, over the pitch and
 * its marks, under the actors and their contact shadows.
 *
 * <p>Module {@code clouds}: {@code on} (off at low) and {@code count}, how many clouds of the fixed pool are used. The
 * pool is sized once ({@link #MAX_CLOUDS}); nothing is allocated per frame. View state only; never touches the match.
 */
public final class CloudPass extends EntitySystem implements DrawPass {

    public static final String MODULE = "clouds";

    /** Size of the fixed pool; the {@code count} knob uses the first ones. */
    public static final int MAX_CLOUDS = 12;
    /** Soft ellipses per cloud. */
    static final int LOBES = 3;
    /** Share of dry days with broken cloud (the rest are clear blue). placeholder (D30) */
    static final double BROKEN_SHARE = 0.65;
    /** Wind speed at cloud height (m/s), lowest and highest. placeholder (D30) */
    static final double WIND_MIN = 1.5;
    static final double WIND_MAX = 4.0;
    /** Cloud height wind over the ball-level wind. placeholder (D30) */
    static final double WIND_GAIN = 2.5;
    /** Cloud radius along the wind (m), smallest and largest. placeholder (D30) */
    static final double RADIUS_MIN = 9;
    static final double RADIUS_MAX = 22;
    /** Shadow alpha at full cover and full sun. placeholder (D30) */
    static final float SHADOW_ALPHA = 0.20f;
    /** Margin (m) beyond the pitch over which the clouds wrap. */
    static final double WRAP_MARGIN = 45;
    private static final int SHADOW_RGB = 0x14202A;

    private final ViewFrame view;
    // fixed pool, built from the seed: start position, lobe offsets and radii
    private final double[] startX = new double[MAX_CLOUDS];
    private final double[] startY = new double[MAX_CLOUDS];
    private final double[] lobeX = new double[MAX_CLOUDS * LOBES];
    private final double[] lobeY = new double[MAX_CLOUDS * LOBES];
    private final double[] lobeRx = new double[MAX_CLOUDS * LOBES];
    private final double[] lobeRy = new double[MAX_CLOUDS * LOBES];
    // this frame's centres
    private final double[] cx = new double[MAX_CLOUDS];
    private final double[] cy = new double[MAX_CLOUDS];
    private long builtSeed;
    private double seedWindX;
    private double seedWindY;
    private boolean built;
    private double windX;
    private double windY;
    private double broken;
    private int active;
    private float strength;
    private int lobesDrawn;

    public CloudPass(ViewFrame view) {
        super(SystemPriority.DRAW_MARKS + 1);
        this.view = view;
    }

    @Override
    public void draw(FrameContext frame) {
        update();
        lobesDrawn = 0;
        if (!view.draws() || active == 0 || strength <= 0) {
            return;
        }
        ViewCamera cam = view.viewCamera();
        TextureRegion ellipse = view.art().ellipse();
        Batch batch = view.batch();
        float vw = cam.viewWidth();
        float vh = cam.viewHeight();
        batch.begin();
        ViewColors.set(batch, SHADOW_RGB, SHADOW_ALPHA * strength);
        for (int i = 0; i < active; i++) {
            for (int l = 0; l < LOBES; l++) {
                int k = i * LOBES + l;
                double x = cx[i] + lobeX[k];
                double y = cy[i] + lobeY[k];
                float x0 = (float) cam.screenX(x - lobeRx[k], y);
                float x1 = (float) cam.screenX(x + lobeRx[k], y);
                float y0 = (float) cam.screenY(y - lobeRy[k], 0);
                float y1 = (float) cam.screenY(y + lobeRy[k], 0);
                float left = Math.min(x0, x1);
                float bottom = Math.min(y0, y1);
                float w = Math.abs(x1 - x0);
                float h = Math.abs(y1 - y0);
                if (left > vw || left + w < 0 || bottom > vh || bottom + h < 0 || w < 1 || h < 1) {
                    continue;
                }
                batch.draw(ellipse, left, bottom, w, h);
                lobesDrawn++;
            }
        }
        ViewColors.white(batch);
        batch.end();
    }

    /** This frame's cover, strength and cloud centres; also headless (tests). */
    void update() {
        GraphicsQuality q = view.quality();
        long seed = view.vfxSeed();
        if (!built || builtSeed != seed) {
            build(seed);
        }
        active = 0;
        strength = 0;
        if (!q.on(MODULE)) {
            return;
        }
        double fog = q.on(FogPass.MODULE) ? ViewWeather.fog(view.wetness(), view.surface()) : 0;
        double cover = cover(seed, ViewWeather.of(view.wetness(), view.surface()), fog);
        if (cover <= 0) {
            return;
        }
        double sun = 1;
        if (view.kickOff() != null && q.on(LightPass.MODULE)) {
            double dusk = LightGrade.alpha(view.kickOff(), view.tick() * view.tickSeconds(), view.latitude(),
                    view.longitude(), 0);
            sun = Math.max(0, 1 - dusk / (LightGrade.MAX_ALPHA * 0.6));
        }
        strength = (float) (cover * sun);
        if (strength <= 0) {
            return;
        }
        active = Math.min(MAX_CLOUDS, Math.max(0, Math.round(q.knob(MODULE, "count") * (float) Math.min(1, 0.4 + cover))));
        wind();
        double t = (view.tick() + view.alpha() - 1) * view.tickSeconds();
        double hl = view.pitch().halfLength() + WRAP_MARGIN;
        double hw = view.pitch().halfWidth() + WRAP_MARGIN;
        for (int i = 0; i < active; i++) {
            cx[i] = wrap(startX[i] + windX * t, hl);
            cy[i] = wrap(startY[i] + windY * t, hw);
        }
    }

    /**
     * Clouds drift with the sim's wind (read only): the ball-level wind times {@link #WIND_GAIN}, at least
     * {@link #WIND_MIN} so a still day still drifts, along the wind's heading; seeded drift when the view has none.
     */
    private void wind() {
        double wx = view.windX();
        double wy = view.windY();
        double m = Math.hypot(wx, wy);
        if (Double.isNaN(m) || m < 1e-9) {
            windX = seedWindX;
            windY = seedWindY;
            return;
        }
        double speed = Math.min(WIND_MAX * 2, Math.max(WIND_MIN, m * WIND_GAIN));
        windX = wx / m * speed;
        windY = wy / m * speed;
    }

    /**
     * Share of the sky in broken cloud 0..1: none under fog or with rain or snow falling (an overcast sky casts no
     * shadow); on a clear day {@link #BROKEN_SHARE} of matches, picked by the seed, get 0.5..1.
     */
    public static double cover(long seed, ViewWeather.Kind kind, double fog) {
        if (fog > 0 || kind != ViewWeather.Kind.CLEAR) {
            return 0;
        }
        double day = unit(VfxEvents.mix(seed ^ 0x5DEECE66DL));
        if (day >= BROKEN_SHARE) {
            return 0;
        }
        return 0.5 + 0.5 * day / BROKEN_SHARE;
    }

    private void build(long seed) {
        builtSeed = seed;
        built = true;
        long s = VfxEvents.mix(seed * 0x9E3779B97F4A7C15L + 0xC10D);
        double heading = unit(s) * 2 * Math.PI;
        s = VfxEvents.mix(s);
        double speed = WIND_MIN + unit(s) * (WIND_MAX - WIND_MIN);
        seedWindX = Math.cos(heading) * speed;
        seedWindY = Math.sin(heading) * speed * 0.6;
        windX = seedWindX;
        windY = seedWindY;
        double hl = view.pitch().halfLength() + WRAP_MARGIN;
        double hw = view.pitch().halfWidth() + WRAP_MARGIN;
        for (int i = 0; i < MAX_CLOUDS; i++) {
            s = VfxEvents.mix(s);
            startX[i] = (unit(s) * 2 - 1) * hl;
            s = VfxEvents.mix(s);
            startY[i] = (unit(s) * 2 - 1) * hw;
            s = VfxEvents.mix(s);
            double r = RADIUS_MIN + unit(s) * (RADIUS_MAX - RADIUS_MIN);
            for (int l = 0; l < LOBES; l++) {
                int k = i * LOBES + l;
                s = VfxEvents.mix(s);
                lobeX[k] = (unit(s) * 2 - 1) * r * 0.6;
                s = VfxEvents.mix(s);
                lobeY[k] = (unit(s) * 2 - 1) * r * 0.35;
                s = VfxEvents.mix(s);
                double lr = r * (0.5 + 0.4 * unit(s));
                lobeRx[k] = lr;
                lobeRy[k] = lr * 0.65;
            }
        }
    }

    private static double wrap(double v, double half) {
        double span = 2 * half;
        double m = (v + half) % span;
        return (m < 0 ? m + span : m) - half;
    }

    private static double unit(long bits) {
        return (bits >>> 11) * 0x1.0p-53;
    }

    /** Clouds in use in the last frame (0 when off, clear, overcast or foggy). */
    public int active() {
        return active;
    }

    /** Shadow strength 0..1 of the last frame (cover times sun). */
    public float strength() {
        return strength;
    }

    /** Centre (m) of cloud {@code i} in the last frame. */
    public double cloudX(int i) {
        return cx[i];
    }

    public double cloudY(int i) {
        return cy[i];
    }

    /** Ellipses drawn in the last frame (0 headless). */
    public int lobesDrawn() {
        return lobesDrawn;
    }
}

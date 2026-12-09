package com.rndmodgames.futtoboru.match.ecs.view;

import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.rndmodgames.futtoboru.data.ExhibitionPlan;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/**
 * The dusk grade (E-21i, module 11, quality module {@code light}): one flat wash over the whole frame, after the
 * weather and fog, whose strength is {@link LightGrade#alpha} of the kick-off, the match clock and the ground's
 * latitude, dimmed further by the overcast and fog of {@link ViewWeather}. A winter match ends in the gloom; an early
 * season afternoon stays bright. No lamps: there were no floodlights in the 1888 era. View state only; never a seed.
 */
public final class LightPass extends EntitySystem implements DrawPass {

    public static final String MODULE = "light";
    /** FUT-03 C-04 knobs of the module: the light map on (0/1), lights it may hold, its size as a share of the view. */
    public static final String MAP_KNOB = "map";
    public static final String CAP_KNOB = "cap";
    public static final String RESOLUTION_KNOB = "resolution";
    /** C-07: lamp moths per lamp at most (0 = none). */
    public static final String MOTHS_KNOB = "moths";
    /** Lamps along the streets of a ground (placeholder, D30), before the {@code cap} of the quality level. */
    static final int LAMPS = 8;
    /** A map is worth building only when the dusk wash is at least this strong (a day match builds none). */
    static final float MAP_MIN_ALPHA = 0.02f;

    private final ViewFrame view;
    private final ParticlePass particles;
    private final ViewLights lights = new ViewLights();
    private final ExhibitionLamps lamps = new ExhibitionLamps();
    private LightMap map;
    private boolean mapDrawn;
    private float alpha;

    public LightPass(ViewFrame view) {
        this(view, null);
    }

    /** With the particle pool, so the emitters that declare a {@code light} light the map. */
    public LightPass(ViewFrame view, ParticlePass particles) {
        super(SystemPriority.DRAW_GRADE);
        this.view = view;
        this.particles = particles;
    }

    @Override
    public void draw(FrameContext frame) {
        GraphicsQuality q = view.quality();
        alpha = 0;
        mapDrawn = false;
        lights.begin(0);
        if (!q.on(MODULE) || view.kickOff() == null) {
            return;
        }
        ViewWeather.Kind kind = q.on(WeatherPass.MODULE) ? ViewWeather.of(view.wetness(), view.surface())
                : ViewWeather.Kind.CLEAR;
        double fog = q.on(FogPass.MODULE) ? ViewWeather.fog(view.wetness(), view.surface()) : 0;
        alpha = (float) LightGrade.alpha(view.kickOff(), view.tick() * view.tickSeconds(), view.latitude(),
                view.longitude(), LightGrade.weatherDim(kind, fog));
        boolean lit = alpha > 0 && collect(q, alpha);
        if (!view.draws() || alpha <= 0) {
            return;
        }
        ViewCamera cam = view.viewCamera();
        if (lit && drawMap(q, cam, alpha)) {
            return;
        }
        Batch batch = view.batch();
        batch.begin();
        ViewColors.set(batch, LightGrade.DUSK_RGB, alpha);
        batch.draw(view.art().white(), 0, 0, (float) cam.orthoWidth(), (float) cam.orthoHeight());
        ViewColors.white(batch);
        batch.end();
    }

    /**
     * Fills the light list of this frame (also headless): the lamps once the dusk is deep, and the particle lights.
     * False when nothing lights the frame or the map is off at this quality.
     */
    boolean collect(GraphicsQuality q, float washAlpha) {
        lights.begin(0);
        if (washAlpha < MAP_MIN_ALPHA || q.knob(MODULE, MAP_KNOB) < 1) {
            return false;
        }
        lights.begin((int) q.knob(MODULE, CAP_KNOB));
        double darkness = washAlpha / LightGrade.MAX_ALPHA;
        PitchGeometry pitch = view.pitch();
        if (pitch != null && view.exhibition()) { // E-04: an ordinary dusk has no pitch lamps
            double fade = ViewLights.lampFade(darkness);
            ExhibitionPlan plan = view.exhibitionPlan();
            if (plan == null) {
                StreetLamps.Look look = SkylineLamps.look(view.kickOff());
                lights.addLamps(pitch.halfLength(), pitch.halfWidth(), LAMPS, fade, look.rgb(), look.brightness());
            } else if (fade > 0) { // C-05: the lamps of the hired kind, dimmed by the plan's failure
                lamps.set(plan, pitch.halfLength(), pitch.halfWidth());
                ExhibitionLamps.Spec spec = lamps.spec();
                double seconds = view.tick() * view.tickSeconds();
                for (int i = 0; i < lamps.size(); i++) {
                    lights.add(lamps.x(i), lamps.y(i), spec.reach(), spec.rgb(),
                            spec.intensity() * fade * ExhibitionLamps.level(plan, i, seconds), spec.flicker());
                }
            }
        }
        if (pitch != null && view.floodlit()) { // VIEW-NIGHT: a pool of light on the pitch under each pylon
            double fade = NightLight.at(view.kickOff(), view.tick() * view.tickSeconds(), view.latitude(),
                    view.longitude(), true).lampFade();
            for (int i = 0; i < 4; i++) {
                lights.add(NightLight.pylonX(i, pitch.halfLength()) * 0.55,
                        NightLight.pylonY(i, pitch.halfWidth()) * 0.55, NightLight.POOL_REACH_M, NightLight.LAMP_RGB,
                        NightLight.POOL_INTENSITY * fade, 0.03);
            }
        }
        if (particles != null) {
            particles.addLights(lights);
        }
        return lights.size() > 0;
    }

    /** Draws the light map instead of the wash; false (wash as today) when no buffer can be made. */
    private boolean drawMap(GraphicsQuality q, ViewCamera cam, float washAlpha) {
        int[] size = LightMap.size(cam.orthoWidth(), cam.orthoHeight(), q.knob(MODULE, RESOLUTION_KNOB));
        if (map == null) {
            map = new LightMap();
        }
        if (!map.ready(size[0], size[1])) {
            return false;
        }
        float keep = 1 - washAlpha;
        try {
            map.draw(view, lights, keep + washAlpha * ((LightGrade.DUSK_RGB >> 16 & 0xFF) / 255f),
                    keep + washAlpha * ((LightGrade.DUSK_RGB >> 8 & 0xFF) / 255f),
                    keep + washAlpha * ((LightGrade.DUSK_RGB & 0xFF) / 255f));
        } catch (RuntimeException e) {
            // GFX-FALLBACK: a buffer that was made but will not bind or draw: the wash from now on, one warning
            Batch batch = view.batch();
            if (batch.isDrawing()) {
                batch.end();
            }
            map.fail("drawing failed (" + e.getMessage() + ")");
            return false;
        }
        mapDrawn = true;
        return true;
    }

    /** The lights of the last frame. */
    public ViewLights lights() {
        return lights;
    }

    /** Whether the last frame was graded by the light map (false: the flat wash). */
    public boolean mapDrawn() {
        return mapDrawn;
    }

    /** Alpha of the dusk wash in the last frame (also headless). */
    public float alpha() {
        return alpha;
    }
}

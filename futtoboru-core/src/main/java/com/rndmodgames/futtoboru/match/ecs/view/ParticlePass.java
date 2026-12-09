// Shape of DarkBlade's Particles / ParticleSystem (fixed pool of parallel arrays, oldest recycled), ported under D23/D24.
package com.rndmodgames.futtoboru.match.ecs.view;

import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.rndmodgames.futtoboru.data.ExhibitionPlan;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/**
 * VFX-01 (E-21d, modules 8/9): the particle pool of the match view. Each frame it drains the {@link VfxEvents} queue
 * ({@link VfxEventPass} fills it), looks up the burst in the {@link VfxCatalog} for the ground the match is played on
 * (mud on a wet or heavy pitch, dust on a dry one, frost on a frozen one) and lays it into a fixed ring of parallel
 * arrays, the oldest recycled first: nothing is allocated after construction. A particle's path is worked out from
 * its birth (start, velocity, gravity, horizontal drag, landing on the ground), so where it is depends only on the
 * view clock and its seed, never on the frame rate: the same match always looks the same.
 *
 * <p>Module {@code particles}: off (and at low quality) nothing is spawned or drawn; {@code cap} is the live ring size
 * (at most {@link #POOL}), {@code reserve} the slots breath may not take, {@code density} scales every burst. Drawn
 * after the actors and under the rain, the near crowd, the fog and the dusk grade (so dusk darkens the mud too).
 *
 * <p>C-06 (schema 2 emitters): a particle may be textured from the runtime atlas ({@link VfxCatalog.Look}), blended
 * additively, ramp its colour, alpha and size over its life, spin, and leave ghost trails: every one of these is a
 * function of the particle's age (view time minus birth) and its own seed draws, so replay scrubbing keeps working.
 * Particles whose emitter is {@code emissive} are not drawn here but by {@link Emissive}, after the dusk grade. A
 * schema-1 emitter takes exactly the old path (same random draws, same square, same fade).
 */
public final class ParticlePass extends EntitySystem implements DrawPass {

    public static final String MODULE = "particles";
    /** Size of the pool, fixed at construction (the ultra {@code cap}). */
    public static final int POOL = 4096;

    private final ViewFrame view;
    private final VfxCatalog catalog;

    private final float[] x0 = new float[POOL];
    private final float[] y0 = new float[POOL];
    private final float[] z0 = new float[POOL];
    private final float[] vx = new float[POOL];
    private final float[] vy = new float[POOL];
    private final float[] vz = new float[POOL];
    private final float[] life = new float[POOL];
    private final float[] stop = new float[POOL];
    private final float[] size = new float[POOL];
    private final byte[] emitter = new byte[POOL];
    private final boolean[] ambient = new boolean[POOL];
    private final double[] born = new double[POOL];
    private final float[] phase = new float[POOL];
    private int head;
    private int cap;
    private int alive;
    private int aliveAmbient;
    /** C-08: the most ambient particles (breath, haze, embers) alive at once, beside {@code reserve}. */
    private int ambientQuota = POOL;
    private int aliveAdditive;
    private int aliveEmissive;
    private int drawn;
    private long spawned;
    private long rng;

    public ParticlePass(ViewFrame view) {
        this(view, VfxCatalog.load());
    }

    public ParticlePass(ViewFrame view, VfxCatalog catalog) {
        super(SystemPriority.DRAW_VFX);
        this.view = view;
        this.catalog = catalog;
        clear();
    }

    @Override
    public void draw(FrameContext frame) {
        update();
        if (view.draws() && alive > aliveEmissive) {
            render();
        }
    }

    /** Drains the event queue into the pool and counts the live particles; also headless (tests). */
    void update() {
        GraphicsQuality q = view.quality();
        VfxEvents events = view.vfx();
        if (!q.on(MODULE)) {
            events.clear();
            if (alive > 0 || cap != 0) {
                clear();
                cap = 0;
            }
            return;
        }
        int want = Math.max(0, Math.min(POOL, (int) q.knob(MODULE, "cap")));
        if (want != cap) {
            clear();
            cap = want;
        }
        double density = q.knob(MODULE, "density");
        int reserve = (int) q.knob(MODULE, "reserve");
        ambientQuota = q.knobs(MODULE).contains("ambient") ? (int) q.knob(MODULE, "ambient") : POOL;
        double now = view.viewSeconds();
        count(now);
        VfxCatalog.Ground ground = VfxCatalog.Ground.of(view.surface(), view.wetness());
        for (int k = 0; k < events.size(); k++) {
            int s = events.slot(k);
            spawn(events, s, catalog.emitter(events.event(s), ground), density, reserve);
        }
        events.clear();
        count(now);
    }

    private void spawn(VfxEvents events, int s, VfxCatalog.Emitter e, double density, int reserve) {
        if (cap == 0 || e == null) {
            return;
        }
        float strength = events.strength(s);
        int n = (int) Math.round(e.count * density * (0.5 + 0.5 * strength));
        if (n <= 0) {
            return;
        }
        rng = events.seed(s);
        double dx = events.dirX(s);
        double dy = events.dirY(s);
        boolean aimed = dx * dx + dy * dy > 1e-6;
        double base = aimed ? Math.atan2(dy, dx) : 0;
        for (int i = 0; i < n; i++) {
            if (e.ambient && aliveAmbient >= Math.min(cap - reserve, ambientQuota)) {
                return;
            }
            int p = head;
            head = (head + 1) % cap;
            if (ambient[p] && born[p] + life[p] > view.viewSeconds()) {
                aliveAmbient--;
            }
            double angle = aimed ? base + (next() - 0.5) * Math.PI * 1.3 : next() * 2 * Math.PI;
            double speed = lerp(e.speedMin, e.speedMax, next()) * (0.6 + 0.4 * strength);
            x0[p] = events.x(s);
            y0[p] = events.y(s);
            z0[p] = events.z(s);
            vx[p] = (float) (Math.cos(angle) * speed);
            vy[p] = (float) (Math.sin(angle) * speed);
            vz[p] = (float) (lerp(e.upMin, e.upMax, next()) * (0.6 + 0.4 * strength));
            life[p] = (float) lerp(e.lifeMin, e.lifeMax, next());
            size[p] = (float) lerp(e.sizeMin, e.sizeMax, next());
            stop[p] = life[p];
            if (e.gravity > 0) {
                double g = e.gravity;
                double land = (vz[p] + Math.sqrt(vz[p] * vz[p] + 2 * g * Math.max(0, z0[p]))) / g;
                stop[p] = (float) Math.min(life[p], land);
            }
            emitter[p] = (byte) e.index;
            if (e.spin != 0) {
                phase[p] = (float) next();
            }
            ambient[p] = e.ambient;
            born[p] = events.born(s);
            spawned++;
            if (e.ambient) {
                aliveAmbient++;
            }
        }
    }

    private void count(double now) {
        alive = 0;
        aliveAmbient = 0;
        aliveAdditive = 0;
        aliveEmissive = 0;
        for (int p = 0; p < cap; p++) {
            double age = now - born[p];
            if (age >= 0 && age < life[p]) {
                alive++;
                if (ambient[p]) {
                    aliveAmbient++;
                }
                VfxCatalog.Emitter e = catalog.emitter(emitter[p]);
                if (e.emissive) {
                    aliveEmissive++;
                } else if (e.additive) {
                    aliveAdditive++;
                }
            }
        }
    }

    private void clear() {
        java.util.Arrays.fill(born, Double.NEGATIVE_INFINITY);
        java.util.Arrays.fill(life, 0f);
        java.util.Arrays.fill(ambient, false);
        head = 0;
        alive = 0;
        aliveAmbient = 0;
    }

    private double next() {
        rng = rng + 0x9E3779B97F4A7C15L;
        return (VfxEvents.mix(rng) >>> 11) * 0x1.0p-53;
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    /** Where particle slot {@code p} is at view time {@code now}: {@code out = {x, y, z, size}} in metres. */
    private void at(int p, double now, float[] out) {
        double age = now - born[p];
        double t = Math.min(age, stop[p]);
        VfxCatalog.Emitter e = catalog.emitter(emitter[p]);
        double d = e.drag > 0 ? (1 - Math.exp(-e.drag * t)) / e.drag : t;
        out[0] = (float) (x0[p] + vx[p] * d);
        out[1] = (float) (y0[p] + vy[p] * d);
        out[2] = (float) Math.max(0, z0[p] + vz[p] * t - 0.5 * e.gravity * t * t);
        double sz = size[p] + e.grow * age;
        if (e.sizeRamp) {
            sz *= lerp(e.size0, e.size1, Math.min(1, Math.max(0, age / life[p])));
        }
        out[3] = (float) sz;
    }

    private final float[] pos = new float[4];

    private void render() {
        Batch batch = view.batch();
        batch.begin();
        drawn = 0;
        drawSet(batch, false, false);
        if (aliveAdditive > 0) {
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
            drawSet(batch, false, true);
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        }
        ViewColors.white(batch);
        batch.end();
    }

    /** The emissive half ({@link Emissive}): normal blend first, then additive, one blend switch each way. */
    private void renderEmissive() {
        Batch batch = view.batch();
        batch.begin();
        drawSet(batch, true, false);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        drawSet(batch, true, true);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        ViewColors.white(batch);
        batch.end();
    }

    /** Draws the live particles whose emitter has this {@code emissive} and {@code additive} setting. */
    private void drawSet(Batch batch, boolean emissive, boolean additive) {
        ViewCamera cam = view.viewCamera();
        ViewArt art = view.art();
        double now = view.viewSeconds();
        for (int p = 0; p < cap; p++) {
            double age = now - born[p];
            if (age < 0 || age >= life[p]) {
                continue;
            }
            VfxCatalog.Emitter e = catalog.emitter(emitter[p]);
            if (e.emissive != emissive || e.additive != additive) {
                continue;
            }
            float u = (float) Math.min(1, age / life[p]);
            int rgb = e.rgb0 == e.rgb1 ? e.rgb0 : ArtMath.mix(e.rgb0, e.rgb1, u);
            float alpha = e.alphaRamp ? (float) lerp(e.alpha0, e.alpha1, u) : e.alpha * Math.min(1f, (1 - u) * 1.6f);
            TextureRegion region = e.look == VfxCatalog.Look.SQUARE ? art.white() : art.look(e.look);
            for (int g = 0; g <= e.ghosts; g++) {
                double t = now - g * e.ghostDt;
                if (t < born[p]) {
                    break;
                }
                float fade = g == 0 ? 1f : (1f - g / (float) (e.ghosts + 1)) * 0.6f;
                drawOne(batch, cam, region, e, p, t, rgb, alpha * fade, g == 0 ? 1f : 1f - 0.12f * g, g == 0);
            }
        }
    }

    private void drawOne(Batch batch, ViewCamera cam, TextureRegion region, VfxCatalog.Emitter e, int p, double t,
            int rgb, float alpha, float shrink, boolean count) {
        at(p, t, pos);
        float px = (float) Math.max(1, Math.round(pos[3] * shrink * cam.scale(pos[1])));
        float py = e.look == VfxCatalog.Look.SQUARE ? px
                : Math.max(1, Math.round(px * region.getRegionHeight() / (float) region.getRegionWidth()));
        float sx = (float) Math.round(cam.screenX(pos[0], pos[1]) - px / 2);
        float sy = (float) Math.round(cam.screenY(pos[1], pos[2]));
        if (sx + px < 0 || sx > cam.orthoWidth() || sy + px < 0 || sy > cam.orthoHeight()) {
            return;
        }
        ViewColors.set(batch, rgb, alpha);
        if (e.spin != 0) {
            batch.draw(region, sx, sy, px / 2, py / 2, px, py, 1f, 1f, (float) Math.toDegrees(turn(p, t, e)));
        } else {
            batch.draw(region, sx, sy, px, py);
        }
        if (count) {
            drawn++;
        }
    }

    /** Rotation of particle {@code p} at view time {@code t}, radians: its own phase plus spin times age, either way. */
    double turn(int p, double t, VfxCatalog.Emitter e) {
        return (phase[p] < 0.5f ? 1 : -1) * e.spin * (t - born[p]) + phase[p] * 2 * Math.PI;
    }

    /**
     * C-06: the emissive layer. Drawn after the dusk grade (flames, sparks, lit things the grade must not dim); the
     * particles are the pool of the {@link ParticlePass} it was made with, which also spawns them.
     */
    public static final class Emissive extends EntitySystem implements DrawPass {
        private final ViewFrame view;
        private final ParticlePass pool;
        private final ExhibitionLamps lamps = new ExhibitionLamps();
        private final double[] mothOut = new double[4];
        private final float[] mothX = new float[MOTH_MAX];
        private final float[] mothY = new float[MOTH_MAX];
        private final float[] mothZ = new float[MOTH_MAX];
        private final float[] mothA = new float[MOTH_MAX];
        private int moths;

        public Emissive(ViewFrame view, ParticlePass pool) {
            super(SystemPriority.DRAW_EMISSIVE);
            this.view = view;
            this.pool = pool;
        }

        @Override
        public void draw(FrameContext frame) {
            collectMoths();
            if (!view.draws()) {
                return;
            }
            if (pool.aliveEmissive > 0) {
                pool.renderEmissive();
            }
            if (moths > 0) {
                drawMoths();
            }
        }

        /**
         * C-07: this frame's lamp moths (also headless). Only on an exhibition night with a plan, around the lamps
         * that burn (the plan's failure puts them out and the moths leave), on a mild clear evening
         * ({@link VfxEventPass#coldness} 0, no rain or fog) and where the quality level's {@code moths} knob allows.
         */
        void collectMoths() {
            moths = 0;
            VfxCatalog.Moths m = pool.catalog.moths();
            ExhibitionPlan plan = view.exhibitionPlan();
            GraphicsQuality q = view.quality();
            if (m == null || plan == null || !view.exhibition() || view.pitch() == null || view.kickOff() == null
                    || !q.on(LightPass.MODULE) || !q.knobs(LightPass.MODULE).contains(LightPass.MOTHS_KNOB)) {
                return;
            }
            int per = Math.min(m.perLamp(), Math.round(q.knob(LightPass.MODULE, LightPass.MOTHS_KNOB)));
            if (per <= 0 || VfxEventPass.coldness(view.kickOff(), view.surface(), view.wetness()) > 0
                    || ViewWeather.of(view.wetness(), view.surface()) != ViewWeather.Kind.CLEAR
                    || ViewWeather.fog(view.wetness(), view.surface()) > CastShadow.OVERCAST_FOG) {
                return;
            }
            double seconds = view.tick() * view.tickSeconds();
            double darkness = LightGrade.darkness(LightGrade.elevationAt(view.kickOff(), seconds, view.latitude(),
                    view.longitude()));
            double fade = ViewLights.lampFade(darkness);
            if (fade <= 0) {
                return;
            }
            lamps.set(plan, view.pitch().halfLength(), view.pitch().halfWidth());
            double height = lamps.spec().height();
            double t = view.viewSeconds();
            int limit = Math.min(MOTH_MAX, m.max());
            for (int i = 0; i < lamps.size(); i++) {
                double lit = fade * ExhibitionLamps.level(plan, i, seconds);
                if (lit < m.minLamp()) {
                    continue;
                }
                for (int k = 0; k < per && moths < limit; k++) {
                    ExhibitionLamps.moth(m, i, k, lamps.x(i), lamps.y(i), height, t, mothOut);
                    mothX[moths] = (float) mothOut[0];
                    mothY[moths] = (float) mothOut[1];
                    mothZ[moths] = (float) mothOut[2];
                    mothA[moths++] = (float) (mothOut[3] * lit * m.alpha());
                }
            }
        }

        private void drawMoths() {
            VfxCatalog.Moths m = pool.catalog.moths();
            ViewCamera cam = view.viewCamera();
            Batch batch = view.batch();
            TextureRegion region = view.art().look(VfxCatalog.Look.SPARK);
            batch.begin();
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
            for (int i = 0; i < moths; i++) {
                float px = (float) Math.max(2, Math.round(m.size() * cam.scale(mothY[i])));
                float sx = (float) Math.round(cam.screenX(mothX[i], mothY[i]) - px / 2);
                float sy = (float) Math.round(cam.screenY(mothY[i], mothZ[i]));
                if (sx + px < 0 || sx > cam.orthoWidth() || sy + px < 0 || sy > cam.orthoHeight()) {
                    continue;
                }
                ViewColors.set(batch, m.rgb(), mothA[i]);
                batch.draw(region, sx, sy, px, px);
            }
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            ViewColors.white(batch);
            batch.end();
        }

        /** Moths of the last collected frame. */
        public int mothCount() {
            return moths;
        }

        /** Field {@code f} (0 x, 1 y, 2 z, 3 brightness) of moth {@code i} of the last collected frame. */
        public float moth(int i, int f) {
            return f == 0 ? mothX[i] : f == 1 ? mothY[i] : f == 2 ? mothZ[i] : mothA[i];
        }
    }

    /** Most lamp moths drawn at once (the hard size of the buffers). */
    static final int MOTH_MAX = 128;

    // ---- headless reading (tests) ----------------------------------------------------------------------------------

    /** Particles alive at the last update. */
    public int alive() {
        return alive;
    }

    /** Live particles of additive emitters (not counting emissive ones). */
    public int aliveAdditive() {
        return aliveAdditive;
    }

    /** C-04: gives the light map a light for each live particle of an emitter that declares {@code light}. */
    void addLights(ViewLights out) {
        double now = view.viewSeconds();
        for (int p = 0; p < cap; p++) {
            double age = now - born[p];
            if (age < 0 || age >= life[p]) {
                continue;
            }
            VfxCatalog.Emitter e = catalog.emitter(emitter[p]);
            if (e.light <= 0) {
                continue;
            }
            at(p, now, pos);
            double u = age / life[p];
            if (!out.add(pos[0], pos[1], LIGHT_REACH_M * e.light, e.rgb0, Math.min(1, e.light) * (1 - u), 0)) {
                return;
            }
        }
    }

    /** Reach in metres of a particle light of strength 1. placeholder */
    static final double LIGHT_REACH_M = 6;

    /** Live particles of emissive emitters (drawn by {@link Emissive}). */
    public int aliveEmissive() {
        return aliveEmissive;
    }

    /** Rotation phase of slot {@code p} in [0, 1) (0 for an emitter that does not spin). */
    float phase(int p) {
        return phase[p];
    }

    /** Breath clouds alive at the last update. */
    public int aliveAmbient() {
        return aliveAmbient;
    }

    /** Particles spawned since the start. */
    public long spawned() {
        return spawned;
    }

    /** The live ring size (the {@code cap} knob, at most {@link #POOL}; 0 when the module is off). */
    public int cap() {
        return cap;
    }

    /** Length of the pool's arrays: always {@link #POOL} (the pool never grows). */
    public int poolLength() {
        return born.length;
    }

    /** Particles drawn in the last frame (0 headless). */
    public int drawn() {
        return drawn;
    }

    /** Ids of the emitters with live particles now, counted per catalogue index. */
    public int[] aliveByEmitter() {
        int[] n = new int[catalog.emitters().size()];
        double now = view.viewSeconds();
        for (int p = 0; p < cap; p++) {
            double age = now - born[p];
            if (age >= 0 && age < life[p]) {
                n[emitter[p]]++;
            }
        }
        return n;
    }

    /** A fingerprint of every live particle's place at the current view time (the same match gives the same). */
    public long fingerprint() {
        long h = 1125899906842597L;
        double now = view.viewSeconds();
        float[] out = new float[4];
        for (int p = 0; p < cap; p++) {
            double age = now - born[p];
            if (age < 0 || age >= life[p]) {
                continue;
            }
            at(p, now, out);
            for (float f : out) {
                h = 31 * h + Float.floatToIntBits(f);
            }
            h = 31 * h + emitter[p];
        }
        return h;
    }

    public VfxCatalog catalog() {
        return catalog;
    }
}

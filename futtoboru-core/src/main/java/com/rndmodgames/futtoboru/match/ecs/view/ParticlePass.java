// Shape of DarkBlade's Particles / ParticleSystem (fixed pool of parallel arrays, oldest recycled), ported under D23/D24.
package com.rndmodgames.futtoboru.match.ecs.view;

import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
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
    private int head;
    private int cap;
    private int alive;
    private int aliveAmbient;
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
        if (view.draws() && alive > 0) {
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
        if (cap == 0) {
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
            if (e.ambient && aliveAmbient >= cap - reserve) {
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
        for (int p = 0; p < cap; p++) {
            double age = now - born[p];
            if (age >= 0 && age < life[p]) {
                alive++;
                if (ambient[p]) {
                    aliveAmbient++;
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
        out[3] = (float) (size[p] + e.grow * age);
    }

    private final float[] pos = new float[4];

    private void render() {
        ViewCamera cam = view.viewCamera();
        TextureRegion white = view.art().white();
        Batch batch = view.batch();
        double now = view.viewSeconds();
        drawn = 0;
        batch.begin();
        for (int p = 0; p < cap; p++) {
            double age = now - born[p];
            if (age < 0 || age >= life[p]) {
                continue;
            }
            at(p, now, pos);
            VfxCatalog.Emitter e = catalog.emitter(emitter[p]);
            float px = (float) Math.max(1, Math.round(pos[3] * cam.scale(pos[1])));
            float sx = (float) Math.round(cam.screenX(pos[0], pos[1]) - px / 2);
            float sy = (float) Math.round(cam.screenY(pos[1], pos[2]));
            if (sx + px < 0 || sx > cam.orthoWidth() || sy + px < 0 || sy > cam.orthoHeight()) {
                continue;
            }
            float fade = (float) (1 - age / life[p]);
            ViewColors.set(batch, e.rgb, e.alpha * Math.min(1f, fade * 1.6f));
            batch.draw(white, sx, sy, px, px);
            drawn++;
        }
        ViewColors.white(batch);
        batch.end();
    }

    // ---- headless reading (tests) ----------------------------------------------------------------------------------

    /** Particles alive at the last update. */
    public int alive() {
        return alive;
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

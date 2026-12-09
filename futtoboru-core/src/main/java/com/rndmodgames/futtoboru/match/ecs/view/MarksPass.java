// Pattern of DarkBlade's GroundMarks / FootprintSystem (fixed parallel arrays, oldest recycled, cap from quality), ported under D23/D24.
package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.Arrays;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.PatchPitch;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.ui.gfx.TickGate;

/**
 * Where the play wore the pitch (E-21h). A one-metre grid of wear is built up from the interpolated player positions
 * (view side only, never hashed): a body standing or running in a cell adds to it, more in the goalmouths and the
 * centre. Wet ground shows the wear as dark mud, dry ground as lighter scuffs. On wet ground short studmark skids are
 * left where a body brakes or turns sharply, and mud splashes where it charges; a fixed ring of decals recycles the
 * oldest ({@code GroundMarks}). Drawn over the pitch and under the shadows.
 *
 * <p>VIEW-SURFACE: wear builds faster on wet and heavy ground (by the last quarter of a wet match the goalmouths are
 * mud); prints are left in snow or frost and, shorter-lived, in the mud of a heavy pitch; the puddle cells come from the
 * ground seed, so the same ground floods in the same places; a ball landing in a puddle splashes ({@link
 * VfxEventPass}, event {@code PUDDLE}). All buffers are fixed once the grid is built: nothing grows per frame.
 *
 * <p>Module {@code marks}: off draws and records nothing; {@code ticks} gates the work ({@link TickGate}); {@code cap}
 * is the decal ring size (0 = no decals); {@code wear}, {@code prints} and {@code puddles} switch each effect (all off
 * at low). {@link #update(double)} also works headless (tests).
 */
public final class MarksPass extends EntitySystem implements DrawPass {

    public static final String MODULE = "marks";

    /**
     * Wear a body adds per second standing in a cell, before the goalmouth and wet-ground weights. Halved when the
     * live viewer started to wear at all (VIEW-SURFACE): a wet goalmouth is mud by the last quarter, a dry one scuffed.
     * placeholder (D30)
     */
    static final double WEAR_PER_SECOND = 0.006;
    /** Speed (m/s) above which a body counts as charging. */
    static final double CHARGE_SPEED = 6.0;
    /** Speed lost (m/s, over one simulation tick) that counts as braking. */
    static final double BRAKE_DROP = 1.2;
    /** Heading change (radians, over one simulation tick) that counts as a sharp turn. */
    static final double TURN_ANGLE = 0.5;
    /** Lowest speed at which a turn is read (below it the heading is noise). */
    static final double TURN_MIN_SPEED = 2.0;
    /** Match seconds a decal lasts. */
    static final double DECAL_LIFE = 600;
    /** Margin of the grid outside the touchlines and goal lines, metres. */
    static final int MARGIN = 3;

    public static final int SKID = 0;
    public static final int SPLASH = 1;
    /** A footprint in snow (placeholder numbers, D30). */
    public static final int PRINT = 2;
    /** VIEW-SURFACE: a footprint in the mud of a heavy pitch (placeholder numbers, D30). */
    public static final int MUD_PRINT = 3;

    /** Match seconds a print in mud lasts: the next feet and the rain smear it sooner than snow does. placeholder (D30) */
    static final double MUD_PRINT_LIFE = 900;
    /** Wetness from which a soft pitch takes prints (a WET or MUDDY surface takes them from {@link PitchConditions#RAIN}). */
    static final double MUD_PRINT_WETNESS = 0.5;
    /** Extra wear on a waterlogged pitch: the wear rate is multiplied by up to 1 + this. placeholder (D30) */
    static final double WET_WEAR = 2.0;
    /** Extra wear on a MUDDY surface on top of the wetness. placeholder (D30) */
    static final double HEAVY_WEAR = 0.5;
    /** Knobs of the marks module that switch each effect. */
    public static final String WEAR = "wear";
    public static final String PRINTS = "prints";
    public static final String PUDDLES = "puddles";

    /** Match seconds a footprint lasts: it fades slowly, snow keeps it far longer than mud keeps a stud mark. */
    static final double PRINT_LIFE = 1800;
    /** Ground distance (m) a man covers between two prints, and the sideways offset of each foot (m). */
    static final double PRINT_STRIDE = 0.9;
    static final double PRINT_SIDE = 0.12;

    /** Puddles: level gained per second at full wetness on a fully worn cell, and one cell in this many can hold one. */
    static final double PUDDLE_RATE = 0.05;
    static final int PUDDLE_EVERY = 5;
    /** A cell shows a puddle from this level; ripple length (s) after a man or the ball crosses one. */
    static final float PUDDLE_MIN = 0.08f;
    static final float RIPPLE_SECONDS = 1.2f;
    private static final int WATER = 0x5E7F96;

    private static final int MUD = 0x3A2C1A;
    private static final int SCUFF = 0xC2B48E;
    private static final int STUD = 0x2B2014;
    private static final int SNOW_SHADE = 0x6F7C8E;
    private static final int MUD_PRINT_SHADE = 0x2A1E10;

    private final ViewFrame view;
    private final InterpolationPass interpolation;
    private final ComponentMapper<IdentityComponent> ids = ComponentMapper.getFor(IdentityComponent.class);
    private final TickGate gate = new TickGate(1);

    private float[] wear = new float[0];
    private float[] puddle = new float[0];
    private float[] ripple = new float[0];
    private int puddleCellsDrawn;
    private int cols;
    private int rows;
    private double minX;
    private double minY;
    private long puddleSeed = Long.MIN_VALUE;

    // last seen simulation velocity per transform slot (first-capture order)
    private double[] lastVx = new double[32];
    private double[] lastVy = new double[32];
    private long[] lastTick = newTicks(32, 0);
    // last footprint position and step count per transform slot
    private double[] printX = new double[32];
    private double[] printY = new double[32];
    private int[] steps = new int[32];
    private boolean[] printKnown = new boolean[32];

    // decal ring
    private float[] dx = new float[0];
    private float[] dy = new float[0];
    private float[] dAngle = new float[0];
    private float[] dSize = new float[0];
    private byte[] dKind = new byte[0];
    private double[] dBorn = new double[0];
    private int decalHead;
    private int decalCount;
    private double matchSeconds;
    private int cellsDrawn;

    /** MD-02b side marks: width across (m) and alpha of the ground spot under each man. */
    static final double SIDE_MARK_M = 1.0;
    static final float SIDE_MARK_ALPHA = 0.7f;
    private final ComponentMapper<BodyComponent> bodies = ComponentMapper.getFor(BodyComponent.class);
    private double[] sideX = new double[32];
    private double[] sideY = new double[32];
    private int[] sideRgb = new int[32];
    private boolean[] sideKeeper = new boolean[32];
    private int sideCount;

    public MarksPass(ViewFrame view, InterpolationPass interpolation) {
        super(SystemPriority.DRAW_MARKS);
        this.view = view;
        this.interpolation = interpolation;
    }

    private static long[] newTicks(int size, int from) {
        long[] a = new long[size];
        Arrays.fill(a, from, size, -1L);
        return a;
    }

    @Override
    public void draw(FrameContext frame) {
        cellsDrawn = 0;
        puddleCellsDrawn = 0;
        collectSideMarks();
        if (view.draws()) {
            renderSideMarks();
        }
        if (!view.quality().on(MODULE)) {
            return;
        }
        gate.setTicks(view.quality().ticks(MODULE));
        if (!view.paused() && gate.open((float) frame.frameSeconds())) {
            // the cast matters: a float argument would pick Ashley's empty EntitySystem.update(float), and the
            // live viewer never wore the pitch (VIEW-SURFACE bug fix)
            update((double) gate.period());
        }
        if (view.draws()) {
            render();
        }
    }

    /** Adds {@code dt} seconds of wear from the current view transforms and leaves decals where bodies brake or turn. */
    public void update(double dt) {
        ensureGrid();
        matchSeconds = view.tick() * view.tickSeconds();
        double hl = view.pitch().halfLength();
        boolean wet = wet();
        boolean wearOn = knobOn(WEAR);
        boolean puddlesOn = wet && knobOn(PUDDLES);
        int printKind = knobOn(PRINTS) ? printKind() : -1;
        double wearScale = wearScale(view.wetness(), view.surface());
        ensureSlots(interpolation.size());
        if (puddlesOn) {
            growPuddles(dt, hl);
        }
        for (int i = 0; i < interpolation.size(); i++) {
            ViewTransform t = interpolation.get(i);
            IdentityComponent id = ids.get(t.entity);
            if (id != null && puddlesOn && id.role != SpawnRole.CROWD_SECTION) {
                touchPuddle(t.x, t.y);
            }
            if (id == null || id.role == SpawnRole.BALL || id.role == SpawnRole.CROWD_SECTION) {
                continue;
            }
            if (printKind >= 0) {
                leavePrint(i, t, printKind);
            }
            int c = (int) Math.floor(t.x - minX);
            int r = (int) Math.floor(t.y - minY);
            if (wearOn && c >= 0 && c < cols && r >= 0 && r < rows) {
                double w = WEAR_PER_SECOND * wearScale * dt * (1 + 2.5 * ViewWeather.playWeight(t.x, t.y, hl));
                wear[r * cols + c] = (float) Math.min(1, wear[r * cols + c] + w);
            }
            if (wet) {
                readMotion(i, t);
            }
        }
    }

    /**
     * How much faster the turf wears on this ground: 1 dry, up to {@code 1 + WET_WEAR} waterlogged, more again on a
     * MUDDY surface; frozen ground does not cut up. placeholder (D30)
     */
    public static double wearScale(double wetness, Surface surface) {
        if (surface == Surface.FROZEN) {
            return 0.5;
        }
        double w = 1 + WET_WEAR * Math.min(1, Math.max(0, wetness) / PitchConditions.WATERLOGGED);
        return surface == Surface.MUDDY ? w + HEAVY_WEAR : w;
    }

    /** The print this ground takes: {@link #PRINT} in snow or frost, {@link #MUD_PRINT} in deep mud, else -1. */
    private int printKind() {
        Surface s = view.surface();
        if (s == Surface.FROZEN) {
            return PRINT;
        }
        double wet = view.wetness();
        boolean soft = s == Surface.WET || s == Surface.MUDDY;
        return wet >= MUD_PRINT_WETNESS || (soft && wet >= PitchConditions.RAIN) ? MUD_PRINT : -1;
    }

    private boolean knobOn(String knob) {
        return view.quality().knob(MODULE, knob) > 0;
    }

    private void leavePrint(int i, ViewTransform t, int kind) {
        if (!printKnown[i]) {
            printKnown[i] = true;
            printX[i] = t.x;
            printY[i] = t.y;
            return;
        }
        double mx = t.x - printX[i];
        double my = t.y - printY[i];
        double d = Math.hypot(mx, my);
        if (d < PRINT_STRIDE) {
            return;
        }
        if (d < 3) { // a longer jump is a restart, not a stride
            double heading = Math.atan2(my, mx);
            double side = (steps[i]++ & 1) == 0 ? PRINT_SIDE : -PRINT_SIDE;
            addDecal(kind, t.x - Math.sin(heading) * side, t.y + Math.cos(heading) * side, heading, 0.35);
        }
        printX[i] = t.x;
        printY[i] = t.y;
    }

    private void growPuddles(double dt, double hl) {
        float cap = (float) Math.min(1, view.wetness() * 1.5);
        double rate = PUDDLE_RATE * dt * view.wetness();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int k = r * cols + c;
                if (ripple[k] > 0) {
                    ripple[k] = (float) Math.max(0, ripple[k] - dt);
                }
                if (!puddleCell(c, r, puddleSeed)) {
                    continue;
                }
                double low = 0.6 * wear[k] + 0.4 * Math.min(1, ViewWeather.playWeight(minX + c + 0.5, minY + r + 0.5, hl));
                if (low > 0.05 && puddle[k] < cap) {
                    puddle[k] = (float) Math.min(cap, puddle[k] + rate * low);
                }
            }
        }
    }

    /** A few cells only can hold a puddle, picked by a hash of the cell and the ground seed so the patches stay put. */
    static boolean puddleCell(int c, int r, long seed) {
        int h = c * 73856093 ^ r * 19349663 ^ (int) (seed ^ seed >>> 32) * 83492791;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return (h & 0x7FFFFFFF) % PUDDLE_EVERY == 0;
    }

    private void touchPuddle(double x, double y) {
        int k = cell(x, y);
        if (k >= 0 && puddle[k] >= PUDDLE_MIN) {
            ripple[k] = RIPPLE_SECONDS;
        }
    }

    private void readMotion(int i, ViewTransform t) {
        if (t.tick() == lastTick[i] || t.tick() < 0) {
            return;
        }
        double ts = view.tickSeconds();
        double vx = (t.currX() - t.prevX()) / ts;
        double vy = (t.currY() - t.prevY()) / ts;
        double speed = Math.hypot(vx, vy);
        if (teleport(vx, vy)) {
            // FIX-VIEW-BALL-LINES: the half-time change of ends (or a restart) moves a man across the pitch in one
            // tick; read as running it left a studmark tens of metres long, a line across the screen for 10 minutes
            lastVx[i] = 0;
            lastVy[i] = 0;
            lastTick[i] = t.tick();
            return;
        }
        double oldSpeed = Math.hypot(lastVx[i], lastVy[i]);
        boolean known = lastTick[i] >= 0 && t.tick() - lastTick[i] == 1;
        if (known) {
            double turn = 0;
            if (speed > TURN_MIN_SPEED && oldSpeed > TURN_MIN_SPEED) {
                turn = Math.abs(Math.atan2(vx * lastVy[i] - vy * lastVx[i], vx * lastVx[i] + vy * lastVy[i]));
            }
            if (brakeDrop(lastVx[i], lastVy[i], vx, vy) > 0) {
                addDecal(SKID, t.currX(), t.currY(), Math.atan2(lastVy[i], lastVx[i]), 0.8 + 0.1 * oldSpeed);
            } else if (turn > TURN_ANGLE) {
                addDecal(SKID, t.currX(), t.currY(), Math.atan2(vy, vx) + Math.PI / 2, 0.7);
            } else if (speed > CHARGE_SPEED && speed >= oldSpeed) {
                addDecal(SPLASH, t.currX(), t.currY(), Math.atan2(vy, vx), 0.5);
            }
        }
        lastVx[i] = vx;
        lastVy[i] = vy;
        lastTick[i] = t.tick();
    }

    private void addDecal(int kind, double x, double y, double angle, double size) {
        int cap = (int) view.quality().knob(MODULE, "cap");
        if (cap <= 0) {
            return;
        }
        if (dx.length != cap) {
            resizeDecals(cap);
        }
        int slot = (decalHead + decalCount) % cap;
        if (decalCount == cap) {
            decalHead = (decalHead + 1) % cap;
        } else {
            decalCount++;
        }
        dx[slot] = (float) x;
        dy[slot] = (float) y;
        dAngle[slot] = (float) angle;
        dSize[slot] = (float) size;
        dKind[slot] = (byte) kind;
        dBorn[slot] = matchSeconds;
    }

    private void resizeDecals(int cap) {
        dx = new float[cap];
        dy = new float[cap];
        dAngle = new float[cap];
        dSize = new float[cap];
        dKind = new byte[cap];
        dBorn = new double[cap];
        decalHead = 0;
        decalCount = 0;
    }

    private boolean wet() {
        return view.surface() != Surface.FROZEN && view.wetness() >= PitchConditions.DAMP;
    }

    private void ensureSlots(int n) {
        if (n > lastTick.length) {
            int old = lastTick.length;
            int size = Math.max(n, old * 2);
            lastVx = Arrays.copyOf(lastVx, size);
            lastVy = Arrays.copyOf(lastVy, size);
            lastTick = Arrays.copyOf(lastTick, size);
            printX = Arrays.copyOf(printX, size);
            printY = Arrays.copyOf(printY, size);
            steps = Arrays.copyOf(steps, size);
            printKnown = Arrays.copyOf(printKnown, size);
            Arrays.fill(lastTick, old, size, -1L);
        }
    }

    private void ensureGrid() {
        if (puddleSeed != view.mudSeed()) {
            puddleSeed = view.mudSeed();
            Arrays.fill(puddle, 0);
        }
        if (wear.length == 0) {
            double hl = view.pitch().halfLength();
            double hw = view.pitch().halfWidth();
            minX = Math.floor(-hl) - MARGIN;
            minY = Math.floor(-hw) - MARGIN;
            cols = (int) Math.ceil(2 * hl) + 2 * MARGIN + 1;
            rows = (int) Math.ceil(2 * hw) + 2 * MARGIN + 1;
            wear = new float[cols * rows];
            puddle = new float[cols * rows];
            ripple = new float[cols * rows];
            seedFromTurf(hl, hw);
        }
    }

    /** Highest wear the ground's turf state gives a cell at kick-off (bare turf is not yet all mud). placeholder (D30) */
    static final float TURF_START_MAX = 0.85f;

    /**
     * WEAR-01: the match starts on the ground's worn turf ({@link ViewFrame#turf()}): the wear grid begins from the
     * coarse turf cells, blended smoothly and shaped by where the play wears (goalmouths, centre). Fresh turf (null)
     * leaves the grid empty as before. View only.
     */
    private void seedFromTurf(double hl, double hw) {
        float[] turf = view.turf();
        if (turf == null || turf.length != PatchPitch.COLS * PatchPitch.ROWS) {
            return;
        }
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                double x = minX + c + 0.5;
                double y = minY + r + 0.5;
                if (Math.abs(x) > hl || Math.abs(y) > hw) {
                    continue;
                }
                double shape = 0.45 + 0.55 * Math.min(1, 1.6 * ViewWeather.playWeight(x, y, hl));
                wear[r * cols + c] = (float) Math.min(TURF_START_MAX, sampleTurf(turf, x, y, hl, hw) * shape);
            }
        }
    }

    /** The turf cells blended smoothly at a ground point (as {@link PatchTint#level}). */
    static double sampleTurf(float[] cells, double wx, double wy, double hl, double hw) {
        double gx = (wx + hl) / (2 * hl) * PatchPitch.COLS - 0.5;
        double gy = (wy + hw) / (2 * hw) * PatchPitch.ROWS - 0.5;
        int c0 = (int) Math.floor(gx);
        int r0 = (int) Math.floor(gy);
        double fx = gx - c0;
        double fy = gy - r0;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        int c1 = Math.max(0, Math.min(PatchPitch.COLS - 1, c0 + 1));
        int r1 = Math.max(0, Math.min(PatchPitch.ROWS - 1, r0 + 1));
        c0 = Math.max(0, Math.min(PatchPitch.COLS - 1, c0));
        r0 = Math.max(0, Math.min(PatchPitch.ROWS - 1, r0));
        double top = cells[r0 * PatchPitch.COLS + c0] * (1 - fx) + cells[r0 * PatchPitch.COLS + c1] * fx;
        double bottom = cells[r1 * PatchPitch.COLS + c0] * (1 - fx) + cells[r1 * PatchPitch.COLS + c1] * fx;
        return top * (1 - fy) + bottom * fy;
    }

    private void render() {
        if (wear.length == 0) {
            return;
        }
        ViewCamera cam = view.viewCamera();
        TextureRegion white = view.art().white();
        Batch batch = view.batch();
        boolean wet = wet();
        int base = wet ? MUD : SCUFF;
        float red = (base >> 16 & 0xFF) / 255f;
        float green = (base >> 8 & 0xFF) / 255f;
        float blue = (base & 0xFF) / 255f;
        double mudLevel = ViewWeather.mud(view.wetness(), matchSeconds);
        float gain = wet ? (float) (0.35 + 0.25 * mudLevel) : 0.22f;
        boolean wearOn = knobOn(WEAR);
        batch.begin();
        for (int r = 0; r < rows && wearOn; r++) {
            double y0 = minY + r;
            float s0 = (float) cam.screenY(y0, 0);
            float h = (float) cam.screenY(y0 + 1, 0) - s0;
            if (s0 + h < 0 || s0 > cam.viewHeight()) {
                continue;
            }
            for (int c = 0; c < cols; c++) {
                float w = wear[r * cols + c];
                if (w < 0.05f) {
                    continue;
                }
                double x0 = minX + c;
                float sx = (float) cam.screenX(x0, y0 + 0.5);
                float sw = (float) (cam.screenX(x0 + 1, y0 + 0.5) - sx);
                batch.setColor(red, green, blue, Math.min(0.6f, w * gain));
                batch.draw(white, sx, s0, sw + 1, Math.max(1, h + 1));
                cellsDrawn++;
            }
        }
        for (int k = 0; k < decalCount; k++) {
            int i = (decalHead + k) % dx.length;
            double age = matchSeconds - dBorn[i];
            double life = life(dKind[i]);
            if (age > life) {
                continue;
            }
            float fade = (float) (1 - age / life);
            float len = (float) Math.max(1, dSize[i] * cam.scale(dy[i]));
            float sx = (float) cam.screenX(dx[i], dy[i]);
            float sy = (float) cam.screenY(dy[i], 0);
            if (dKind[i] == PRINT || dKind[i] == MUD_PRINT) {
                float ph = Math.max(1, len * 0.6f);
                ViewColors.set(batch, dKind[i] == PRINT ? SNOW_SHADE : MUD_PRINT_SHADE, 0.45f * fade);
                batch.draw(view.art().ellipse(), sx - len / 4, sy - ph / 2, Math.max(1, len / 2), ph);
            } else if (dKind[i] == SKID) {
                ViewColors.set(batch, STUD, 0.5f * fade);
                float squash = (float) (cam.height() / cam.depth(dy[i]));
                float ang = (float) Math.toDegrees(Math.atan2(Math.sin(dAngle[i]) * squash, Math.cos(dAngle[i])));
                batch.draw(white, sx - len / 2, sy, len / 2, 0.5f, len, 1, 1, 1, ang);
            } else {
                ViewColors.set(batch, MUD, 0.55f * fade);
                batch.draw(white, sx - len / 2, sy - len / 4, len, Math.max(1, len / 2));
            }
        }
        renderPuddles(cam, batch);
        ViewColors.white(batch);
        batch.end();
    }

    private void renderPuddles(ViewCamera cam, Batch batch) {
        if (!wet() || !knobOn(PUDDLES)) {
            return;
        }
        TextureRegion ellipse = view.art().ellipse();
        for (int r = 0; r < rows; r++) {
            double y0 = minY + r;
            float s0 = (float) cam.screenY(y0, 0);
            float h = (float) cam.screenY(y0 + 1, 0) - s0;
            if (s0 + h < 0 || s0 > cam.viewHeight()) {
                continue;
            }
            for (int c = 0; c < cols; c++) {
                int k = r * cols + c;
                float p = puddle[k];
                if (p < PUDDLE_MIN) {
                    continue;
                }
                double x0 = minX + c;
                float sx = (float) cam.screenX(x0, y0 + 0.5);
                float sw = (float) (cam.screenX(x0 + 1, y0 + 0.5) - sx);
                float grow = 0.5f + 0.5f * p;
                ViewColors.set(batch, WATER, Math.min(0.7f, 0.25f + 0.4f * p));
                batch.draw(ellipse, sx + sw * (1 - grow) / 2, s0 + h * (1 - grow) / 2, sw * grow, Math.max(1, h * grow));
                puddleCellsDrawn++;
                if (ripple[k] > 0) {
                    float t = 1 - ripple[k] / RIPPLE_SECONDS;
                    float rw = sw * (0.3f + 0.7f * t);
                    float rh = Math.max(1, h * (0.3f + 0.7f * t));
                    ViewColors.set(batch, 0xDDEBF5, 0.5f * (1 - t));
                    batch.draw(ellipse, sx + (sw - rw) / 2, s0 + (h - rh) / 2, rw, rh);
                }
            }
        }
    }

    /**
     * MD-02b: one ground mark per man in his side's colour ({@link ViewFrame#sideColour}), the keeper's a ring (an
     * inner spot in the neutral that stands out from his side's colour). Drawn in every quality: it is how the eye
     * tells the sides apart. Fills the marks also headless (tests).
     */
    public void collectSideMarks() {
        sideCount = 0;
        // VIEW-NOKEEPER: the ring goes to the man holding his side's keeper slot; none on a side without a keeper
        int homeKeeper = ViewKeepers.keeperSlot(getEngine(), Team.HOME);
        int awayKeeper = ViewKeepers.keeperSlot(getEngine(), Team.AWAY);
        for (int i = 0; i < interpolation.size(); i++) {
            ViewTransform t = interpolation.get(i);
            IdentityComponent id = ids.get(t.entity);
            if (id == null || (id.role != SpawnRole.HOME_PLAYER && id.role != SpawnRole.AWAY_PLAYER)) {
                continue;
            }
            BodyComponent body = bodies.get(t.entity);
            if (sideCount == sideX.length) {
                int n = sideCount * 2;
                sideX = Arrays.copyOf(sideX, n);
                sideY = Arrays.copyOf(sideY, n);
                sideRgb = Arrays.copyOf(sideRgb, n);
                sideKeeper = Arrays.copyOf(sideKeeper, n);
            }
            int team = id.role == SpawnRole.HOME_PLAYER ? 0 : 1;
            sideX[sideCount] = t.x;
            sideY[sideCount] = t.y;
            sideRgb[sideCount] = view.sideColour(team);
            int keeper = body == null ? ViewKeepers.NONE : body.team == Team.HOME ? homeKeeper : awayKeeper;
            sideKeeper[sideCount] = body != null && keeper != ViewKeepers.NONE && body.slot == keeper;
            sideCount++;
        }
    }

    private void renderSideMarks() {
        if (sideCount == 0) {
            return;
        }
        ViewCamera cam = view.viewCamera();
        TextureRegion ellipse = view.art().ellipse();
        Batch batch = view.batch();
        batch.begin();
        for (int i = 0; i < sideCount; i++) {
            double scale = cam.scale(sideY[i]);
            double flat = cam.height() / cam.depth(sideY[i]);
            float w = (float) Math.max(2, Math.round(SIDE_MARK_M * scale));
            float h = (float) Math.max(1, Math.round(SIDE_MARK_M * scale * flat));
            float sx = (float) Math.round(cam.screenX(sideX[i], sideY[i]) - w / 2);
            float sy = (float) Math.round(cam.screenY(sideY[i], 0) - h / 2);
            ViewColors.set(batch, sideRgb[i], SIDE_MARK_ALPHA);
            batch.draw(ellipse, sx, sy, w, h);
            if (sideKeeper[i]) {
                float iw = Math.max(1, Math.round(w * 0.55f));
                float ih = Math.max(1, Math.round(h * 0.55f));
                ViewColors.set(batch, KitColours.neutral(sideRgb[i]), SIDE_MARK_ALPHA);
                batch.draw(ellipse, sx + (w - iw) / 2, sy + (h - ih) / 2, iw, ih);
            }
        }
        ViewColors.white(batch);
        batch.end();
    }

    /** Side marks collected in the last frame. */
    public int sideMarks() {
        return sideCount;
    }

    /** Colour (0xRRGGBB) of side mark {@code i}. */
    public int sideMarkColour(int i) {
        return sideRgb[i];
    }

    /** Whether side mark {@code i} is a keeper's (the ring). */
    public boolean sideMarkKeeper(int i) {
        return sideKeeper[i];
    }

    /** Wear 0..1 of the cell holding ground point (x, y); 0 outside the grid. */
    public float wearAt(double x, double y) {
        if (wear.length == 0) {
            return 0;
        }
        int c = (int) Math.floor(x - minX);
        int r = (int) Math.floor(y - minY);
        return c < 0 || c >= cols || r < 0 || r >= rows ? 0 : wear[r * cols + c];
    }

    /** Puddle level 0..1 of the cell holding ground point (x, y); 0 outside the grid. */
    public float puddleAt(double x, double y) {
        int k = cell(x, y);
        return k < 0 ? 0 : puddle[k];
    }

    /** Remaining ripple seconds of the cell holding (x, y). */
    public float rippleAt(double x, double y) {
        int k = cell(x, y);
        return k < 0 ? 0 : ripple[k];
    }

    private int cell(double x, double y) {
        if (wear.length == 0) {
            return -1;
        }
        int c = (int) Math.floor(x - minX);
        int r = (int) Math.floor(y - minY);
        return c < 0 || c >= cols || r < 0 || r >= rows ? -1 : r * cols + c;
    }

    /** Sum of all puddle levels (how much standing water the pitch holds). */
    public double puddleTotal() {
        double sum = 0;
        for (float p : puddle) {
            sum += p;
        }
        return sum;
    }

    /** Opacity factor 0..1 of decal {@code k} (0 = oldest) now: 1 fresh, 0 gone. */
    public float decalFade(int k) {
        int i = (decalHead + k) % dx.length;
        double life = life(dKind[i]);
        return (float) Math.max(0, 1 - (matchSeconds - dBorn[i]) / life);
    }

    private static double life(int kind) {
        return kind == PRINT ? PRINT_LIFE : kind == MUD_PRINT ? MUD_PRINT_LIFE : DECAL_LIFE;
    }

    /** Ring size: the decals can never outnumber it (0 before the first decal). */
    public int decalCapacity() {
        return dx.length;
    }

    /** Sum of the wear of every cell (tests). */
    public double wearTotal() {
        double sum = 0;
        for (float w : wear) {
            sum += w;
        }
        return sum;
    }

    /** Mean wear over the square of side {@code 2 * half} metres around (x, y) (tests). */
    public double wearAround(double x, double y, double half) {
        double sum = 0;
        int n = 0;
        for (double py = y - half + 0.5; py < y + half; py += 1) {
            for (double px = x - half + 0.5; px < x + half; px += 1) {
                sum += wearAt(px, py);
                n++;
            }
        }
        return n == 0 ? 0 : sum / n;
    }

    /** VIEW-SURFACE: the ball landed at (x, y); a puddle there ripples. Whether it held water (a splash). */
    public boolean ballLanded(double x, double y) {
        int k = cell(x, y);
        if (k < 0 || puddle[k] < PUDDLE_MIN || !wet()) {
            return false;
        }
        ripple[k] = RIPPLE_SECONDS;
        return true;
    }

    /**
     * C-10: a man's foot comes down at (x, y): whether it lands in standing water (a splash), and the puddle ripples.
     * Read by {@link VfxEventPass}; false on dry or frozen ground.
     */
    public boolean footLanded(double x, double y) {
        return ballLanded(x, y);
    }

    /** Fastest a man really moves (m/s); a tick's move above it is a jump (half-time change of ends, a restart). */
    static final double TELEPORT_SPEED = 15.0;

    /**
     * FIX-VIEW-BALL-LINES: whether a tick's velocity (m/s) is a jump, not a run: the half-time mirror, a restart or a
     * man laid beyond the line. Readers of motion forget the man's last velocity instead of reading a brake or slide.
     */
    public static boolean teleport(double vx, double vy) {
        return Math.hypot(vx, vy) > TELEPORT_SPEED;
    }

    /** C-10: speed lost between two ticks (m/s) when it counts as a brake or slide, else 0; the brake detector of readMotion. */
    public static double brakeDrop(double oldVx, double oldVy, double vx, double vy) {
        if (teleport(oldVx, oldVy) || teleport(vx, vy)) {
            return 0;
        }
        double oldSpeed = Math.hypot(oldVx, oldVy);
        double drop = oldSpeed - Math.hypot(vx, vy);
        return oldSpeed > TURN_MIN_SPEED && drop > BRAKE_DROP ? drop : 0;
    }

    /** Puddle cells drawn in the last frame (0 headless). */
    public int puddleCellsDrawn() {
        return puddleCellsDrawn;
    }

    /** Decals alive in the ring. */
    public int decals() {
        return decalCount;
    }

    /** Kind ({@link #SKID} or {@link #SPLASH}) of decal {@code k} (0 = oldest). */
    public int decalKind(int k) {
        return dKind[(decalHead + k) % dx.length];
    }

    /** Wear cells drawn in the last frame (0 headless). */
    public int cellsDrawn() {
        return cellsDrawn;
    }
}

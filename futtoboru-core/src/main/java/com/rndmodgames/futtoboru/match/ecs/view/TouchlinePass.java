package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.List;

import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.ashley.utils.ImmutableArray;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.Families;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.match.ecs.laws.OfficialComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;

/**
 * Touchline strip T1 (D26) along the far touchline. This pass draws the strip in front of the bank (after the far
 * crowd, before the players): the rope, the press table with its chairs and the trainer's bucket, and the touchline
 * people: two committee men, the trainer, the pressman, a constable pacing the rope and the telegraph boy who runs
 * the copy from the press table to the telegraph pole and back. {@link Buildings} draws the pavilion, shed, tent,
 * carriage and telegraph pole at the back of the bank, behind the crowd. No advertising boards and no bench (D26).
 *
 * <ul>
 * <li>All motion is a function of the view clock (deterministic, stops while paused); standing people face the play
 * (the camera's follow point).</li>
 * <li>People come from the people sheet (1x/2x), props from the touchline sheet (1x, drawn at whole-screen-pixel
 * multiples, {@link SpriteScale}); without sheets the people are small blocks and the props are skipped.</li>
 * <li>Module {@code touchline} off: nothing.</li>
 * </ul>
 */
public class TouchlinePass extends EntitySystem implements DrawPass {

    public static final String MODULE = "touchline";
    /** Ground line of the rope, metres beyond the far touchline. */
    static final double ROPE_M = 1.9;
    /** Ground line of the people standing at the rope. */
    static final double PEOPLE_M = 1.1;
    /** The constable and the telegraph boy walk on the bank side of the rope. */
    static final double BANK_PATH_M = 2.35;
    static final double CONSTABLE_MPS = 1.1;
    static final double BOY_MPS = 5.0;
    /** Telegraph boy: seconds idle at the press table, then at the pole. */
    static final double BOY_WAIT_TABLE_S = 18;
    static final double BOY_WAIT_POLE_S = 5;

    static final String[] PEOPLE = { "committee", "committee-b", "trainer", "press", "constable", "telegraph-boy" };
    static final int COMMITTEE = 0;
    static final int COMMITTEE_B = 1;
    static final int TRAINER = 2;
    static final int PRESS = 3;
    static final int CONSTABLE = 4;
    static final int BOY = 5;

    static final String[] PROPS = { "telegraph-pole", "pavilion", "shed", "tent", "carriage", "chair", "press-table",
            "bucket" };
    static final int POLE = 0;
    static final int PAVILION = 1;
    static final int SHED = 2;
    static final int TENT = 3;
    static final int CARRIAGE = 4;
    static final int CHAIR = 5;
    static final int PRESS_TABLE = 6;
    static final int BUCKET = 7;

    private final ViewFrame view;
    private final boolean buildings;
    private ActorSprites builtSprites;
    /** People: [person][0 idle, 1 moving][scale 1..2][dir][frame]. */
    private ActorSprites.Sprite[][][][][] people;
    /** VIEW-HAWKERS-ART: vendors [ware][short jacket][scale 1..2][dir][frame] (the "hawkers" sheet kind). */
    private ActorSprites.Sprite[][][][][] vendors;
    /** Props: [prop][frame]. */
    private ActorSprites.Sprite[][] props;
    private ActorSprites.Sprite rope;
    private int pieces;
    private double releaseAt = Double.NEGATIVE_INFINITY;
    private boolean wasHalfTime;
    private boolean wasFullTime;
    /** ERA-1891-VIEW: the match's own officials (OfficialComponent), drawn by ActorPass; null before added */
    private ImmutableArray<Entity> officialActors;

    /** The strip in front of the bank. */
    public TouchlinePass(ViewFrame view) {
        this(view, false, SystemPriority.DRAW_TOUCHLINE);
    }

    protected TouchlinePass(ViewFrame view, boolean buildings, int priority) {
        super(priority);
        this.view = view;
        this.buildings = buildings;
    }

    /** Buildings at the back of the far bank (behind the crowd). */
    public static final class Buildings extends TouchlinePass {
        public Buildings(ViewFrame view) {
            super(view, true, SystemPriority.DRAW_TOUCHLINE_BACK);
        }
    }

    @Override
    public void addedToEngine(Engine engine) {
        officialActors = engine.getEntitiesFor(Families.all(OfficialComponent.class));
    }

    @Override
    public void draw(FrameContext frame) {
        pieces = 0;
        if (!view.quality().on(MODULE)) {
            return;
        }
        PitchGeometry pitch = view.pitch();
        double hl = pitch.halfLength();
        double hw = pitch.halfWidth();
        double t = frame.viewSeconds();
        if (!view.draws()) {
            pieces = buildings ? 5 : PEOPLE.length + 5;
            return;
        }
        ViewArt art = view.art();
        ActorSprites sprites = art.sprites();
        table(sprites);
        Batch batch = view.batch();
        batch.begin();
        ViewColors.white(batch);
        if (buildings) {
            // back to front; STANDS-01: a ground with its own stands keeps only the props that are not inside a far
            // structure, and drops the stock pavilion when it has its own
            GroundStands.Layout stands = view.stands();
            backProp(batch, stands, POLE, 0.12 * hl, hw + 9.8, t);
            if (stands == null || !stands.hasPavilion()) {
                backProp(batch, stands, PAVILION, -0.42 * hl, hw + 9.6, t);
            }
            backProp(batch, stands, SHED, 0.38 * hl, hw + 9.4, t);
            backProp(batch, stands, TENT, 0.62 * hl, hw + 9.1, t);
            backProp(batch, stands, CARRIAGE, -0.8 * hl, hw + 8.9, t);
        } else {
            double tableX = 0.22 * hl;
            double poleX = 0.12 * hl;
            trackRelease(t);
            List<TouchlineLife.Figure> life = TouchlineLife.figures(plan(), view.vfxSeed(), hl, hw, fill(), t);
            life(batch, art.white(), life, true, t);
            hawkers(batch, art.white(), hl, hw, t);
            // bank side of the rope first (further away), then the rope, then the people at it
            double boyX = boyX(t, tableX + 1.5, poleX);
            boolean boyRuns = boyRunning(t, tableX + 1.5, poleX);
            person(batch, sprites, art.white(), BOY, boyX, hw + BANK_PATH_M + 0.2, boyRuns,
                    boyRuns ? (boyDirectionWest(t, tableX + 1.5, poleX) ? 6 : 2) : -1, t);
            double cx = constableX(t, -0.3 * hl, 0.3 * hl);
            boolean west = constableWest(t, -0.3 * hl, 0.3 * hl);
            person(batch, sprites, art.white(), CONSTABLE, cx, hw + BANK_PATH_M, true, west ? 6 : 2, t);
            rope(batch, -hl - 8, hl + 8, hw + ROPE_M);
            // GALA-02: hurdles and lane pegs by the track edge on a sports or cycling day
            GalaDressing.Plan gala = GalaDressing.plan(view);
            if (gala.hurdles() || gala.lanes()) {
                pieces += GalaDressing.track(batch, art.white(), view.viewCamera(), gala, hl, hw + PEOPLE_M + 0.35);
            }
            person(batch, sprites, art.white(), PRESS, tableX, hw + PEOPLE_M + 0.5, false, -1, t);
            prop(batch, CHAIR, tableX - 1.6, hw + PEOPLE_M + 0.4, t);
            prop(batch, CHAIR, tableX + 1.6, hw + PEOPLE_M + 0.4, t);
            prop(batch, PRESS_TABLE, tableX, hw + PEOPLE_M + 0.2, t);
            person(batch, sprites, art.white(), COMMITTEE, -0.42 * hl + 2, hw + PEOPLE_M + 0.1, false, -1, t);
            person(batch, sprites, art.white(), COMMITTEE_B, -0.42 * hl + 3.3, hw + PEOPLE_M, false, -1, t);
            life(batch, art.white(), life, false, t);
            // VIEW-PRESSMEN: plate cameras behind the goal lines from the 1900s
            PressPhotographers.Plan press = PressPhotographers.plan(view);
            if (press.any()) {
                pieces += PressPhotographers.draw(batch, art.white(), view.viewCamera(),
                        PressPhotographers.spots(view.vfxSeed(), press, hl), press.style(),
                        PressPhotographers.endOf(view.moment().goalX()), view.moment().startSeconds(), t);
            }
            bird(batch, art.white(), hl, hw, t);
            // ANIM-02: the trainers (home at the bucket, away opposite) are drawn by ActorPass, they walk on to a downed man
            prop(batch, BUCKET, -6.2, hw + PEOPLE_M - 0.1, t);
        }
        ViewColors.white(batch);
        batch.end();
    }

    // ---- motion (pure functions of the view clock) ----------------------------------------------------------------

    /** The constable paces between {@code a} and {@code b} (ping-pong). */
    static double constableX(double t, double a, double b) {
        double span = b - a;
        double s = (t * CONSTABLE_MPS) % (2 * span);
        return s < span ? a + s : b - (s - span);
    }

    static boolean constableWest(double t, double a, double b) {
        double span = b - a;
        return (t * CONSTABLE_MPS) % (2 * span) >= span;
    }

    private static double boyCycle(double table, double pole) {
        return BOY_WAIT_TABLE_S + BOY_WAIT_POLE_S + 2 * Math.abs(table - pole) / BOY_MPS;
    }

    /** The telegraph boy: waits at the table, runs to the pole, waits, runs back. */
    static double boyX(double t, double table, double pole) {
        double run = Math.abs(table - pole) / BOY_MPS;
        double s = t % boyCycle(table, pole);
        if (s < BOY_WAIT_TABLE_S) {
            return table;
        }
        s -= BOY_WAIT_TABLE_S;
        if (s < run) {
            return table + (pole - table) * s / run;
        }
        s -= run;
        if (s < BOY_WAIT_POLE_S) {
            return pole;
        }
        s -= BOY_WAIT_POLE_S;
        return pole + (table - pole) * Math.min(1, s / run);
    }

    static boolean boyRunning(double t, double table, double pole) {
        double run = Math.abs(table - pole) / BOY_MPS;
        double s = t % boyCycle(table, pole);
        return (s >= BOY_WAIT_TABLE_S && s < BOY_WAIT_TABLE_S + run) || s >= BOY_WAIT_TABLE_S + run + BOY_WAIT_POLE_S;
    }

    private static boolean boyDirectionWest(double t, double table, double pole) {
        double run = Math.abs(table - pole) / BOY_MPS;
        double s = t % boyCycle(table, pole);
        boolean outward = s < BOY_WAIT_TABLE_S + run;
        return outward == (pole < table);
    }

    // ---- drawing ---------------------------------------------------------------------------------------------------

    /** A prop at the back of the bank, unless a far structure of the ground's stands stands there. */
    private void backProp(Batch batch, GroundStands.Layout stands, int prop, double x, double y, double t) {
        if (stands != null) {
            for (GroundStands.Section s : stands.structures(GroundStands.Side.FAR)) {
                if (x >= s.from(view.pitch()) - 3 && x <= s.to(view.pitch()) + 3) {
                    return;
                }
            }
        }
        prop(batch, prop, x, y, t);
    }

    private void prop(Batch batch, int prop, double x, double y, double t) {
        ActorSprites.Sprite[] frames = props == null ? null : props[prop];
        if (frames == null || frames.length == 0) {
            return;
        }
        ActorSprites.Sprite s = frames[Math.floorMod((int) Math.floor(t * 2), frames.length)];
        ViewCamera cam = view.viewCamera();
        int mag = cam.magnification();
        int choice = SpriteScale.choose(cam.scale(y), mag, 1, cam.pixelsPerMetre());
        SpriteScale.draw(batch, s, cam.screenX(x, y), cam.screenY(y, 0), SpriteScale.texel(choice), mag);
        pieces++;
    }

    /** Rope tiles from x0 to x1 on ground line y (the tile's pivot is its left post). */
    private void rope(Batch batch, double x0, double x1, double y) {
        ActorSprites.Sprite s = rope;
        if (s == null) {
            return;
        }
        ViewCamera cam = view.viewCamera();
        int mag = cam.magnification();
        int texel = SpriteScale.texel(SpriteScale.choose(cam.scale(y), mag, 1, cam.pixelsPerMetre()));
        double step = s.width * texel / (double) mag;
        double sy = cam.screenY(y, 0);
        double from = Math.max(cam.screenX(x0, y), -step);
        double to = Math.min(cam.screenX(x1, y), cam.orthoWidth() + step);
        // tiles stay on a fixed lattice in world x so the rope does not crawl as the camera slides
        double origin = cam.screenX(x0, y);
        double first = origin + Math.floor((from - origin) / step) * step;
        for (double sx = first; sx < to; sx += step) {
            SpriteScale.draw(batch, s, sx, sy, texel, mag);
            pieces++;
        }
    }

    /**
     * One touchline person at (x, y); {@code moving} plays the walk (run for the boy), {@code dir} -1 faces the play.
     */
    private void person(Batch batch, ActorSprites sprites, TextureRegion white, int who, double x, double y,
            boolean moving, int dir, double t) {
        person(batch, white, who, x, y, 0, moving, dir, t, -1);
    }

    /** As above, at height {@code z} (standing on the wall) and tinted {@code tint} (-1 = untinted). */
    private void person(Batch batch, TextureRegion white, int who, double x, double y, double z, boolean moving,
            int dir, double t, int tint) {
        ViewCamera cam = view.viewCamera();
        int mag = cam.magnification();
        int choice = SpriteScale.choose(cam.scale(y), mag, 2, cam.pixelsPerMetre());
        float texel = SpriteScale.figureSize(cam.scale(y), mag, 2, cam.pixelsPerMetre()); // VIEW-SCALE: as the players
        double sx = cam.screenX(x, y);
        double sy = cam.screenY(y, z);
        if (tint >= 0) {
            ViewColors.set(batch, tint, 1f);
        }
        int d = dir >= 0 ? dir : IndexActorSprites.direction(Math.atan2(-y, cam.x() - x));
        ActorSprites.Sprite[] frames = people == null ? null : people[who][moving ? 1 : 0][SpriteScale.sheet(choice)][d];
        if (frames == null || frames.length == 0) {
            float k = texel * SpriteScale.sheet(choice) / (float) mag;
            ViewColors.set(batch, tint >= 0 ? tint : who == CONSTABLE ? ArtMath.NAVY : ArtMath.SOOT, 1f);
            batch.draw(white, SpriteScale.snap(sx, mag) - 2 * k, SpriteScale.snap(sy, mag), 4 * k, 8 * k);
            ViewColors.white(batch);
            pieces++;
            return;
        }
        double fps = moving ? (who == BOY ? 12 : 8) : 4;
        int f = Math.floorMod((int) Math.floor(t * fps + who * 0.7), frames.length);
        SpriteScale.draw(batch, frames[f], sx, sy, texel, mag);
        ViewColors.white(batch);
        pieces++;
    }

    // ---- E-09: the season's touchline life (TouchlineLife) ---------------------------------------------------------

    /** What the era table and the quality knobs allow for this match (default deny: no context, nothing). */
    TouchlineLife.Plan plan() {
        if (view.atmosphere() == null) {
            return TouchlineLife.Plan.NONE;
        }
        var q = view.quality();
        int cap = Math.round(q.knob(MODULE, "figures"));
        // ERA-1891-VIEW: a match world has its own referee and umpires/linesmen (placed by the season's Laws and drawn
        // as actors), so the stand-in officials of the touchline are drawn only for a world without them
        boolean standIns = !hasOfficialActors();
        // GALA-02: on a gala the band plays on the touchline before kick-off and at half-time, near the centre
        boolean gala = GalaDressing.isGala(view);
        boolean band = AtmosphereEmitters.allowed(view, "band") && GalaDressing.bandPlays(gala,
                view.intro() != null && view.intro().active(), view.halfTime() != null && view.halfTime().active());
        return new TouchlineLife.Plan(standIns && AtmosphereEmitters.allowed(view, "umpires-with-flags"),
                standIns && AtmosphereEmitters.allowed(view, "referee-linesmen"),
                AtmosphereEmitters.allowed(view, "reporter-pigeon"),
                AtmosphereEmitters.allowed(view, "wall-watchers"), band, cap,
                Math.round(q.knob(MODULE, "watchers")), Math.round(q.knob(MODULE, "band")),
                gala ? GalaDressing.BAND_AT : TouchlineLife.BAND_AT);
    }

    /** ERA-1891-VIEW: true when the world spawned its own officials (every ECS match does). */
    boolean hasOfficialActors() {
        return officialActors != null && officialActors.size() > 0;
    }

    private double fill() {
        int cap = view.crowdCapacity();
        return cap <= 0 ? 0.5 : Math.min(1.0, view.crowdSize() / (double) cap);
    }

    /** The bird goes up when half-time begins and at the final whistle. */
    private void trackRelease(double t) {
        boolean half = view.halfTime() != null && view.halfTime().active();
        if ((half && !wasHalfTime) || (view.fullTime() && !wasFullTime)) {
            releaseAt = t;
        }
        wasHalfTime = half;
        wasFullTime = view.fullTime();
    }

    private void life(Batch batch, TextureRegion white, List<TouchlineLife.Figure> figures, boolean wallSide,
            double t) {
        for (TouchlineLife.Figure f : figures) {
            boolean back = f.kind() == TouchlineLife.Kind.WATCHER || f.kind() == TouchlineLife.Kind.FIELD_WATCHER;
            if (back != wallSide) {
                continue;
            }
            person(batch, white, f.kind().person, f.x(), f.y(), f.z(), f.moving(), f.dir(), t, f.kind().tint);
        }
    }

    /** VIEW-HAWKERS: the phase the vendors read: the breaks (before the start, the interval) are busy, the whistle ends it. */
    HawkerLife.Phase hawkerPhase() {
        if (view.fullTime()) {
            return HawkerLife.Phase.OVER;
        }
        boolean intro = view.intro() != null && view.intro().active();
        boolean half = view.halfTime() != null && view.halfTime().active();
        return intro || half ? HawkerLife.Phase.BREAK : HawkerLife.Phase.PLAY;
    }

    /** VIEW-HAWKERS: what the era table and the quality cap allow (default deny: no context, nobody). */
    HawkerLife.Plan hawkerPlan() {
        if (view.atmosphere() == null) {
            return HawkerLife.Plan.NONE;
        }
        return new HawkerLife.Plan(AtmosphereEmitters.allowed(view, "hawkers"),
                AtmosphereEmitters.allowed(view, "hawkers-cards"),
                AtmosphereEmitters.allowed(view, "hawkers-programmes"),
                Math.min(HawkerLife.MAX, Math.round(view.quality().knob(MODULE, "figures"))),
                AtmosphereEmitters.allowed(view, "hawkers-short-jackets"));
    }

    /** The vendors on the far terrace: baked figures with their tray (a code-drawn coat and tray without the sheet). */
    private void hawkers(Batch batch, TextureRegion white, double hl, double hw, double t) {
        HawkerLife.Plan plan = hawkerPlan();
        if (plan == HawkerLife.Plan.NONE) {
            return;
        }
        ViewCamera cam = view.viewCamera();
        int mag = cam.magnification();
        int i = 0;
        for (HawkerLife.Hawker h : HawkerLife.figures(plan, hawkerPhase(), view.vfxSeed(), hl, hw, fill(), t)) {
            int choice = SpriteScale.choose(cam.scale(h.y()), mag, 2, cam.pixelsPerMetre());
            float texel = SpriteScale.figureSize(cam.scale(h.y()), mag, 2, cam.pixelsPerMetre());
            double sx = cam.screenX(h.x(), h.y());
            double sy = cam.screenY(h.y(), h.z());
            ActorSprites.Sprite[] frames = vendors == null ? null
                    : vendors[h.ware().ordinal()][h.shortJacket() ? 1 : 0][SpriteScale.sheet(choice)][h.dir()];
            if (frames != null && frames.length > 0) {
                SpriteScale.draw(batch, frames[hawkerFrame(t, i, frames.length)], sx, sy, texel, mag);
                ViewColors.white(batch);
            } else {
                float k = texel * SpriteScale.sheet(choice) / (float) mag;
                ViewColors.set(batch, HawkerArt.coat(h.shortJacket()), 1f);
                batch.draw(white, SpriteScale.snap(sx, mag) - 2 * k, SpriteScale.snap(sy, mag), 4 * k, 8 * k);
                ViewColors.set(batch, h.ware().tint, 1f);
                batch.draw(white, SpriteScale.snap(sx, mag) - 3 * k,
                        SpriteScale.snap(cam.screenY(h.y(), h.z() + 0.8), mag), 6 * k, 2 * k);
                ViewColors.white(batch);
            }
            pieces++;
            i++;
        }
    }

    /** The walk frame of vendor {@code i} at view time {@code t}: the same 8 fps cycle as the other walkers. */
    static int hawkerFrame(double t, int i, int frames) {
        return Math.floorMod((int) Math.floor(t * 8 + i * 0.7), frames);
    }

    private void bird(Batch batch, TextureRegion white, double hl, double hw, double t) {
        TouchlineLife.Bird b = TouchlineLife.bird(view.vfxSeed(), 0.22 * hl + 2.6, hw + 1.2, t - releaseAt);
        if (b == null) {
            return;
        }
        ViewCamera cam = view.viewCamera();
        int mag = cam.magnification();
        float k = SpriteScale.texel(SpriteScale.choose(cam.scale(b.y()), mag, 1, cam.pixelsPerMetre())) / (float) mag;
        ViewColors.set(batch, ArtMath.CREAM, 1f);
        batch.draw(white, SpriteScale.snap(cam.screenX(b.x(), b.y()), mag),
                SpriteScale.snap(cam.screenY(b.y(), b.z()), mag), 3 * k, (b.flap() == 0 ? 2 : 1) * k);
        ViewColors.white(batch);
        pieces++;
    }

    private void table(ActorSprites sprites) {
        if (sprites == builtSprites) {
            return;
        }
        builtSprites = sprites;
        props = new ActorSprites.Sprite[PROPS.length][];
        for (int i = 0; i < PROPS.length; i++) {
            props[i] = CrowdPass.frames(sprites, "touchline", "prop/" + PROPS[i] + "/", 1);
        }
        rope = sprites.sprite("touchline", "prop/rope/0", 1);
        vendors = new ActorSprites.Sprite[HawkerLife.Ware.values().length][2][3][ActorSprites.DIRECTIONS][];
        boolean anyVendor = false;
        for (HawkerLife.Ware w : HawkerLife.Ware.values()) {
            for (int j = 0; j < 2; j++) {
                for (int s = 1; s <= 2; s++) {
                    for (int d = 0; d < ActorSprites.DIRECTIONS; d++) {
                        vendors[w.ordinal()][j][s][d] = CrowdPass.frames(sprites, HawkerArt.KIND,
                                HawkerArt.prefix(w, j == 1, d), s);
                        anyVendor |= vendors[w.ordinal()][j][s][d].length > 0;
                    }
                }
            }
        }
        if (!anyVendor) {
            vendors = null;
        }
        people = new ActorSprites.Sprite[PEOPLE.length][2][3][ActorSprites.DIRECTIONS][];
        boolean any = false;
        for (int p = 0; p < PEOPLE.length; p++) {
            for (int a = 0; a < 2; a++) {
                String anim = a == 0 ? "idle" : (p == BOY ? "run" : "walk");
                for (int s = 1; s <= 2; s++) {
                    for (int d = 0; d < ActorSprites.DIRECTIONS; d++) {
                        String prefix = PEOPLE[p] + "/" + anim + "/" + DIRS[d] + "/";
                        people[p][a][s][d] = CrowdPass.frames(sprites, "people", prefix, s);
                        any |= people[p][a][s][d].length > 0;
                    }
                }
            }
        }
        if (!any) {
            people = null;
        }
    }

    /** Index direction names (README order). */
    static final String[] DIRS = { "S", "SE", "E", "NE", "N", "NW", "W", "SW" };

    /** Pieces drawn (or, headless, that would be) in the last frame. */
    public int pieces() {
        return pieces;
    }
}

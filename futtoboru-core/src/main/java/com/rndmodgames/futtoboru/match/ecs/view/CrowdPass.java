package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.Random;

import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.rndmodgames.futtoboru.match.ecs.CrowdSystem;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import com.rndmodgames.futtoboru.ui.gfx.TickGate;

/**
 * Crowd CR1 (D26): individual figures on the bank behind the far touchline (this pass, drawn behind the players) and
 * a thinner line at the near touchline ({@link Near}, drawn in front of them; CROWD-ROW, FUT-04 P-3 A: one row of dark
 * silhouettes at 0.8 of a man at halfway, feet on the bottom edge, the part over the near touchline see-through, faded
 * over any man and hidden around the ball's screen x, {@link #nearAlpha}). Spectators are arrays, not entities
 * (plan §5 rule 4): places on a grid of rows with a little jitter, filled at the share {@link ViewFrame#crowdSize()} /
 * {@link #CAPACITY}; each figure has one of the 12 baked looks, a mood threshold and an animation phase. Positions and
 * looks come from the viewer's cosmetic random source, never the match.
 *
 * <ul>
 * <li>Mood (-1..1, the simulation's section nearest to the figure, {@link CrowdSystem#moodAt}; without crowd
 * sections the view-side {@link ViewFrame#crowdMood()}): a figure cheers when the mood reaches his
 * threshold, turns angry when it falls that far below zero, and the least patient encroach when it is very low;
 * otherwise calm ({@link #mood(double, float)}).</li>
 * <li>Module {@code crowd} off: nothing. Its {@code ticks} knob gates the animation clock ({@link TickGate}); its
 * {@code animated} knob is the share of figures that move at all.</li>
 * <li>Sheet scale: 1x only, drawn at whole-screen-pixel multiples ({@link SpriteScale}: two screen pixels per texel
 * and up in the default 10 px/m view, matching the 2x players); figures outside the view are culled.</li>
 * <li>Moments ({@link CrowdMoments}): the scorer's supporters surge to the ropes and throw hats; a side behind late on
 * slumps and thins; the winners of a cup final or semi-final run onto the pitch at the whistle. The places and the
 * moments come from {@link ViewFrame#crowdSeed()}, fixed per match.</li>
 * </ul>
 */
public class CrowdPass extends EntitySystem implements DrawPass {

    public static final String MODULE = "crowd";
    public static final String KNOB_ANIMATED = "animated";
    /** CROWD-MOMENTS: caps, hats, sticks, umbrellas and handkerchiefs thrown at a goal (0 at low quality, on at medium and above). */
    public static final String KNOB_TOSS = "toss";
    /** Spectators that fill every place on both sides. */
    public static final int CAPACITY = 16000;
    public static final int LOOKS = 12;
    static final String[] MOODS = { "calm", "cheer", "angry", "encroach" };
    static final double[] MOOD_FPS = { 1, 6, 4, 4 };
    public static final int CALM = 0;
    public static final int CHEER = 1;
    public static final int ANGRY = 2;
    public static final int ENCROACH = 3;

    /** Far bank: first row behind the far touchline, last row, row and place spacing, metres. */
    static final double FAR_FRONT_M = 2.7;
    static final double FAR_BACK_M = FAR_FRONT_M + (CrowdLayout.MAX_ROWS_TOUCHLINE - 1) * 0.75;
    static final double ROW_M = 0.75;
    static final double PLACE_M = 0.55;
    /**
     * Near side (CROWD-ROW, was two rows in E-21e): one row just in front of the near touchline (between it and the
     * camera); what rises over the touchline's screen row is see-through ({@link #NEAR_OVER_PITCH_ALPHA}).
     */
    static final double NEAR_FRONT_M = 0.45;
    static final double NEAR_ROW_M = 0.55;
    static final int NEAR_ROWS = 1;
    /**
     * CROWD-ROW: the near row is drawn at this share of the view's halfway scale, so a spectator is never taller than a
     * man at halfway (the men on the near half are bigger still). Placeholder (D30).
     */
    static final double NEAR_MAX_SCALE = 0.8;
    /** CROWD-ROW: art pixels kept clear between the near touchline's row and the top of a near figure that fits. */
    static final double NEAR_GAP_PX = 1;
    /** CROWD-ROW: at most this many art pixels lower a near figure stands (a ragged hat line, not a fence). */
    static final double NEAR_DROP_PX = 2;
    /** CROWD-ROW: opacity of the part of a near figure that rises over the near touchline (grass and men show). */
    static final double NEAR_OVER_PITCH_ALPHA = 0.6;
    /** CROWD-ROW: the most opacity a near figure keeps where he would stand over a man. Placeholder (D30). */
    static final double NEAR_OVER_MAN_ALPHA = 0.3;
    /**
     * CROWD-ROW: near figures within this many metres (at the near touchline) of the ball's screen x are hidden, and
     * fade back in up to {@link #NEAR_FADE_M}. Placeholder (D30).
     */
    static final double NEAR_CLEAR_M = 3;
    static final double NEAR_FADE_M = 6;
    /** CROWD-ROW: the tint that turns a near figure into a dark silhouette (cap or hat, coat, shoulders). */
    static final int NEAR_SILHOUETTE = 0x2A2622;
    /** The near line is thinner (it must not hide the play). */
    static final double NEAR_SHARE = 0.55;
    /** How far past each goal line the banks run. */
    static final double END_M = 14;
    /** Banks behind the goals (E-21-CROWD): first and last row behind the goal line, metres. */
    static final double GOAL_FRONT_M = 2.7;
    static final double GOAL_BACK_M = GOAL_FRONT_M + (CrowdLayout.MAX_ROWS_END - 1) * 0.55;

    protected final ViewFrame view;
    private final boolean near;
    private final TickGate gate = new TickGate(1);
    private double clock;

    private float[] xs = new float[0];
    private float[] ys = new float[0];
    private byte[] looks = new byte[0];
    private float[] phases = new float[0];
    private float[] thresholds = new float[0];
    private float[] rolls = new float[0];
    private int[] choices = new int[0];
    private byte[] stands = new byte[0];
    private float[] shownXs = new float[0];
    private float[] shownYs = new float[0];
    private boolean[] gone = new boolean[0];
    /** D31 latch: metres a leaver had walked and the view time he was last seen leaving (NaN: never left). */
    private float[] walkedM = new float[0];
    private double[] walkedAt = new double[0];
    private final CrowdMoments.State moments = new CrowdMoments.State();
    private final CrowdMoments.Pose pose = new CrowdMoments.Pose();
    private int moved;
    private int left;
    private int tossing;
    private int slumped;
    private int count;
    private int builtSize = -1;
    private int builtCapacity = -1;
    private PitchGeometry builtPitch;
    private GroundStands.Layout builtStands;
    /** STANDS-01: section of each figure ({@link GroundStands.Section#index}; -1 on the generic crowd). */
    private short[] sections = new short[0];
    private double[] sectionFills = new double[0];
    private boolean builtWet;
    private int builtMagnification = -1;
    private double builtViewScale = -1;

    private ActorSprites builtSprites;
    /** [look][mood][frame]. */
    private ActorSprites.Sprite[][][] table;
    private int drawn;
    private int thinned;
    private int behind;
    /** CROWD-ROW: this frame's men (players, officials, the ball) as screen rects: left, bottom, right, top. */
    private float[] men = new float[0];
    private int menCount;
    private final TextureRegion part = new TextureRegion();
    private final int[] moodCounts = new int[MOODS.length];

    /** The far bank (behind the players). */
    public CrowdPass(ViewFrame view) {
        this(view, false, SystemPriority.DRAW_CROWD_BACK);
    }

    protected CrowdPass(ViewFrame view, boolean near, int priority) {
        super(priority);
        this.view = view;
        this.near = near;
    }

    /** The near touchline line of spectators (in front of the players). */
    public static final class Near extends CrowdPass {
        public Near(ViewFrame view) {
            super(view, true, SystemPriority.DRAW_CROWD_FRONT);
        }
    }

    @Override
    public void draw(FrameContext frame) {
        drawn = 0;
        thinned = 0;
        behind = 0;
        moved = 0;
        left = 0;
        tossing = 0;
        slumped = 0;
        java.util.Arrays.fill(moodCounts, 0);
        GraphicsQuality quality = view.quality();
        if (!quality.on(MODULE)) {
            return;
        }
        build();
        gate.setTicks(quality.ticks(MODULE));
        if (!view.paused() && gate.open((float) frame.frameSeconds())) {
            clock += gate.period();
        }
        float animated = quality.knob(MODULE, KNOB_ANIMATED);
        double mood = view.crowdMood();
        CrowdSystem sim = view.crowd();
        boolean simulated = sim != null && sim.present();
        ViewCamera cam = view.viewCamera();
        int mag = cam.magnification();
        if (mag != builtMagnification || cam.pixelsPerMetre() != builtViewScale) {
            for (int i = 0; i < count; i++) {
                choices[i] = SpriteScale.choose(drawScale(cam, ys[i]), mag, 1, cam.pixelsPerMetre());
            }
            builtMagnification = mag;
            builtViewScale = cam.pixelsPerMetre();
        }
        Batch batch = null;
        ViewArt art = null;
        if (view.draws()) {
            art = view.art();
            table(art.sprites());
            batch = view.batch();
            batch.begin();
            ViewColors.white(batch);
        }
        double width = cam.orthoWidth();
        double halfLength = view.pitch().halfLength();
        GoalMoment moment = view.moment();
        double now = frame.viewSeconds();
        CrowdMoments.State st = moments(quality, moment, now);
        double halfWidth = view.pitch().halfWidth();
        double nearGround = cam.scale(-cam.halfWidth());
        float nearTexel = nearTexel(cam);
        double ballSx = near && !Double.isNaN(view.ballViewX()) ? cam.screenX(view.ballViewX(), view.ballViewY())
                : Double.NaN;
        double line = cam.screenY(-cam.halfWidth(), 0);
        CrowdLook look = CrowdLook.of(view.atmosphere(), view.atmosphereEra());
        double goalAge = moment.secondsSince(now);
        if (near) {
            collectMen(cam);
        }
        for (int i = 0; i < count; i++) {
            double cheer = moment.cheer(xs[i], now);
            CrowdMoments.pose(st, stands[i], i, xs[i], ys[i], Math.max(0, cheer), pose);
            double latched = Double.isNaN(walkedAt[i]) ? 0
                    : walkedM[i] + Math.max(0, now - walkedAt[i]) * CrowdMoments.LEAVE_AFTER_WHISTLE_M_PER_S;
            if (pose.walked > 0 && pose.walked >= latched) {
                walkedM[i] = (float) pose.walked;
                walkedAt[i] = now;
            } else if (!Double.isNaN(walkedAt[i])) {
                // he had started for home: the score changing again does not bring him back (D31)
                CrowdMoments.keepLeaving(stands[i], xs[i], ys[i], walkedM[i], now - walkedAt[i], pose);
            }
            gone[i] = pose.gone;
            shownXs[i] = (float) pose.x;
            shownYs[i] = (float) pose.y;
            if (pose.gone) {
                left++;
                continue;
            }
            if (pose.moved()) {
                moved++;
            }
            if (pose.slump) {
                slumped++;
            }
            double fx = pose.x;
            double fy = pose.y;
            double sx = cam.screenX(fx, fy);
            if (sx < -24 || sx > width + 24) {
                continue;
            }
            // CROWD-ROW: the near row (not a man who ran onto the pitch at the whistle) thins out around the ball
            boolean inRow = near && fy <= -halfWidth;
            float alpha = 1f;
            if (inRow && !Double.isNaN(ballSx)) {
                alpha = nearAlpha(Math.abs(sx - ballSx) / nearGround);
                if (alpha <= 0f) {
                    thinned++;
                    continue;
                }
            }
            if (cheer > 0 && moment.side() != null) {
                cheer = CrowdLayout.reaction(cheer, moment.side() == Team.HOME,
                        CrowdLayout.homeShareAt(xs[i], halfLength, view.crowdNeutral()));
            } else if (cheer == 0 && moment.roarSide() != null) {
                // EV-POST: a near thing: the attacking side's people roar, the others hold their breath
                double roar = moment.roar(xs[i], now);
                if (roar > 0) {
                    boolean backs = (CrowdLayout.homeShareAt(xs[i], halfLength, view.crowdNeutral()) >= 0.5)
                            == (moment.roarSide() == Team.HOME);
                    cheer = backs ? roar : 0;
                }
            }
            double base = simulated ? sim.moodAt(xs[i], ys[i]) : mood;
            double value = cheer > 0 ? Math.max(cheer, base) : cheer < 0 ? Math.min(cheer, base) : base;
            int m = pose.cheer ? CHEER : mood(pose.slump ? Math.min(0, value) : value, thresholds[i]);
            moodCounts[m]++;
            drawn++;
            boolean toss = !Double.isNaN(pose.tossZ);
            if (toss) {
                tossing++;
            }
            if (batch == null) {
                continue;
            }
            int choice = choices[i];
            if (pose.moved() && !near) {
                choice = SpriteScale.choose(drawScale(cam, fy), mag, 1, cam.pixelsPerMetre());
            }
            ActorSprites.Sprite[] frames = table == null ? null : table[looks[i]][m];
            boolean sheet = frames != null && frames.length > 0;
            int f = 0;
            if (sheet && rolls[i] < animated && !pose.slump) {
                f = Math.floorMod((int) Math.floor(clock * MOOD_FPS[m] * (cheer > 0.3 ? 1.5 : 1) + phases[i] * frames.length),
                        frames.length);
            }
            float texel = near ? nearTexel : SpriteScale.texel(choice);
            double ground = cam.screenY(fy, 0);
            double sy = ground - (pose.slump ? 1 : 0);
            if (inRow) {
                int tall = sheet ? frames[f].height - frames[f].footY : PLACEHOLDER_TEXELS;
                sy = nearFeetY(cam, tall * texel / mag, phases[i]) - (pose.slump ? 1 : 0);
            }
            if (toss) {
                tossed(batch, art.white(), looks[i], cam.screenX(fx + pose.tossX, fy),
                        sy + cam.screenY(fy, pose.tossZ) - ground, choice, mag, pose.tossKind, pose.tossAge);
            }
            if (inRow) {
                // CROWD-ROW: never opaque over a man (a throw-in taker, a winger at the rope)
                float k = texel / mag;
                if (overMan(sx - 3 * k, sy, sx + 3 * k, sy + CROWD_TEXELS * k)) {
                    alpha = Math.min(alpha, (float) NEAR_OVER_MAN_ALPHA);
                    behind++;
                }
            }
            if (!sheet) {
                float k = texel / mag;
                boolean over = inRow && sy + PLACEHOLDER_TEXELS * k > line;
                placeholder(batch, art.white(), looks[i], sx, sy, k, mag, near,
                        over ? alpha * (float) NEAR_OVER_PITCH_ALPHA : alpha);
                continue;
            }
            if (inRow) {
                drawSplit(batch, frames[f], sx, sy, texel, mag, line, alpha);
            } else {
                if (near) {
                    ViewColors.set(batch, NEAR_SILHOUETTE, alpha);
                }
                SpriteScale.draw(batch, frames[f], sx, sy, texel, mag);
                if (near) {
                    ViewColors.white(batch);
                }
                if (!near) {
                    props(batch, art.white(), look, i, frames[f], sx, sy, texel, mag, cheer, goalAge, now, pose.slump);
                }
            }
        }
        if (batch != null) {
            ViewColors.white(batch);
            batch.end();
        }
    }

    /** The moments' view of the match this frame. */
    private CrowdMoments.State moments(GraphicsQuality quality, GoalMoment moment, double now) {
        CrowdMoments.State s = moments;
        s.seed = view.crowdSeed();
        s.halfLength = view.pitch().halfLength();
        s.halfWidth = view.pitch().halfWidth();
        s.neutral = view.crowdNeutral();
        s.toss = quality.knobs(MODULE).contains(KNOB_TOSS) && quality.knob(MODULE, KNOB_TOSS) > 0;
        s.hatShare = view.tossShare(0);
        s.stickShare = view.tossShare(1);
        s.handkerchiefShare = view.tossShare(2);
        s.goalAge = moment.secondsSince(now);
        s.goalForHome = moment.side() == Team.HOME;
        s.progress = view.matchProgress();
        s.period = view.period();
        s.homeGoals = view.homeGoals();
        s.awayGoals = view.awayGoals();
        s.fullTime = view.fullTime();
        s.darkStop = view.darkStop();
        s.sinceWhistle = view.sinceWhistle();
        s.cupClimax = view.cupClimax();
        s.bigGoal = bigGoal(s);
        return s;
    }

    /**
     * C-09: a big goal: in a cup final or semi-final, or one that levels the score or takes the lead in the last
     * ten minutes (the state already counts the goal).
     */
    static boolean bigGoal(CrowdMoments.State s) {
        if (s.cupClimax) {
            return true;
        }
        int lead = s.goalForHome ? s.homeGoals - s.awayGoals : s.awayGoals - s.homeGoals;
        return s.period >= 2 && s.progress >= CrowdMoments.LATE && (lead == 0 || lead == 1);
    }

    /**
     * Art pixels per metre a figure on ground line {@code y} is drawn at: its perspective scale on the far bank; on
     * the near line {@link #nearScale}.
     */
    double drawScale(ViewCamera cam, double y) {
        if (!near) {
            return cam.scale(y);
        }
        return nearScale(cam);
    }

    /**
     * CROWD-ROW: art pixels per metre of the near row: the near touchline's scale, capped at {@link #NEAR_MAX_SCALE}
     * times the halfway scale (below 1, so a spectator is never bigger than a man at halfway).
     */
    static double nearScale(ViewCamera cam) {
        return Math.min(cam.scale(-cam.halfWidth()), NEAR_MAX_SCALE * cam.pixelsPerMetre());
    }

    /** Texels tall of a 1x crowd frame (the figure, his raised arms and thrown hat included). */
    static final int CROWD_TEXELS = 14;

    /** CROWD-ROW: screen pixels per texel of the 1x crowd sheet in the near row ({@link #nearScale}, continuous). */
    static float nearTexel(ViewCamera cam) {
        return SpriteScale.size(nearScale(cam), cam.magnification(), 1);
    }

    /**
     * CROWD-ROW: the screen row (art pixels) of a near figure's feet. When a whole figure ({@code tallArt} art pixels
     * above his feet) fits under the near touchline he stands there, his top {@link #NEAR_GAP_PX} under it; otherwise
     * his feet are on the bottom edge (never cut) and the top of him rises over the touchline, drawn there at
     * {@link #NEAR_OVER_PITCH_ALPHA}. {@code drop} (0..1) lowers him up to {@link #NEAR_DROP_PX}, never off the edge.
     */
    static double nearFeetY(ViewCamera cam, double tallArt, double drop) {
        double clamped = drop < 0 ? 0 : (drop > 1 ? 1 : drop);
        double under = cam.screenY(-cam.halfWidth(), 0) - NEAR_GAP_PX - tallArt - clamped * NEAR_DROP_PX;
        return Math.max(0, under);
    }

    /**
     * CROWD-ROW: texel rows (from the top of a frame {@code height} texels tall, {@code k} art pixels each, top at
     * {@code top}) that stand over the screen row {@code line}.
     */
    static int rowsOver(double top, double line, double k, int height) {
        if (!(top > line) || !(k > 0)) {
            return 0;
        }
        return (int) Math.min(height, Math.ceil((top - line) / k - 1e-6));
    }

    /**
     * CROWD-ROW: opacity of a near figure {@code metres} (at the near touchline's scale) across from the ball's screen
     * x: hidden within {@link #NEAR_CLEAR_M}, fading in to whole at {@link #NEAR_FADE_M}.
     */
    static float nearAlpha(double metres) {
        if (!(metres > NEAR_CLEAR_M)) {
            return 0f;
        }
        if (metres >= NEAR_FADE_M) {
            return 1f;
        }
        return (float) ((metres - NEAR_CLEAR_M) / (NEAR_FADE_M - NEAR_CLEAR_M));
    }

    /** A figure's mood for the crowd's mood and his threshold (0.15..0.85). */
    public static int mood(double crowdMood, float threshold) {
        if (crowdMood >= threshold) {
            return CHEER;
        }
        if (-crowdMood >= threshold) {
            return -crowdMood >= 0.85 && threshold < 0.45 ? ENCROACH : ANGRY;
        }
        return CALM;
    }

    /** (Re)builds the places when the attendance or the pitch changed. */
    private void build() {
        PitchGeometry pitch = view.pitch();
        int size = view.crowdSize();
        int cap = view.crowdCapacity();
        GroundStands.Layout layout = view.stands();
        if (size == builtSize && cap == builtCapacity && pitch == builtPitch && layout == builtStands) {
            return;
        }
        builtSize = size;
        builtCapacity = cap;
        builtPitch = pitch;
        builtStands = layout;
        builtMagnification = -1;
        if (layout != null) {
            buildStands(layout, pitch, size, cap);
            return;
        }
        double share = CrowdLayout.standFill(near ? CrowdLayout.NEAR : CrowdLayout.MAIN, size, cap);
        double endShare = near ? 0 : CrowdLayout.standFill(CrowdLayout.END, size, cap);
        Random rng = new Random(view.crowdSeed());
        double hl = pitch.halfLength() + END_M;
        double hw = pitch.halfWidth();
        int places = (int) Math.ceil(2 * hl / PLACE_M);
        // rows drawn = round(maxRows * fill), filled from the rope outward; each row's density is the fill (polish s2)
        int rows = CrowdLayout.rows(near ? NEAR_ROWS : CrowdLayout.MAX_ROWS_TOUCHLINE, share);
        int endRows = near ? 0 : (int) Math.floor(2 * hw / ROW_M) + 1;
        int endPlaces = (int) Math.floor((GOAL_BACK_M - GOAL_FRONT_M) / PLACE_M) + 1;
        int endDepth = near ? 0 : CrowdLayout.rows(endPlaces, endShare);
        int capacity = places * rows + endRows * endDepth * 2;
        ensure(capacity);
        count = 0;
        // far to near (descending y): the far bank from its back row, the near line from the touchline outward
        for (int r = rows - 1; r >= 0; r--) {
            double y = near ? -(hw + NEAR_FRONT_M + (rows - 1 - r) * NEAR_ROW_M) : hw + FAR_FRONT_M + r * ROW_M;
            double offset = (r & 1) * PLACE_M * 0.5;
            for (int k = 0; k < places; k++) {
                double fill = rng.nextDouble();
                double jx = (rng.nextDouble() - 0.5) * PLACE_M * 0.6;
                double jy = (rng.nextDouble() - 0.5) * (near ? NEAR_ROW_M : ROW_M) * 0.3;
                int look = rng.nextInt(LOOKS);
                float phase = rng.nextFloat();
                float threshold = 0.15f + 0.7f * rng.nextFloat();
                float roll = rng.nextFloat();
                if (fill >= share) {
                    continue;
                }
                xs[count] = (float) (-hl + k * PLACE_M + offset + jx);
                ys[count] = (float) (y + jy);
                looks[count] = (byte) look;
                phases[count] = phase;
                thresholds[count] = threshold;
                rolls[count] = roll;
                stands[count] = (byte) (near ? CrowdMoments.NEAR : CrowdMoments.FAR);
                count++;
            }
        }
        // behind both goals, back to front by ground line (after the far bank, which lies further back)
        double hlGoal = pitch.halfLength();
        for (int r = 0; r < endRows; r++) {
            double y = hw - r * ROW_M;
            double offset = (r & 1) * PLACE_M * 0.5;
            for (int side = 0; side < 2; side++) {
                double dir = side == 0 ? -1 : 1;
                for (int k = endPlaces - endDepth; k < endPlaces; k++) {
                    double fill = rng.nextDouble();
                    double jx = (rng.nextDouble() - 0.5) * PLACE_M * 0.6;
                    double jy = (rng.nextDouble() - 0.5) * ROW_M * 0.3;
                    int look = rng.nextInt(LOOKS);
                    float phase = rng.nextFloat();
                    float threshold = 0.15f + 0.7f * rng.nextFloat();
                    float roll = rng.nextFloat();
                    if (fill >= endShare) {
                        continue;
                    }
                    xs[count] = (float) (dir * (hlGoal + GOAL_BACK_M - k * PLACE_M - offset) + jx);
                    ys[count] = (float) (y + jy);
                    looks[count] = (byte) look;
                    phases[count] = phase;
                    thresholds[count] = threshold;
                    rolls[count] = roll;
                    stands[count] = (byte) CrowdMoments.END;
                    count++;
                }
            }
        }
    }

    /**
     * STANDS-01: places from the ground's stands. Each section (a structure or a side's open part) holds its share of
     * the gate ({@link GroundStands#fills}; covered places first on a wet day): rows = round(maxRows x fill) of the
     * section's kind, filled from the rope outward, each row at density = fill. Same order as the generic crowd (far
     * to near by ground line, the ends after the far side) and the same seeded draws per place.
     */
    private void buildStands(GroundStands.Layout layout, PitchGeometry pitch, int size, int cap) {
        builtWet = VfxCatalog.Ground.of(view.surface(), view.wetness()) == VfxCatalog.Ground.WET;
        sectionFills = GroundStands.fills(layout, size, cap, builtWet);
        int n = layout.sections().size();
        int[] rows = new int[n];
        double[] density = new double[n];
        for (GroundStands.Section sec : layout.sections()) {
            double f = sectionFills[sec.index];
            if (sec.side == GroundStands.Side.NEAR) {
                f *= CrowdLayout.FULL[CrowdLayout.NEAR]; // the near line stays thin: it must not hide the play
            }
            density[sec.index] = f;
            rows[sec.index] = CrowdLayout.rows(sec.maxRows(), f);
            if (sec.side == GroundStands.Side.NEAR) {
                rows[sec.index] = Math.min(rows[sec.index], NEAR_ROWS); // CROWD-ROW: one row at the near rope
            }
        }
        Random rng = new Random(view.crowdSeed());
        double hlSide = pitch.halfLength() + END_M;
        double hw = pitch.halfWidth();
        int places = (int) Math.ceil(2 * hlSide / PLACE_M);
        GroundStands.Side line = near ? GroundStands.Side.NEAR : GroundStands.Side.FAR;
        // the section at each place along the touchline, and the most rows any of them draws
        short[] at = new short[places];
        int maxRows = 0;
        int total = 0;
        for (int k = 0; k < places; k++) {
            GroundStands.Section sec = layout.at(line, -hlSide + (k + 0.5) * PLACE_M, pitch);
            at[k] = (short) (sec == null ? -1 : sec.index);
            int r = sec == null ? 0 : rows[sec.index];
            maxRows = Math.max(maxRows, r);
            total += r;
        }
        int endRows = near ? 0 : (int) Math.floor(2 * hw / ROW_M) + 1;
        int endMax = 0;
        if (!near) {
            for (GroundStands.Section sec : layout.sections()) {
                if (sec.side.end()) {
                    endMax = Math.max(endMax, rows[sec.index]);
                }
            }
        }
        ensure(total + endRows * endMax * 2);
        count = 0;
        // far to near (descending y): the far side from its back row, the near line from the touchline outward
        for (int r = maxRows - 1; r >= 0; r--) {
            double y = near ? -(hw + NEAR_FRONT_M + (maxRows - 1 - r) * NEAR_ROW_M) : hw + FAR_FRONT_M + r * ROW_M;
            int row = near ? maxRows - 1 - r : r;
            double offset = (r & 1) * PLACE_M * 0.5;
            for (int k = 0; k < places; k++) {
                int sec = at[k];
                if (sec < 0 || row >= rows[sec]) {
                    continue;
                }
                place(rng, sec, density[sec], -hlSide + k * PLACE_M + offset, y, near ? NEAR_ROW_M : ROW_M,
                        near ? CrowdMoments.NEAR : CrowdMoments.FAR);
            }
        }
        // behind both goals, back to front by ground line; each end's depth is its section's rows
        double hlGoal = pitch.halfLength();
        for (int r = 0; r < endRows; r++) {
            double y = hw - r * ROW_M;
            double offset = (r & 1) * PLACE_M * 0.5;
            for (int side = 0; side < 2; side++) {
                GroundStands.Section sec = layout.at(side == 0 ? GroundStands.Side.LEFT : GroundStands.Side.RIGHT, y,
                        pitch);
                if (sec == null) {
                    continue;
                }
                double dir = side == 0 ? -1 : 1;
                for (int j = rows[sec.index] - 1; j >= 0; j--) {
                    place(rng, sec.index, density[sec.index], dir * (hlGoal + GOAL_FRONT_M + j * PLACE_M + offset), y,
                            ROW_M, CrowdMoments.END);
                }
            }
        }
    }

    /** One place: the seeded draws of the generic crowd; a figure when the fill draw is under the density. */
    private void place(Random rng, int section, double density, double x, double y, double rowM, int stand) {
        double fill = rng.nextDouble();
        double jx = (rng.nextDouble() - 0.5) * PLACE_M * 0.6;
        double jy = (rng.nextDouble() - 0.5) * rowM * 0.3;
        int look = rng.nextInt(LOOKS);
        float phase = rng.nextFloat();
        float threshold = 0.15f + 0.7f * rng.nextFloat();
        float roll = rng.nextFloat();
        if (fill >= density) {
            return;
        }
        xs[count] = (float) (x + jx);
        ys[count] = (float) (y + jy);
        looks[count] = (byte) look;
        phases[count] = phase;
        thresholds[count] = threshold;
        rolls[count] = roll;
        stands[count] = (byte) stand;
        sections[count] = (short) section;
        count++;
    }

    private void ensure(int n) {
        if (xs.length < n) {
            xs = new float[n];
            ys = new float[n];
            looks = new byte[n];
            phases = new float[n];
            thresholds = new float[n];
            rolls = new float[n];
            choices = new int[n];
            stands = new byte[n];
            shownXs = new float[n];
            shownYs = new float[n];
            gone = new boolean[n];
            walkedM = new float[n];
            walkedAt = new double[n];
            sections = new short[n];
        }
        java.util.Arrays.fill(sections, (short) -1);
        java.util.Arrays.fill(walkedAt, Double.NaN);
    }

    /** Sprite table from the crowd sheet (once per sprite source). */
    private void table(ActorSprites sprites) {
        if (sprites == builtSprites) {
            return;
        }
        builtSprites = sprites;
        table = new ActorSprites.Sprite[LOOKS][MOODS.length][];
        boolean any = false;
        for (int v = 0; v < LOOKS; v++) {
            for (int m = 0; m < MOODS.length; m++) {
                String prefix = String.format("crowd/v%02d/%s/", v, MOODS[m]);
                table[v][m] = frames(sprites, "crowd", prefix, 1);
                any |= table[v][m].length > 0;
            }
        }
        if (!any) {
            table = null;
        }
    }

    /** Frames {@code prefix0, prefix1, ...} of a sheet while they exist. */
    static ActorSprites.Sprite[] frames(ActorSprites sprites, String kind, String prefix, int scale) {
        int n = 0;
        while (n < 64 && sprites.sprite(kind, prefix + n, scale) != null) {
            n++;
        }
        ActorSprites.Sprite[] out = new ActorSprites.Sprite[n];
        for (int f = 0; f < n; f++) {
            out[f] = sprites.sprite(kind, prefix + f, scale);
        }
        return out;
    }

    private static final int[] COATS = { ArtMath.SOOT, ArtMath.COAL, ArtMath.WOOD_DK, ArtMath.SLATE, ArtMath.NAVY,
            ArtMath.BRICK_DK };

    /**
     * CROWD-ROW: a near figure in the silhouette tone at {@code alpha}; the rows over the near touchline ({@code line})
     * at {@link #NEAR_OVER_PITCH_ALPHA} of it. Same placement as {@link SpriteScale#draw}.
     */
    private void drawSplit(Batch batch, ActorSprites.Sprite s, double sx, double sy, float texel, int mag, double line,
            float alpha) {
        int m = Math.max(1, mag);
        float k = texel / m;
        float left = SpriteScale.snap(sx, m) - s.pivotX * k;
        float bottom = SpriteScale.snap(sy, m) - s.footY * k;
        int over = rowsOver(bottom + s.height * k, line, k, s.height);
        if (over > 0) {
            part.setRegion(s.region, 0, 0, s.width, over);
            ViewColors.set(batch, NEAR_SILHOUETTE, alpha * (float) NEAR_OVER_PITCH_ALPHA);
            batch.draw(part, left, bottom + (s.height - over) * k, s.width * k, over * k);
        }
        if (over < s.height) {
            part.setRegion(s.region, 0, over, s.width, s.height - over);
            ViewColors.set(batch, NEAR_SILHOUETTE, alpha);
            batch.draw(part, left, bottom, s.width * k, (s.height - over) * k);
        }
        ViewColors.white(batch);
    }

    /**
     * CROWD-ROW: this frame's men (players, officials, the two trainers) and the ball as rough screen rects (a doll is
     * about 1 m wide, 2.8 m tall).
     */
    private void collectMen(ViewCamera cam) {
        menCount = 0;
        InterpolationPass ip = getEngine() == null ? null : getEngine().getSystem(InterpolationPass.class);
        int n = (ip == null ? 0 : ip.size()) + 2;
        if (men.length < n * 4) {
            men = new float[n * 4];
        }
        for (int i = 0; ip != null && i < ip.size(); i++) {
            ViewTransform t = ip.get(i);
            addMan(cam, t.x, t.y, t.z);
        }
        TrainerLife life = view.trainers();
        if (life != null) {
            for (int team = 0; team < 2; team++) {
                addMan(cam, life.x(team), life.y(team), 0);
            }
        }
    }

    private void addMan(ViewCamera cam, double wx, double wy, double wz) {
        if (Double.isNaN(wx) || Double.isNaN(wy)) {
            return;
        }
        double sc = cam.scale(wy);
        double x = cam.screenX(wx, wy);
        double y = cam.screenY(wy, Math.max(0, wz));
        men[menCount * 4] = (float) (x - 0.5 * sc);
        men[menCount * 4 + 1] = (float) (y - 0.3 * sc);
        men[menCount * 4 + 2] = (float) (x + 0.5 * sc);
        men[menCount * 4 + 3] = (float) (y + 2.8 * sc);
        menCount++;
    }

    /** Whether a rect (left, bottom, right, top) overlaps any of this frame's men. */
    private boolean overMan(double l, double b, double r, double t) {
        for (int i = 0; i < menCount; i++) {
            int o = i * 4;
            if (l < men[o + 2] && r > men[o] && b < men[o + 3] && t > men[o + 1]) {
                return true;
            }
        }
        return false;
    }

    /** Texels tall of the {@link #placeholder} figure. */
    static final int PLACEHOLDER_TEXELS = 9;

    /**
     * No sheet: a dark coat and a face, sized like the figure ({@code k} art pixels per texel); in the near row
     * ({@code silhouette}) both in the silhouette tone at {@code alpha}.
     */
    private static void placeholder(Batch batch, TextureRegion white, int look, double sx, double sy, float k, int mag,
            boolean silhouette, float alpha) {
        float x = SpriteScale.snap(sx, mag);
        float y = SpriteScale.snap(sy, mag);
        ViewColors.set(batch, silhouette ? NEAR_SILHOUETTE : COATS[look % COATS.length], alpha);
        batch.draw(white, x - 2 * k, y, 4 * k, 7 * k);
        ViewColors.set(batch, silhouette ? NEAR_SILHOUETTE : ArtMath.SKIN, alpha);
        batch.draw(white, x - k, y + 7 * k, 2 * k, 2 * k);
        ViewColors.white(batch);
    }

    /** VIEW-CROWD65: how long a goal's rattles are waved, view seconds (placeholder, D30). */
    static final double RATTLE_S = 6;
    /** VIEW-CROWD65: figures shorter than this (art pixels) carry no props. */
    static final double PROP_MIN_H = 7;
    /** Hair tones of a bare head (dark, brown, fair, grey). */
    private static final int[] HAIR = { 0x2A2018, 0x4A3520, 0x7A5A30, 0x9A9A98 };
    private static final int RATTLE_WOOD = 0x6B4A2A;
    private static final int RATTLE_BLADE = 0xD8C9A0;

    /**
     * VIEW-CROWD65: the era's props on a far-bank figure, drawn over his sprite: a bare head for the share without a
     * hat (the sheets bake in headwear), a scarf and a rosette in his side's colours, and a rattle waved for
     * {@link #RATTLE_S} seconds after a goal by the scoring side's people. Who carries what is a hash of the crowd seed
     * and the figure ({@link CrowdLook#pick}): steady every frame, no random source.
     */
    private void props(Batch batch, TextureRegion white, CrowdLook look, int i, ActorSprites.Sprite s, double sx,
            double sy, float texel, int mag, double cheer, double goalAge, double now, boolean slumped) {
        float k = texel / Math.max(1, mag);
        float body = (s.height - s.footY) * k;
        if (body < PROP_MIN_H) {
            return;
        }
        long seed = view.crowdSeed();
        float x = SpriteScale.snap(sx, mag);
        float y = SpriteScale.snap(sy, mag);
        float top = y + body;
        boolean hatless = CrowdLook.pick(seed, i, CrowdLook.SALT_HAT) >= look.hatShare();
        if (look.woman(seed, i, stands[i])) {
            woman(batch, white, look, i, hatless, x, y, top, body, k);
        } else if (hatless) {
            ViewColors.set(batch, HAIR[looks[i] % HAIR.length], 1f);
            batch.draw(white, x - 1.5f * k, top - 1.5f * k, 3 * k, 2 * k);
        }
        boolean scarf = CrowdLook.pick(seed, i, CrowdLook.SALT_SCARF) < look.scarfShare();
        boolean rosette = CrowdLook.pick(seed, i, CrowdLook.SALT_ROSETTE) < look.rosetteShare();
        if (scarf || rosette) {
            double home = CrowdLayout.homeShareAt(xs[i], view.pitch().halfLength(), view.crowdNeutral());
            int team = CrowdLook.pick(seed, i, CrowdLook.SALT_SIDE) < home ? 0 : 1;
            int colour = view.sideColour(team);
            if (scarf) {
                ViewColors.set(batch, colour, 1f);
                batch.draw(white, x - 1.5f * k, y + body * 0.62f, 3 * k, k);
                batch.draw(white, x + 0.5f * k, y + body * 0.62f - 1.5f * k, k, 1.5f * k);
            }
            if (rosette) {
                ViewColors.set(batch, colour, 1f);
                batch.draw(white, x - 1.5f * k, y + body * 0.45f, 1.5f * k, 1.5f * k);
                ViewColors.set(batch, ArtMath.WHITE, 1f);
                batch.draw(white, x - 1.5f * k, y + body * 0.45f + k, 0.75f * k, 0.75f * k);
            }
        }
        if (look.rattles() && cheer > 0 && !slumped && goalAge >= 0 && goalAge <= RATTLE_S
                && CrowdLook.pick(seed, i, CrowdLook.SALT_RATTLE) < look.rattleShare() * (stands[i] == CrowdMoments.END ? 2 : 1)) {
            boolean swing = ((int) Math.floor(now * 8 + phases[i] * 4)) % 2 == 0;
            ViewColors.set(batch, RATTLE_WOOD, 1f);
            batch.draw(white, x + 2 * k, top - k, k, 3 * k);
            ViewColors.set(batch, RATTLE_BLADE, 1f);
            batch.draw(white, x + (swing ? 1 : 2) * k, top + 2 * k, 3 * k, k);
        }
        ViewColors.white(batch);
    }

    /** VIEW-WOMEN: skirt and hat tones (dark wool, plum, bottle green, slate). */
    private static final int[] SKIRTS = { 0x2E2A30, 0x4A2E3E, 0x2C4034, 0x3C4658 };
    private static final int[] BONNETS = { 0x2A2018, 0x5A3A4A, 0x6A5A40, 0xC8BCA0 };

    /**
     * VIEW-WOMEN: a woman on the far bank, drawn over her sheet figure: a long skirt that flares to the ground (it
     * shortens as the era's hats go), and a hat with a wide brim when the era still wears one, else bare hair.
     */
    private void woman(Batch batch, TextureRegion white, CrowdLook look, int i, boolean hatless, float x, float y,
            float top, float body, float k) {
        float len = (float) look.skirtLength() * body;
        ViewColors.set(batch, SKIRTS[looks[i] % SKIRTS.length], 1f);
        batch.draw(white, x - 2f * k, y, 4 * k, len * 0.5f);
        batch.draw(white, x - 1.5f * k, y + len * 0.5f, 3 * k, len * 0.5f);
        if (hatless) {
            ViewColors.set(batch, HAIR[looks[i] % HAIR.length], 1f);
            batch.draw(white, x - 1.5f * k, top - 1.5f * k, 3 * k, 2 * k);
        } else {
            ViewColors.set(batch, BONNETS[(looks[i] / 2) % BONNETS.length], 1f);
            batch.draw(white, x - 2.5f * k, top - k, 5 * k, k);
            batch.draw(white, x - 1.5f * k, top, 3 * k, k);
        }
        ViewColors.white(batch);
    }

    private static final int[] HATS = { ArtMath.SOOT, ArtMath.COAL, ArtMath.WOOD_DK };
    private static final int[] CAPS = { 0x5A4A3A, 0x3E4A5A, 0x6A5030 };
    private static final int HANDKERCHIEF = 0xEDE6D2;
    private static final int STICK = 0x6B4A2A;
    private static final int UMBRELLA = 0x2A2A30;

    /** A cap or hat, stick, umbrella or handkerchief in the air; the stick and umbrella turn with their age. */
    private static void tossed(Batch batch, TextureRegion white, int look, double sx, double sy, int choice, int mag,
            int kind, double age) {
        float k = SpriteScale.texel(choice) / (float) mag;
        float x = SpriteScale.snap(sx, mag);
        float y = SpriteScale.snap(sy, mag);
        boolean turn = ((int) Math.floor(age * 5)) % 2 == 0;
        switch (kind) {
        case CrowdMoments.TOSS_STICK:
            ViewColors.set(batch, STICK, 1f);
            if (turn) {
                batch.draw(white, x - k, y, k, 4 * k);
            } else {
                batch.draw(white, x - 2 * k, y + k, 4 * k, k);
            }
            break;
        case CrowdMoments.TOSS_UMBRELLA:
            ViewColors.set(batch, UMBRELLA, 1f);
            batch.draw(white, x - 2 * k, y + 2 * k, 4 * k, k);
            batch.draw(white, x - k, y + 3 * k, 2 * k, k);
            ViewColors.set(batch, STICK, 1f);
            batch.draw(white, x, y, k, 2 * k);
            break;
        case CrowdMoments.TOSS_HANDKERCHIEF:
            ViewColors.set(batch, HANDKERCHIEF, 1f);
            batch.draw(white, x - k, y, turn ? 3 * k : 2 * k, turn ? 2 * k : 3 * k);
            break;
        default:
            // a cap (light, flat) for one in three, otherwise a hat (dark brim and crown)
            if (look % 3 == 0) {
                ViewColors.set(batch, CAPS[look % CAPS.length], 1f);
                batch.draw(white, x - 2 * k, y, 4 * k, k);
                batch.draw(white, x - k, y + k, 2 * k, k);
                batch.draw(white, x - 3 * k, y, k, k);
            } else {
                ViewColors.set(batch, HATS[look % HATS.length], 1f);
                batch.draw(white, x - 2 * k, y, 4 * k, k);
                batch.draw(white, x - k, y + k, 2 * k, k);
            }
            break;
        }
        ViewColors.white(batch);
    }

    // ---- inspection -------------------------------------------------------------------------------------------------

    /** Spectator figures placed. */
    public int figures() {
        return count;
    }

    /** Figures in view in the last frame. */
    public int drawn() {
        return drawn;
    }

    /** CROWD-ROW: near-row figures hidden around the ball in the last frame (0 on the far bank). */
    public int thinned() {
        return thinned;
    }

    /** CROWD-ROW: near-row figures faded where they would stand over a man in the last frame (drawn frames only). */
    public int behind() {
        return behind;
    }

    /** Figures in view in the last frame in a mood ({@link #CALM} .. {@link #ENCROACH}). */
    public int moodCount(int mood) {
        return moodCounts[mood];
    }

    /** Position along the pitch of figure {@code i}. */
    public float figureX(int i) {
        return xs[i];
    }

    /** Ground line of figure {@code i}. */
    public float figureY(int i) {
        return ys[i];
    }

    /** Where figure {@code i} stood in the last frame (his place, or where a moment took him). */
    public float shownX(int i) {
        return shownXs[i];
    }

    public float shownY(int i) {
        return shownYs[i];
    }

    /** Stand of figure {@code i} ({@link CrowdMoments#FAR}, {@link CrowdMoments#NEAR}, {@link CrowdMoments#END}). */
    public int stand(int i) {
        return stands[i];
    }

    /** STANDS-01: the stands section of figure {@code i} ({@link GroundStands.Section#index}; -1 generic crowd). */
    public int section(int i) {
        return sections[i];
    }

    /** STANDS-01: how full each stands section is (by index) as last built; empty on the generic crowd. */
    public double[] sectionFills() {
        return builtStands == null ? new double[0] : sectionFills.clone();
    }

    /** STANDS-01: whether the last build counted the day as wet (covered places fill first). */
    public boolean builtWet() {
        return builtWet;
    }

    /** Whether figure {@code i} had gone home in the last frame. */
    public boolean gone(int i) {
        return gone[i];
    }

    /** Figures away from their place in the last frame (surging, leaving, on the pitch). */
    public int moved() {
        return moved;
    }

    /** Figures gone home in the last frame. */
    public int left() {
        return left;
    }

    /** Tossed things in the air (in view) in the last frame. */
    public int tossing() {
        return tossing;
    }

    /** Figures slumped (their side behind late on) in the last frame. */
    public int slumped() {
        return slumped;
    }
}

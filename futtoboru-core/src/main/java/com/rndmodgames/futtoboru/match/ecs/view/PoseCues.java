package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.Arrays;

import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.laws.LawRecord;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;

/**
 * Action poses of the watch view (F-20), pure view state, headless: fed the tick's {@link ActionRecord}s and
 * {@link LawRecord}s (read only, copied at once: the simulation reuses them), it remembers per man which short pose
 * he is playing and since when, and answers by the view clock, so nothing here depends on the frame rate and nothing
 * reaches the simulation (the state hash stays untouched).
 *
 * <p>Cues: a kick (shot, clearance, cross or long pass; contact and follow-through), a header, a throw-in (the taker
 * holds the ball overhead while the restart is ready, then throws), a keeper's catch, punch or dive (sideways to the
 * ball, in the direction of the dive). A cue ends by itself after its {@link Cue#seconds}; the man is then back to
 * run or idle. A wind-up (the kick's first frame) is held while a kick is armed with the ball at his feet
 * ({@link #windup}). The getting up after a fall ({@link #GET_UP_S}) is played by {@link IndexActorSprites}.
 */
public final class PoseCues {

    /** A short pose; {@link #anim} is the baked animation (player or keeper set), frames and fps as baked. */
    public enum Cue {
        NONE("", 0, 0), KICK("kick", 4, 10), HEADER("header", 3, 8), THROW("throwin", 2, 4),
        THROW_READY("throwin", 1, 4), CATCH("catch", 3, 8), PUNCH("punch", 3, 10), DIVE("dive", 3, 7),
        /** ANIM-01 (appended: the replay buffer stores the ordinal): first touch, standing tackle, appeal, keeper's bounce. */
        TRAP("trap", 3, 8), TACKLE("tackle", 4, 10), APPEAL("appeal", 3, 4, 1.0), BOUNCE("bounce", 4, 6),
        /** ANIM-02 (appended): an umpire's raised flag, the referee's signal; officials only. */
        FLAG("flag", 2, 2, 1.5), SIGNAL("signal", 2, 2, 1.2),
        /** D-01 (appended): a short side-foot pass (under {@link #LONG_PASS_M}); outfield only. */
        PASS("pass", 3, 10),
        /** VIEW-DIVE (appended): a keeper's hand-off in a dive (parry): the arm pushes the ball away. */
        PARRY("parry", 3, 10),
        /** ANIM-06 (appended): a keeper's volley from the hands (punt) and drop-kick; keeper only. */
        PUNT("punt", 4, 10), DROPKICK("dropkick", 4, 10),
        /** ANIM-07 (appended): the shoulder charger's brace, the man charged staggering; their length is set per man. */
        BRACE("brace", 3, 6), STAGGER("stagger", 4, 8),
        /**
         * ANIM-08 (appended): a contested high ball. JUMP is the leap (arms up) with the view hop; the man who wins
         * heads from the leap (HEADER_LEAP: the header frames, coming down from the apex) and the loser lands (LAND).
         */
        JUMP("jump", 3, 7), LAND("land", 3, 8), HEADER_LEAP("header", 3, 8);

        public final String anim;
        public final int frames;
        public final int fps;
        /** Seconds the last frame is held after the animation ended. */
        public final double hold;

        Cue(String anim, int frames, int fps) {
            this(anim, frames, fps, 0);
        }

        Cue(String anim, int frames, int fps, double hold) {
            this.anim = anim;
            this.frames = frames;
            this.fps = fps;
            this.hold = hold;
        }

        /** How long the cue plays. */
        public double seconds() {
            return fps == 0 ? 0 : (double) frames / fps + hold;
        }
    }

    /** A pass of at least this many metres is "long" and gets the full kick. */
    public static final double LONG_PASS_M = 18.0;
    /** A keeper dives when the ball is at least this far to his side (across his facing), m. */
    public static final double DIVE_LATERAL_M = 0.8;
    /** A kick armed with the ball this close winds up (m). */
    public static final double WINDUP_REACH_M = 1.4;
    /** A man getting up plays the fall backwards for this long (s). */
    public static final double GET_UP_S = 0.5;
    /** A ball met at least this fast (m/s) and played on with a touch is a first touch (trap). */
    public static final double TRAP_SPEED_MPS = 5.0;
    /** A ball taken off a man within this many ticks of his dribbling touch is a tackle (as {@code StatsDetector}). */
    public static final long TACKLE_WINDOW_TICKS = 30;
    /** The men of the claiming side nearest a claim who raise an arm. */
    public static final int APPEALERS = 3;
    /** The referee signals this long after the decision (s). */
    public static final double SIGNAL_DELAY_S = 0.4;
    /** ANIM-08: the highest lift of a jump's hop, m. */
    public static final double HOP_M = 0.4;
    /** Kick cues start on the contact frame (the wind-up was shown before). */
    private static final int KICK_CONTACT_FRAME = 1;

    private Cue[] cue = new Cue[32];
    private double[] start = new double[32];
    private double[] heading = new double[32];
    /** ANIM-07: seconds a cue is shown when it is not its natural length (0 = natural). */
    private double[] span = new double[32];
    /** ANIM-08: the cue that follows the first one (a jump is followed by a landing), NONE when none. */
    private Cue[] then = new Cue[32];
    /** ANIM-08: until when a man is in the air of a contested ball (a header in that time is a leaping header). */
    private double[] leapUntil = new double[32];
    private long lastContactTick = -1;
    private long lastActionTick = -1;
    private long lastLawTick = -1;
    private int throwReady = -1;
    private int dribbleTeam = -1;
    private int dribbleActor = -1;
    private long dribbleTick = Long.MIN_VALUE;

    public PoseCues() {
        Arrays.fill(cue, Cue.NONE);
        Arrays.fill(then, Cue.NONE);
        Arrays.fill(leapUntil, Double.NEGATIVE_INFINITY);
    }

    // ---- feeding --------------------------------------------------------------------------------------------------

    /** Whether the action records of {@code tick} are new (the simulation keeps them until the next tick). */
    public boolean newActions(long tick) {
        if (tick == lastActionTick) {
            return false;
        }
        lastActionTick = tick;
        return true;
    }

    /** ANIM-07: whether the contact records of {@code tick} are new. */
    public boolean newContacts(long tick) {
        if (tick == lastContactTick) {
            return false;
        }
        lastContactTick = tick;
        return true;
    }

    /** Whether the law records of {@code tick} are new. */
    public boolean newLaws(long tick) {
        if (tick == lastLawTick) {
            return false;
        }
        lastLawTick = tick;
        return true;
    }

    /**
     * Reads one action. Outfield: a header, a kick that is a shot, clearance, cross or long pass. Keeper: catch, punch,
     * dive for a ball to his side, a throw or punt from his hands.
     *
     * @param keeper  the actor is slot 0
     * @param lateral keeper only: signed distance of the ball from his facing line, m (+ = his left)
     * @param facing  keeper only: his facing, rad
     */
    public void onAction(ActionRecord r, boolean keeper, double lateral, double facing, double now) {
        Cue c = forAction(r, keeper, lateral);
        if (!keeper && (c == Cue.NONE || c == Cue.TRAP) && tackleWon(r)) {
            c = Cue.TACKLE;
        }
        if (r.outcome == ActionRecord.TOUCHED && r.intent == ActionIntent.DRIBBLE_TOUCH) {
            dribbleTeam = r.team;
            dribbleActor = r.actor;
            dribbleTick = r.tick;
        }
        if (c == Cue.HEADER && leaping(r.actor, now)) {
            c = Cue.HEADER_LEAP; // ANIM-08: he went up for it: the same frames, coming down from the leap
        }
        if (c == Cue.NONE) {
            return;
        }
        double h = Double.NaN;
        if (c == Cue.DIVE) {
            h = facing + (lateral >= 0 ? Math.PI / 2 : -Math.PI / 2);
        }
        start(r.actor, c, h, now);
    }

    /** The ball was taken: an opponent played it within {@link #TACKLE_WINDOW_TICKS} of another man's dribbling touch. */
    private boolean tackleWon(ActionRecord r) {
        boolean played = r.outcome == ActionRecord.TOUCHED || r.outcome == ActionRecord.KICKED
                || r.outcome == ActionRecord.BLOCKED;
        return played && dribbleTeam >= 0 && r.team != dribbleTeam && r.actor != dribbleActor
                && r.tick - dribbleTick >= 0 && r.tick - dribbleTick <= TACKLE_WINDOW_TICKS;
    }

    /** The cue of an action (pure; see {@link #onAction}). */
    public static Cue forAction(ActionRecord r, boolean keeper, double lateral) {
        boolean wide = Math.abs(lateral) >= DIVE_LATERAL_M;
        return switch (r.outcome) {
            case ActionRecord.HEADED -> Cue.HEADER;
            case ActionRecord.THROWN -> keeper ? Cue.THROW : Cue.NONE; // a throw-in comes with its law record
            case ActionRecord.CAUGHT -> keeper ? (wide ? Cue.DIVE : Cue.CATCH) : Cue.NONE;
            case ActionRecord.PARRIED -> keeper ? (wide ? Cue.PARRY : Cue.PUNCH) : Cue.NONE;
            case ActionRecord.PUNCHED -> keeper ? Cue.PUNCH : Cue.NONE;
            case ActionRecord.KICKED -> keeper && r.handled ? (r.intent == ActionIntent.PASS ? Cue.DROPKICK : Cue.PUNT)
                    : longKick(r) ? Cue.KICK : shortPass(r) && !keeper ? Cue.PASS : Cue.NONE;
            case ActionRecord.BOUNCED -> keeper ? Cue.BOUNCE : Cue.NONE;
            case ActionRecord.TOUCHED -> r.incomingSpeed >= TRAP_SPEED_MPS ? Cue.TRAP : Cue.NONE;
            default -> Cue.NONE;
        };
    }

    private static boolean shortPass(ActionRecord r) {
        return r.intent == ActionIntent.PASS && !longKick(r);
    }

    private static boolean longKick(ActionRecord r) {
        ActionIntent i = r.intent;
        if (i == ActionIntent.SHOT || i == ActionIntent.CLEAR || i == ActionIntent.CROSS) {
            return true;
        }
        if (i == ActionIntent.PASS) {
            double dx = r.targetX - r.beforeX;
            double dy = r.targetY - r.beforeY;
            return dx * dx + dy * dy >= LONG_PASS_M * LONG_PASS_M;
        }
        return false;
    }

    /** The law records whose claim makes the claiming side's nearest men raise an arm to the umpire. */
    public static boolean claim(LawRecord r) {
        if (!r.appealed || r.appealingTeam < 0) {
            return false;
        }
        return r.type == LawRecord.DISPUTED_GOAL || r.type == LawRecord.FOUL || r.type == LawRecord.OFFSIDE
                || r.type == LawRecord.HANDBALL || r.type == LawRecord.CARRYING;
    }

    /** The law records the referee decides on with a signal: a foul, offside, handball, carrying or goal with a restart. */
    public static boolean decision(LawRecord r) {
        boolean type = r.type == LawRecord.FOUL || r.type == LawRecord.OFFSIDE || r.type == LawRecord.HANDBALL
                || r.type == LawRecord.CARRYING || r.type == LawRecord.DISPUTED_GOAL || r.type == LawRecord.GOAL;
        return type && r.restartType >= 0;
    }

    /** Reads one law decision: a throw-in taken is thrown; a rough or from-behind foul is a hack by the offender. */
    public void onLaw(LawRecord r, double now) {
        if (r.type == LawRecord.FOUL && r.offender >= 0
                && (r.foulKind == LawRecord.FOUL_FROM_BEHIND || r.foulKind == LawRecord.FOUL_ROUGH)) {
            start(r.offender, Cue.TACKLE, Double.NaN, now);
        }
        if (r.type == LawRecord.RESTART_TAKEN && r.restartType == RestartType.THROW_IN.ordinal() && r.offender >= 0) {
            start(r.offender, Cue.THROW, Double.NaN, now);
            if (throwReady == r.offender) {
                throwReady = -1;
            }
        }
    }

    /** Who stands ready to throw in (arms overhead), -1 nobody; set by the pass from the play state. */
    public void setThrowReady(int actor) {
        throwReady = actor;
    }

    /** ANIM-02: starts a cue {@code delay} seconds after {@code now} (nothing shows before). */
    public void startLater(int actor, Cue c, double now, double delay) {
        start(actor, c, Double.NaN, now + delay);
    }

    /** Starts a cue for man {@code actor} at view time {@code now}; {@code heading} NaN = keep his facing. */
    public void start(int actor, Cue c, double heading, double now) {
        if (actor < 0) {
            return;
        }
        grow(actor);
        cue[actor] = c;
        start[actor] = c == Cue.KICK || c == Cue.PUNT || c == Cue.DROPKICK ? now - (double) KICK_CONTACT_FRAME / c.fps : now;
        this.heading[actor] = heading;
        this.span[actor] = 0;
        this.then[actor] = Cue.NONE;
        this.leapUntil[actor] = Double.NEGATIVE_INFINITY;
    }

    /** ANIM-08: whether man {@code actor} is in the air of a contested ball at view time {@code now}. */
    public boolean leaping(int actor, double now) {
        return actor >= 0 && actor < leapUntil.length && now <= leapUntil[actor];
    }

    /**
     * ANIM-08: man {@code actor} goes up for a contested high ball: a jump, then (if nothing replaces it, e.g. his
     * header) a landing. Ignored while he is already jumping or landing.
     */
    public void contest(int actor, double now) {
        if (actor < 0) {
            return;
        }
        Cue now0 = cue(actor, now);
        if (now0 == Cue.JUMP || now0 == Cue.LAND || now0 == Cue.HEADER_LEAP) {
            return;
        }
        start(actor, Cue.JUMP, Double.NaN, now);
        then[actor] = Cue.LAND;
        leapUntil[actor] = now + Cue.JUMP.seconds();
    }

    /**
     * ANIM-08: the lift of the drawn man above his sim spot, m, view only (the shadow stays on the ground): 0 at the
     * start and the end of every cue. A jump is a hop (a sine arch); a leaping header comes down from the apex.
     */
    public static double hop(Cue c, double age) {
        if (c == Cue.JUMP) {
            double u = age / c.seconds();
            return u <= 0 || u >= 1 ? 0 : HOP_M * Math.sin(Math.PI * u);
        }
        if (c == Cue.HEADER_LEAP) {
            double u = age / c.seconds();
            return u >= 0.5 ? 0 : HOP_M * Math.cos(Math.PI * Math.max(0, u));
        }
        return 0;
    }

    /**
     * ANIM-07: starts a cue that is shown for {@code seconds} (its frames stretched over that time, see {@link #age}).
     */
    public void startSpan(int actor, Cue c, double now, double seconds) {
        if (actor < 0) {
            return;
        }
        start(actor, c, Double.NaN, now);
        span[actor] = seconds;
    }

    private void grow(int actor) {
        if (actor >= cue.length) {
            int n = Math.max(actor + 1, cue.length * 2);
            int old = cue.length;
            cue = Arrays.copyOf(cue, n);
            Arrays.fill(cue, old, n, Cue.NONE);
            then = Arrays.copyOf(then, n);
            Arrays.fill(then, old, n, Cue.NONE);
            leapUntil = Arrays.copyOf(leapUntil, n);
            Arrays.fill(leapUntil, old, n, Double.NEGATIVE_INFINITY);
            start = Arrays.copyOf(start, n);
            heading = Arrays.copyOf(heading, n);
            span = Arrays.copyOf(span, n);
        }
    }

    // ---- answering ------------------------------------------------------------------------------------------------

    /** The cue man {@code actor} plays at view time {@code now}: {@link Cue#NONE} when none or it has ended. */
    public Cue cue(int actor, double now) {
        if (actor < 0) {
            return Cue.NONE;
        }
        Cue c = actor < cue.length ? cue[actor] : Cue.NONE;
        if (c != Cue.NONE && now >= start[actor]) {
            double a = Math.max(0, now - start[actor]);
            double len = length(actor, c);
            if (a < len) {
                return c;
            }
            Cue n = then[actor];
            if (n != Cue.NONE && a - len < n.seconds()) {
                return n; // ANIM-08: the second cue of a chain
            }
        }
        return actor == throwReady ? Cue.THROW_READY : Cue.NONE;
    }

    private double length(int actor, Cue c) {
        return span[actor] > 0 ? span[actor] : c.seconds();
    }

    /**
     * Seconds since the cue started, as the cue's own clock: a cue stretched over a longer or shorter time
     * ({@link #startSpan}) answers the age it would have at its natural length, so its frames run through it.
     */
    public double age(int actor, double now) {
        if (actor < 0 || actor >= start.length) {
            return 0;
        }
        double a = Math.max(0, now - start[actor]);
        if (then[actor] != Cue.NONE && a >= length(actor, cue[actor])) {
            return a - length(actor, cue[actor]); // ANIM-08: the second cue of a chain runs from its own start
        }
        return span[actor] > 0 ? a * cue[actor].seconds() / span[actor] : a;
    }

    /** Dive heading (rad), or NaN to keep the facing. */
    public double heading(int actor) {
        return actor < 0 || actor >= heading.length ? Double.NaN : heading[actor];
    }

    /** D-02: a pass armed with the ball this close shows the plant frame (m). */
    public static final double PLANT_REACH_M = 1.8;
    /** D-02: a header armed with the ball this close shows the crouch (m). */
    public static final double CROUCH_REACH_M = 3.5;
    /** D-02: a ball this fast (m/s), flying toward the keeper, sets him. */
    public static final double KEEPER_SET_SPEED_MPS = 7.0;
    /** D-02: the keeper sets when the ball is within this range of him (m). */
    public static final double KEEPER_SET_RANGE_M = 28.0;
    /** D-02: the ball's flight must point within this angle of the keeper (rad). */
    public static final double KEEPER_SET_CONE_RAD = Math.toRadians(20);

    /** D-02: the anticipation frame of an armed intent, view-side only (no cue ordinal: nothing is stored in replays). */
    public enum Anticipation { NONE, PLANT, CROUCH, KEEPER_SET }

    /** D-02: plant for a pass, crouch for a header, armed with the ball near; {@link Anticipation#NONE} otherwise. */
    public static Anticipation anticipation(ActionIntent armed, boolean pending, double ballDistance) {
        if (!pending) {
            return Anticipation.NONE;
        }
        if (armed == ActionIntent.PASS && ballDistance <= PLANT_REACH_M) {
            return Anticipation.PLANT;
        }
        if (armed == ActionIntent.HEADER && ballDistance <= CROUCH_REACH_M) {
            return Anticipation.CROUCH;
        }
        return Anticipation.NONE;
    }

    /**
     * D-02: whether the keeper takes his "set" stance: the ball (position and velocity, m, m/s) flies fast, close enough
     * and toward him (within {@link #KEEPER_SET_CONE_RAD} of the line to him), and he does not hold it.
     */
    public static boolean keeperSet(double kx, double ky, double bx, double by, double bvx, double bvy, boolean holding) {
        double speed = Math.sqrt(bvx * bvx + bvy * bvy);
        double dx = kx - bx;
        double dy = ky - by;
        double dist = Math.sqrt(dx * dx + dy * dy);
        if (holding || speed < KEEPER_SET_SPEED_MPS || dist > KEEPER_SET_RANGE_M || dist < 0.5) {
            return false;
        }
        return (bvx * dx + bvy * dy) / (speed * dist) >= Math.cos(KEEPER_SET_CONE_RAD);
    }

    /** Whether the wind-up is shown: a shot, clearance or cross armed with the ball at his feet. */
    public static boolean windup(ActionIntent armed, boolean pending, double ballDistance) {
        boolean kick = armed == ActionIntent.SHOT || armed == ActionIntent.CLEAR || armed == ActionIntent.CROSS;
        return pending && kick && ballDistance <= WINDUP_REACH_M;
    }
}

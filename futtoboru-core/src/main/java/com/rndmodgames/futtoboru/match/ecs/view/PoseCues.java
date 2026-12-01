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
        THROW_READY("throwin", 1, 4), CATCH("catch", 3, 8), PUNCH("punch", 3, 10), DIVE("dive", 3, 7);

        public final String anim;
        public final int frames;
        public final int fps;

        Cue(String anim, int frames, int fps) {
            this.anim = anim;
            this.frames = frames;
            this.fps = fps;
        }

        /** How long the cue plays. */
        public double seconds() {
            return fps == 0 ? 0 : (double) frames / fps;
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
    /** Kick cues start on the contact frame (the wind-up was shown before). */
    private static final int KICK_CONTACT_FRAME = 1;

    private Cue[] cue = new Cue[32];
    private double[] start = new double[32];
    private double[] heading = new double[32];
    private long lastActionTick = -1;
    private long lastLawTick = -1;
    private int throwReady = -1;

    public PoseCues() {
        Arrays.fill(cue, Cue.NONE);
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
        if (c == Cue.NONE) {
            return;
        }
        double h = Double.NaN;
        if (c == Cue.DIVE) {
            h = facing + (lateral >= 0 ? Math.PI / 2 : -Math.PI / 2);
        }
        start(r.actor, c, h, now);
    }

    /** The cue of an action (pure; see {@link #onAction}). */
    public static Cue forAction(ActionRecord r, boolean keeper, double lateral) {
        boolean wide = Math.abs(lateral) >= DIVE_LATERAL_M;
        return switch (r.outcome) {
            case ActionRecord.HEADED -> Cue.HEADER;
            case ActionRecord.THROWN -> keeper ? Cue.THROW : Cue.NONE; // a throw-in comes with its law record
            case ActionRecord.CAUGHT -> keeper ? (wide ? Cue.DIVE : Cue.CATCH) : Cue.NONE;
            case ActionRecord.PARRIED -> keeper ? (wide ? Cue.DIVE : Cue.PUNCH) : Cue.NONE;
            case ActionRecord.PUNCHED -> keeper ? Cue.PUNCH : Cue.NONE;
            case ActionRecord.KICKED -> longKick(r) ? Cue.KICK : Cue.NONE;
            default -> Cue.NONE;
        };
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

    /** Reads one law decision: a throw-in taken is thrown. */
    public void onLaw(LawRecord r, double now) {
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

    /** Starts a cue for man {@code actor} at view time {@code now}; {@code heading} NaN = keep his facing. */
    public void start(int actor, Cue c, double heading, double now) {
        if (actor < 0) {
            return;
        }
        grow(actor);
        cue[actor] = c;
        start[actor] = c == Cue.KICK ? now - (double) KICK_CONTACT_FRAME / c.fps : now;
        this.heading[actor] = heading;
    }

    private void grow(int actor) {
        if (actor >= cue.length) {
            int n = Math.max(actor + 1, cue.length * 2);
            int old = cue.length;
            cue = Arrays.copyOf(cue, n);
            Arrays.fill(cue, old, n, Cue.NONE);
            start = Arrays.copyOf(start, n);
            heading = Arrays.copyOf(heading, n);
        }
    }

    // ---- answering ------------------------------------------------------------------------------------------------

    /** The cue man {@code actor} plays at view time {@code now}: {@link Cue#NONE} when none or it has ended. */
    public Cue cue(int actor, double now) {
        if (actor < 0) {
            return Cue.NONE;
        }
        Cue c = actor < cue.length ? cue[actor] : Cue.NONE;
        if (c != Cue.NONE && age(actor, now) < c.seconds()) {
            return c;
        }
        return actor == throwReady ? Cue.THROW_READY : Cue.NONE;
    }

    /** Seconds since the cue started. */
    public double age(int actor, double now) {
        return actor < 0 || actor >= start.length ? 0 : Math.max(0, now - start[actor]);
    }

    /** Dive heading (rad), or NaN to keep the facing. */
    public double heading(int actor) {
        return actor < 0 || actor >= heading.length ? Double.NaN : heading[actor];
    }

    /** Whether the wind-up is shown: a shot, clearance or cross armed with the ball at his feet. */
    public static boolean windup(ActionIntent armed, boolean pending, double ballDistance) {
        boolean kick = armed == ActionIntent.SHOT || armed == ActionIntent.CLEAR || armed == ActionIntent.CROSS;
        return pending && kick && ballDistance <= WINDUP_REACH_M;
    }
}

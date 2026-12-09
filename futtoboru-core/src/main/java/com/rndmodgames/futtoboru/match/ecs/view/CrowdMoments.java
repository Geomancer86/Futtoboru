package com.rndmodgames.futtoboru.match.ecs.view;

/**
 * CROWD-MOMENTS (docs/design/MATCH_CROWD_POLISH.md §3, §6.4-6.5; MATCH_ENGINE_ECS.md §4.3): where a spectator stands
 * during the three big moments of a match, as pure maths over the view's state (headless, no random source, no match
 * state). Each figure's choices (does he throw his hat, does he leave early, does he run on) come from a hash of the
 * match's crowd seed and the figure's index, so the same match always draws the same crowd.
 *
 * <ul>
 * <li><b>Celebration:</b> the scoring side's supporters near the goal surge to the ropes; some throw caps and hats,
 * on a big goal or a cup win a few sticks and umbrellas, and in the stands handkerchiefs are waved aloft (on at
 * medium quality and above, the {@code crowd.toss} knob; each kind gated by the era table).</li>
 * <li><b>Dejection:</b> when a side is behind in the last minutes, its supporters slump, and about
 * {@link #LEAVE_SHARE} of them drift away before the whistle.</li>
 * <li><b>Cup climax:</b> at the final whistle of a cup final or semi-final with a winner, the winning side's crowd
 * walks onto the pitch (cosmetic: the match is over).</li>
 * </ul>
 * All numbers are placeholders (D30), tuned by eye.
 */
public final class CrowdMoments {

    /** The crowd's stands as {@link CrowdPass} places them. */
    public static final int FAR = 0;
    public static final int NEAR = 1;
    public static final int END = 2;

    /** How far a celebrating figure surges toward the pitch at the loudest cheer, metres. */
    static final double SURGE_M = 1.2;
    /** A surging figure stops this far short of the rope (touchline or goal line), metres. */
    static final double ROPE_GAP_M = 0.25;
    /** Share of celebrating figures that throw something. */
    static final double TOSS_SHARE = 0.08;
    /** What a figure throws (C-09). Nothing printed is thrown (anachronistic, producer decision). */
    public static final int TOSS_NONE = 0, TOSS_HAT = 1, TOSS_STICK = 2, TOSS_UMBRELLA = 3, TOSS_HANDKERCHIEF = 4;
    /** Of the throwers on a big goal, the shares (cumulative bands) of sticks and umbrellas. placeholder (D30) */
    static final double STICK_BAND = 0.12, UMBRELLA_BAND = 0.20;
    /** Of the throwers in a stand (not the open end), the upper band that waves a handkerchief. placeholder (D30) */
    static final double HANDKERCHIEF_BAND = 0.40;
    /** Launch speed of a toss (m/s): about 1.8 m high, 1.2 s in the air. */
    static final double TOSS_SPEED = 6.0;
    static final double GRAVITY = 9.8;
    /** Tosses start within this many seconds of the goal. */
    static final double TOSS_SPREAD_S = 1.5;
    /** The last share of the match in which a side behind starts to slump and leave (the last ~10 minutes of 90). */
    public static final double LATE = 80.0 / 90.0;
    /** Share of the losing side's figures that drift away (decision 6.4). */
    public static final double LEAVE_SHARE = 0.15;
    /** A leaving figure walks this far away from the pitch before he is gone, metres. */
    static final double LEAVE_M = 3.0;
    /** Walking pace of a leaver, metres per minute of match. */
    static final double LEAVE_PACE_M_PER_MIN = 3.0;
    /** After the whistle the last leavers walk on at this pace (view clock), metres per second. */
    static final double LEAVE_AFTER_WHISTLE_M_PER_S = 0.5;
    /** VIEW-DARKSTOP: share of the whole crowd that drifts away after a stop for bad light; their pace after the whistle. */
    public static final double STOP_LEAVE_SHARE = 0.7;
    static final double STOP_LEAVE_M_PER_S = 1.0;
    /** Share of the winning side's figures that run on at a cup climax. */
    public static final double INVADE_SHARE = 0.6;
    /** Invaders set off within this many seconds of the whistle. */
    static final double INVADE_SPREAD_S = 4.0;
    /** Walking pace onto the pitch, m/s. */
    static final double INVADE_SPEED = 1.6;
    /** Invaders stop this far inside the touchlines and goal lines, metres. */
    static final double INVADE_MARGIN_M = 2.0;
    /** Match minutes in a full match (progress share to minutes). */
    static final double MATCH_MINUTES = 90.0;

    private CrowdMoments() {
    }

    /** What a figure does this frame: where he stands, whether he is drawn, whether he cheers, slumps or tosses. */
    public static final class Pose {
        public double x;
        public double y;
        /** Gone home (not drawn). */
        public boolean gone;
        /** Forced to cheer (a cup-climax invader, a celebrating supporter). */
        public boolean cheer;
        /** Slumped (behind late on): no animation, sits a pixel lower. */
        public boolean slump;
        /** Walking home: metres walked so far (0 when not leaving); {@link #gone} once past {@link #LEAVE_M}. */
        public double walked;
        /** A hat, stick, umbrella or handkerchief in the air above him: height (metres) and offset along the pitch; NaN when none. */
        public double tossZ = Double.NaN;
        public double tossX;
        /** What is in the air ({@code TOSS_*}) and how long it has flown, seconds (its turn). */
        public int tossKind;
        public double tossAge;

        boolean moved;

        void reset(double x0, double y0) {
            x = x0;
            y = y0;
            gone = false;
            cheer = false;
            slump = false;
            tossZ = Double.NaN;
            tossX = 0;
            tossKind = TOSS_NONE;
            tossAge = 0;
            walked = 0;
            moved = false;
        }

        /** Whether the figure stands somewhere else than his place. */
        public boolean moved() {
            return moved;
        }
    }

    /** The match state the moments read (copied from {@link ViewFrame} each frame). */
    public static final class State {
        /** Seed of the crowd (fixed per match). */
        public long seed;
        public double halfLength;
        public double halfWidth;
        public boolean neutral;
        /** Things thrown at a goal (the quality's {@code crowd.toss} knob). */
        public boolean toss;
        /**
         * Era gates of each kind, 0..1 (AtmosphereEra: goal-toss-hats, -sticks, -handkerchiefs); 0 = not of the day.
         * Umbrellas follow the sticks row. A scene or test that wires no era throws hats only.
         */
        public double hatShare = 1, stickShare, handkerchiefShare;
        /** A big goal or a cup win: sticks and umbrellas fly too. */
        public boolean bigGoal;
        /** Seconds since the last goal (view clock); NaN when none. */
        public double goalAge = Double.NaN;
        public boolean goalForHome;
        /** Share of the match played 0..1, the period (1, 2) and the score. */
        public double progress;
        public int period = 1;
        public int homeGoals;
        public int awayGoals;
        public boolean fullTime;
        /** VIEW-DARKSTOP: the match was stopped for bad light; after the whistle the crowd drifts away. */
        public boolean darkStop;
        /** Seconds since the final whistle (view clock); NaN before it. */
        public double sinceWhistle = Double.NaN;
        /** A cup final or semi-final. */
        public boolean cupClimax;
    }

    /**
     * Places figure {@code index} of stand {@code stand} (place {@code x0, y0}) for the moment.
     *
     * @param cheer how hard the goal's cheer reaches him (GoalMoment.cheer, 0..1; 0 when none)
     */
    public static void pose(State s, int stand, int index, double x0, double y0, double cheer, Pose out) {
        out.reset(x0, y0);
        boolean home = CrowdLayout.homeShareAt(x0, s.halfLength, s.neutral) >= 0.5;
        // cup climax: the winners run on at the whistle
        int lead = s.homeGoals - s.awayGoals;
        if (s.cupClimax && s.fullTime && lead != 0 && home == (lead > 0) && !Double.isNaN(s.sinceWhistle)
                && unit(s.seed, stand, index, 3) < INVADE_SHARE) {
            double t = s.sinceWhistle - unit(s.seed, stand, index, 4) * INVADE_SPREAD_S;
            out.cheer = true;
            if (t > 0) {
                double tx = (unit(s.seed, stand, index, 5) * 2 - 1) * (s.halfLength - INVADE_MARGIN_M);
                double ty = (unit(s.seed, stand, index, 6) * 2 - 1) * (s.halfWidth - INVADE_MARGIN_M);
                double dx = tx - x0;
                double dy = ty - y0;
                double d = Math.hypot(dx, dy);
                double k = d <= 1e-9 ? 1 : Math.min(1, t * INVADE_SPEED / d);
                out.x = x0 + dx * k;
                out.y = y0 + dy * k;
                out.moved = true;
            }
            return;
        }
        // VIEW-DARKSTOP: stopped for bad light, most of the crowd walks home after the whistle
        if (s.darkStop && s.fullTime && !Double.isNaN(s.sinceWhistle)
                && unit(s.seed, stand, index, 12) < STOP_LEAVE_SHARE) {
            double walked = (s.sinceWhistle - unit(s.seed, stand, index, 13) * INVADE_SPREAD_S) * STOP_LEAVE_M_PER_S;
            if (walked > 0) {
                out.walked = walked;
                if (walked >= LEAVE_M) {
                    out.gone = true;
                    return;
                }
                away(stand, x0, walked, out);
                out.moved = true;
            }
            return;
        }
        // dejection: behind late on (and after the whistle)
        boolean losing = home ? lead < 0 : lead > 0;
        if (losing && (s.fullTime || (s.period >= 2 && s.progress >= LATE))) {
            out.slump = true;
            if (unit(s.seed, stand, index, 1) < LEAVE_SHARE) {
                double leaveAt = LATE + unit(s.seed, stand, index, 2) * (1 - LATE);
                double walked = (Math.min(1, s.progress) - leaveAt) * MATCH_MINUTES * LEAVE_PACE_M_PER_MIN;
                if (s.fullTime && !Double.isNaN(s.sinceWhistle)) {
                    walked += s.sinceWhistle * LEAVE_AFTER_WHISTLE_M_PER_S;
                }
                if (walked > 0) {
                    out.walked = walked;
                    if (walked >= LEAVE_M) {
                        out.gone = true;
                        return;
                    }
                    away(stand, x0, walked, out);
                    out.moved = true;
                }
            }
            return;
        }
        // celebration: the scorer's supporters near the goal
        if (cheer > 0 && !Double.isNaN(s.goalAge) && home == s.goalForHome) {
            out.cheer = true;
            toward(s, stand, x0, y0, SURGE_M * cheer, out);
            out.moved = true;
            if (s.toss && unit(s.seed, stand, index, 7) < TOSS_SHARE) {
                int kind = tossKind(s, stand, unit(s.seed, stand, index, 10), unit(s.seed, stand, index, 11));
                double t = s.goalAge - unit(s.seed, stand, index, 8) * TOSS_SPREAD_S;
                // a handkerchief is waved and floats: half the pace, so it hangs longer
                double speed = kind == TOSS_HANDKERCHIEF ? TOSS_SPEED * 0.5 : TOSS_SPEED;
                double z = speed * t - 0.5 * GRAVITY * (kind == TOSS_HANDKERCHIEF ? 0.25 : 1) * t * t;
                if (kind != TOSS_NONE && t > 0 && z > 0) {
                    out.tossZ = 1.7 + z;
                    out.tossX = (unit(s.seed, stand, index, 9) - 0.5) * 1.2 * t;
                    out.tossKind = kind;
                    out.tossAge = t;
                }
            }
        }
    }

    /**
     * What a thrower throws (C-09): on a big goal a few sticks and umbrellas, in the stands (not the open end) some
     * handkerchiefs, otherwise a cap or hat; a kind the era does not allow (share 0 or the figure's draw above it) is
     * not thrown, and the figure throws a hat instead when that is allowed.
     *
     * @param pick the figure's draw for the kind, 0..1
     * @param gate the figure's draw against the era share, 0..1
     */
    static int tossKind(State s, int stand, double pick, double gate) {
        int kind = TOSS_HAT;
        if (s.bigGoal && pick < STICK_BAND) {
            kind = TOSS_STICK;
        } else if (s.bigGoal && pick < UMBRELLA_BAND) {
            kind = TOSS_UMBRELLA;
        } else if (stand != END && pick >= HANDKERCHIEF_BAND && pick < HANDKERCHIEF_BAND + 0.15) {
            kind = TOSS_HANDKERCHIEF;
        }
        double share = kind == TOSS_STICK || kind == TOSS_UMBRELLA ? s.stickShare
                : kind == TOSS_HANDKERCHIEF ? s.handkerchiefShare : s.hatShare;
        if (gate < share) {
            return kind;
        }
        return kind != TOSS_HAT && gate < s.hatShare ? TOSS_HAT : TOSS_NONE;
    }

    /** Moves a figure toward the rope by {@code metres}, stopping {@link #ROPE_GAP_M} short of it. */
    private static void toward(State s, int stand, double x0, double y0, double metres, Pose out) {
        switch (stand) {
        case FAR:
            out.y = Math.max(s.halfWidth + ROPE_GAP_M, y0 - metres);
            break;
        case NEAR:
            out.y = Math.min(-s.halfWidth - ROPE_GAP_M, y0 + metres);
            break;
        default:
            out.x = x0 > 0 ? Math.max(s.halfLength + ROPE_GAP_M, x0 - metres)
                    : Math.min(-s.halfLength - ROPE_GAP_M, x0 + metres);
            break;
        }
        if (stand == FAR && out.y > y0) {
            out.y = y0;
        } else if (stand == NEAR && out.y < y0) {
            out.y = y0;
        } else if (stand == END && Math.abs(out.x) > Math.abs(x0)) {
            out.x = x0;
        }
    }

    /** Moves a figure away from the pitch by {@code metres}. */
    static void away(int stand, double x0, double metres, Pose out) {
        switch (stand) {
        case FAR:
            out.y += metres;
            break;
        case NEAR:
            out.y -= metres;
            break;
        default:
            out.x += x0 > 0 ? metres : -metres;
            break;
        }
    }

    /**
     * D31 latch: a figure who started for home keeps walking at {@link #LEAVE_AFTER_WHISTLE_M_PER_S} however the score
     * goes next, and once gone stays gone. {@code walkedBefore} metres at view time {@code since} seconds ago.
     */
    public static void keepLeaving(int stand, double x0, double y0, double walkedBefore, double since, Pose out) {
        out.reset(x0, y0);
        double walked = walkedBefore + Math.max(0, since) * LEAVE_AFTER_WHISTLE_M_PER_S;
        out.walked = walked;
        out.slump = true;
        if (walked >= LEAVE_M) {
            out.gone = true;
            return;
        }
        away(stand, x0, walked, out);
        out.moved = true;
    }

    /** A per-figure number 0..1 from the crowd seed (SplitMix64 of seed, stand, index and a salt). */
    static double unit(long seed, int stand, int index, int salt) {
        long z = seed + 0x9E3779B97F4A7C15L * (1 + index + ((long) stand << 24) + ((long) salt << 32));
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z = z ^ (z >>> 31);
        return (z >>> 11) * 0x1.0p-53;
    }

    /**
     * Whether a cup tie is a big one for the climax: a cup match ({@code round} set) in the final or the semi-final
     * of its edition ({@code lastRound} its last round); with the last round unknown, a tie at a neutral ground (the
     * 1888-89 semi-finals and final).
     */
    public static boolean bigCupTie(Integer round, int lastRound, boolean neutral) {
        if (round == null) {
            return false;
        }
        if (lastRound <= 0) {
            return neutral;
        }
        String name = com.rndmodgames.futtoboru.engine.cup.NeutralVenues.roundName(round, lastRound);
        return "final".equals(name) || "semi-final".equals(name);
    }
}

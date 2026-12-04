package com.rndmodgames.futtoboru.match.ecs.ai.brain;

import java.util.Arrays;
import java.util.List;

/**
 * One brain profile of {@code gamedata/core/engine/brains.json} (B-06H S1-07, MATCH_AI_HYBRID 4): who it serves (slot
 * lines and club style) and the numbers it gives its men: role holds, exit hysteresis, stickiness on the ball, the
 * dribble hold, utility multipliers on today's style factors, allowed plans (stage 3) and duties. Immutable. A number
 * the file leaves out is {@code NaN} here and falls back to the engine's {@code AiParams} default when the AI resolves
 * the profile.
 */
public final class BrainProfile {

    /** Utility multiplier keys, in this order in {@link #utility}. */
    public static final List<String> UTILITY = List.of("pass", "dribble", "shot", "cross", "clear", "loft");
    public static final int U_PASS = 0, U_DRIBBLE = 1, U_SHOT = 2, U_CROSS = 3, U_CLEAR = 4, U_LOFT = 5;
    /** Hysteresis keys, in this order in {@link #hysteresis}. */
    public static final List<String> HYSTERESIS = List.of("onBallLeaveS", "firstLeaveS", "markLeaveM", "markSwitchM");
    public static final int H_ON_BALL = 0, H_FIRST = 1, H_MARK_LEAVE = 2, H_MARK_SWITCH = 3;
    /** The GOAP plans a profile may allow (stage 3). */
    public static final List<String> PLANS = List.of("receive-turn-pass", "one-two", "channel-run-cross",
            "carry-cutback");

    public final String id;
    /** Slot lines served, by {@code Position.Line} ordinal. */
    public final boolean[] lines;
    /** {@code TeamStyle} ordinal served, -1 for any style (or, TAC-03, a passing game: {@link #styleKey}). */
    public final int style;
    /** TAC-03: the style key served ("dribbling", "combination" or a passing game id), null for any. */
    public final String styleKey;
    /** Minimum hold of each role, s, by {@link Role} ordinal; NaN = engine default. */
    final double[] holdS;
    /** By the H_ indices; NaN = engine default. */
    final double[] hysteresis;
    /** Bonus for the current on-ball choice and the dribble hold, s; NaN = engine default. */
    public final double stick, dribbleHoldS;
    /** By the U_ indices; 1 when left out. */
    final double[] utility;
    public final List<String> plans;
    public final double trackBack;

    BrainProfile(String id, boolean[] lines, int style, double[] holdS, double[] hysteresis, double stick,
            double dribbleHoldS, double[] utility, List<String> plans, double trackBack) {
        this(id, lines, style, style == 0 ? "dribbling" : style == 1 ? "combination" : null, holdS, hysteresis, stick,
                dribbleHoldS, utility, plans, trackBack);
    }

    BrainProfile(String id, boolean[] lines, int style, String styleKey, double[] holdS, double[] hysteresis,
            double stick, double dribbleHoldS, double[] utility, List<String> plans, double trackBack) {
        this.id = id;
        this.lines = lines.clone();
        this.style = style;
        this.styleKey = styleKey;
        this.holdS = holdS.clone();
        this.hysteresis = hysteresis.clone();
        this.stick = stick;
        this.dribbleHoldS = dribbleHoldS;
        this.utility = utility.clone();
        this.plans = List.copyOf(plans);
        this.trackBack = trackBack;
    }

    /** A profile that sets nothing (every number from the engine defaults), for every line and style. */
    static BrainProfile empty(String id) {
        double[] nan = new double[Role.values().length];
        Arrays.fill(nan, Double.NaN);
        double[] hy = new double[HYSTERESIS.size()];
        Arrays.fill(hy, Double.NaN);
        double[] u = new double[UTILITY.size()];
        Arrays.fill(u, 1);
        boolean[] all = new boolean[4];
        Arrays.fill(all, true);
        return new BrainProfile(id, all, -1, nan, hy, Double.NaN, Double.NaN, u, List.of(), 0);
    }

    /** The hold of role {@code role}, s, or {@code fallback} when the profile leaves it out. */
    public double holdS(int role, double fallback) {
        return Double.isNaN(holdS[role]) ? fallback : holdS[role];
    }

    /** Hysteresis value {@code k} (H_ index), or {@code fallback}. */
    public double hysteresis(int k, double fallback) {
        return Double.isNaN(hysteresis[k]) ? fallback : hysteresis[k];
    }

    public double stick(double fallback) {
        return Double.isNaN(stick) ? fallback : stick;
    }

    public double dribbleHoldS(double fallback) {
        return Double.isNaN(dribbleHoldS) ? fallback : dribbleHoldS;
    }

    /** Utility multiplier {@code k} (U_ index). */
    public double utility(int k) {
        return utility[k];
    }
}

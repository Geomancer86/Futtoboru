package com.rndmodgames.futtoboru.match.ecs.ai;

import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainProfile;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.Role;

/**
 * A brain profile (B-06H S1-07) resolved at this match's tick rate, with the engine's {@link AiParams} for every number
 * the profile leaves out. With {@link AiParams#roleHolds} off every hold, lead, stick and dribble hold is 0, which
 * plays the pre-B-06H cascade. Immutable, built once per match by {@link AiContext}.
 */
final class BrainTuning {

    /** Minimum hold of each role, ticks, by {@link Role} ordinal. */
    final long[] holdTicks = new long[Role.values().length];
    /** Incumbent lead in the time-to-ball ranking (leave margin minus enter margin), s. */
    final double onBallLead, firstLead;
    final double markLeaveM, markSwitchM;
    final double stick;
    final long dribbleHoldTicks;
    /** Utility multipliers on today's weights. */
    final double uPass, uDribble, uShot, uCross, uClear, uLoft;

    /** @param bp the profile, null for the engine defaults */
    BrainTuning(BrainProfile bp, AiParams p, double tickHz) {
        BrainProfile f = bp;
        boolean on = p.roleHolds;
        for (int r = 0; r < holdTicks.length; r++) {
            holdTicks[r] = on ? Math.round((f != null ? f.holdS(r, p.roleHoldS[r]) : p.roleHoldS[r]) * tickHz) : 0;
        }
        double onLeave = f != null ? f.hysteresis(BrainProfile.H_ON_BALL, p.onBallLeaveS) : p.onBallLeaveS;
        double firstLeave = f != null ? f.hysteresis(BrainProfile.H_FIRST, p.firstLeaveS) : p.firstLeaveS;
        onBallLead = on ? Math.max(0, onLeave - p.rankMarginS) : 0;
        firstLead = on ? Math.max(0, firstLeave - p.rankMarginS) : 0;
        markLeaveM = f != null ? f.hysteresis(BrainProfile.H_MARK_LEAVE, p.markLeaveM) : p.markLeaveM;
        markSwitchM = f != null ? f.hysteresis(BrainProfile.H_MARK_SWITCH, p.markSwitchM) : p.markSwitchM;
        stick = on ? (f != null ? f.stick(p.stick) : p.stick) : 0;
        dribbleHoldTicks = on ? Math.round((f != null ? f.dribbleHoldS(p.dribbleHoldS) : p.dribbleHoldS) * tickHz) : 0;
        uPass = f != null ? f.utility(BrainProfile.U_PASS) : 1;
        uDribble = f != null ? f.utility(BrainProfile.U_DRIBBLE) : 1;
        uShot = f != null ? f.utility(BrainProfile.U_SHOT) : 1;
        uCross = f != null ? f.utility(BrainProfile.U_CROSS) : 1;
        uClear = f != null ? f.utility(BrainProfile.U_CLEAR) : 1;
        uLoft = f != null ? f.utility(BrainProfile.U_LOFT) : 1;
    }
}

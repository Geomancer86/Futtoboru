package com.rndmodgames.futtoboru.match.ecs.ai;

import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * TAC66-08 (TACTICS_MODERN section 1, D84 Q-5): the catalogue's "when ahead" row ({@code leadPlay}) as the ECS engine
 * plays it. Its knobs ({@link TacticKnobs.Knob#KEEP_BALL}, {@link TacticKnobs.Knob#RESTART_DELAY_S}) act only while the
 * side leads on the score (condition {@code ahead}); a side level or behind plays normally, and the default tactic
 * never reads a number here, so it plays and hashes bit for bit as before. The knob values are mixed into the state hash
 * with the tactic ({@link TacticKnobs#hashInto}).
 *
 * <ul>
 *   <li>Keeping the ball ({@code OnBallRole}): with the lead the man on the ball shoots less, weighs a pass by how safe
 *       it is more than by how far forward it goes, and plays fewer long and through balls.</li>
 *   <li>Slower dead balls ({@code LawsSystem}): the side's own restarts wait {@code keepBall} x
 *       {@code LawsParams.keepBallDelaySeconds} plus {@code restartDelayS} seconds more; the referee adds part of it
 *       back (from 1898) and cautions where the era takes names.</li>
 * </ul>
 * Numbers are placeholders (D30).
 */
public final class LeadPlay {

    /** placeholder (D30): share of a shot's weight a side ahead gives up per unit of {@code keepBall}. */
    public static final double SHOT_CUT = 0.35;
    /** placeholder (D30): how far a pass's progress weight is pulled toward 1 (safe square or back balls count). */
    public static final double PROGRESS_FLATTEN = 0.5;
    /** placeholder (D30): weight a pass loses by the chance it is cut out (1 - its lane), per unit of keepBall. */
    public static final double LANE_CARE = 0.5;
    /** placeholder (D30): share of a long or through ball's weight given up per unit of keepBall. */
    public static final double RISK_CUT = 0.4;

    private LeadPlay() {
    }

    /** True while {@code team} leads on the score. */
    public static boolean ahead(PlayStateComponent play, Team team) {
        if (play == null || team == null) {
            return false;
        }
        Team other = team == Team.HOME ? Team.AWAY : Team.HOME;
        return play.goals(team) > play.goals(other);
    }

    /** The {@code keepBall} knob in force for {@code team} now: its tactic's value while it leads, else 0. */
    public static double keepBall(TacticKnobs tk, PlayStateComponent play, Team team) {
        if (tk == null || tk.neutral() || !ahead(play, team)) {
            return 0;
        }
        return Math.max(0, tk.value(TacticKnobs.Knob.KEEP_BALL));
    }

    /** The {@code restartDelayS} knob in force for {@code team} now (s): its tactic's value while it leads, else 0. */
    public static double restartDelayS(TacticKnobs tk, PlayStateComponent play, Team team) {
        if (tk == null || tk.neutral() || !ahead(play, team)) {
            return 0;
        }
        return Math.max(0, tk.value(TacticKnobs.Knob.RESTART_DELAY_S));
    }
}

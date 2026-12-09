package com.rndmodgames.futtoboru.match.ecs.ai.brain;

import com.badlogic.gdx.utils.JsonValue;

/**
 * TAC65-06: how a catenaccio side's libero and stoppers play, from the {@code markingSweeper} block of
 * {@code gamedata/core/engine/brains.json} (its duties table is a {@link MarkingDuties}). Placeholder (D30). Immutable.
 *
 * @param behindM           the libero stands this far (metres) goal-side of his deepest team-mate in the back line
 * @param ballPull          share of the way across he slides toward the deepest opposing man, or to the spot ahead
 *                          of a man running at goal (0 holds the middle)
 * @param goalSideM         he stays at least this far goal-side of the deepest opposing outfielder
 * @param stopperRadiusGain a stopper follows his man this many times the usual duty radius
 * @param stopperWeight     a stopper's mark weight against his anchor (0..1; the usual duty weight is AiParams')
 * @param blockDropM        the bolt sits deep: the side's backs and halves drop this far (metres) when defending
 * @param stopperGoalSideM  a stopper stands this far goal-side of his man (the usual marker: AiParams' markGoalSideM)
 * @param stopperLeadShare  a stopper goes with his man's run: to where the man will be in this share of a through
 *                          ball's lead time (0: where he is)
 */
public record SweeperKnobs(double behindM, double ballPull, double goalSideM, double stopperRadiusGain,
        double stopperWeight, double blockDropM, double stopperGoalSideM, double stopperLeadShare) {

    /** The engine's values when the file has no block. */
    public static final SweeperKnobs DEFAULT = new SweeperKnobs(4, 0.8, 4, 2.0, 1.0, 6, 3.5, 0.6);

    public SweeperKnobs {
        if (!(behindM >= 0 && behindM <= 30 && ballPull >= 0 && ballPull <= 1 && goalSideM >= 0 && goalSideM <= 20
                && stopperRadiusGain >= 0.5 && stopperRadiusGain <= 4 && stopperWeight >= 0 && stopperWeight <= 1
                && blockDropM >= 0 && blockDropM <= 20 && stopperGoalSideM >= 0 && stopperGoalSideM <= 10
                && stopperLeadShare >= 0 && stopperLeadShare <= 2)) {
            throw new IllegalArgumentException("brains.json: markingSweeper knob out of range");
        }
    }

    /** Parses the knobs of a {@code markingSweeper} block; null gives {@link #DEFAULT}. */
    static SweeperKnobs parse(JsonValue m) {
        if (m == null) {
            return DEFAULT;
        }
        return new SweeperKnobs(m.getDouble("sweeperBehindM", DEFAULT.behindM),
                m.getDouble("sweeperBallPull", DEFAULT.ballPull), m.getDouble("sweeperGoalSideM", DEFAULT.goalSideM),
                m.getDouble("stopperRadiusGain", DEFAULT.stopperRadiusGain),
                m.getDouble("stopperWeight", DEFAULT.stopperWeight), m.getDouble("blockDropM", DEFAULT.blockDropM),
                m.getDouble("stopperGoalSideM", DEFAULT.stopperGoalSideM),
                m.getDouble("stopperLeadShare", DEFAULT.stopperLeadShare));
    }
}

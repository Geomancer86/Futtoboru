package com.rndmodgames.futtoboru.match.ecs.ai.brain;

import com.badlogic.gdx.utils.JsonValue;

/**
 * TAC65-06: how a catenaccio side's libero and stoppers play, from the {@code markingSweeper} block of
 * {@code gamedata/core/engine/brains.json} (its duties table is a {@link MarkingDuties}). Placeholder (D30). Immutable.
 * TAC66-23: the libero also claims the ball in the space behind his line and steps into midfield with it when free.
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
 * @param claimS            TAC66-23: seconds of head start the libero has in his side's race for a ball the other
 *                          side played (or a loose one) in the space behind his back line: he takes it, the markers
 *                          stay on their men (0: he races like anyone)
 * @param claimLeadS        TAC66-23: the ball counts as behind the line when it will be there in this many seconds
 *                          at its present speed (a through ball on its way)
 * @param carryFrom         TAC66-23: season start years (ascending) from which a row of {@code carryFreeM} holds
 * @param carryFreeM        TAC66-23: the libero steps into midfield with the ball only with no opponent within this
 *                          many metres (as he sees them); before the first row's season he never does
 * @param carryUtility      TAC66-23: the worth of that carry against his pass and clear options when he is free
 * @param carryToM          TAC66-23: he carries up to this many metres past halfway; beyond it he plays as anyone
 * @param markFrom          TAC66-24: season start years (ascending) from which a row of {@code markStrength} holds
 * @param markStrength      TAC66-24: how wholly a marker (a MARK slot: stopper, the bolt's and the libero line's
 *                          markers) plays man for man: above 0 he follows his man anywhere in his own half (no
 *                          leash to his zone), sits at least this share of the way from his spot onto his man whatever
 *                          his marking and tighter by it, helps a team-mate only near his man, never runs back to his
 *                          place, and a marker the table left without a man takes the nearest free attacker; 0
 *                          (before the first row) the TAC65-06 stopper
 */
public record SweeperKnobs(double behindM, double ballPull, double goalSideM, double stopperRadiusGain,
        double stopperWeight, double blockDropM, double stopperGoalSideM, double stopperLeadShare, double claimS,
        double claimLeadS, int[] carryFrom, double[] carryFreeM, double carryUtility, double carryToM, int[] markFrom,
        double[] markStrength) {

    /** The engine's values when the file has no block (no claim, no carry: the TAC65-06 libero). */
    public static final SweeperKnobs DEFAULT = new SweeperKnobs(4, 0.8, 4, 2.0, 1.0, 6, 3.5, 0.6, 0, 0.5,
            new int[0], new double[0], 0, 0, new int[0], new double[0]);

    public SweeperKnobs {
        if (!(behindM >= 0 && behindM <= 30 && ballPull >= 0 && ballPull <= 1 && goalSideM >= 0 && goalSideM <= 20
                && stopperRadiusGain >= 0.5 && stopperRadiusGain <= 4 && stopperWeight >= 0 && stopperWeight <= 1
                && blockDropM >= 0 && blockDropM <= 20 && stopperGoalSideM >= 0 && stopperGoalSideM <= 10
                && stopperLeadShare >= 0 && stopperLeadShare <= 2 && claimS >= 0 && claimS <= 2 && claimLeadS >= 0
                && claimLeadS <= 3 && carryUtility >= 0 && carryUtility <= 3 && carryToM >= -30 && carryToM <= 40
                && carryFrom.length == carryFreeM.length && markFrom.length == markStrength.length)) {
            throw new IllegalArgumentException("brains.json: markingSweeper knob out of range");
        }
        for (int k = 0; k < carryFrom.length; k++) {
            if (carryFreeM[k] < 0 || carryFreeM[k] > 40 || k > 0 && carryFrom[k] <= carryFrom[k - 1]) {
                throw new IllegalArgumentException("brains.json: markingSweeper.sweeperCarry rows out of order or range");
            }
        }
        for (int k = 0; k < markFrom.length; k++) {
            if (!(markStrength[k] >= 0 && markStrength[k] <= 1) || k > 0 && markFrom[k] <= markFrom[k - 1]) {
                throw new IllegalArgumentException("brains.json: markingSweeper.manMarking rows out of order or range");
            }
        }
    }

    /**
     * TAC66-24: how wholly a marker plays man for man in the season starting {@code seasonStartYear} (0..1): the last
     * row from on or before it; 0 (the TAC65-06 stopper) before the first row.
     */
    public double markStrength(int seasonStartYear) {
        double m = 0;
        for (int k = 0; k < markFrom.length && markFrom[k] <= seasonStartYear; k++) {
            m = markStrength[k];
        }
        return m;
    }

    /**
     * TAC66-23: the free radius (metres) the libero needs to step into midfield with the ball in the season starting
     * {@code seasonStartYear}: the last row from on or before it; 0 (never) before the first row.
     */
    public double carryFreeM(int seasonStartYear) {
        double m = 0;
        for (int k = 0; k < carryFrom.length && carryFrom[k] <= seasonStartYear; k++) {
            m = carryFreeM[k];
        }
        return m;
    }

    /** Parses the knobs of a {@code markingSweeper} block; null gives {@link #DEFAULT}. */
    static SweeperKnobs parse(JsonValue m) {
        if (m == null) {
            return DEFAULT;
        }
        JsonValue rows = m.get("sweeperCarry");
        int n = rows == null ? 0 : rows.size;
        int[] from = new int[n];
        double[] free = new double[n];
        int k = 0;
        for (JsonValue r = rows == null ? null : rows.child; r != null; r = r.next, k++) {
            from[k] = r.getInt("from");
            free[k] = r.getDouble("freeM");
        }
        JsonValue marks = m.get("manMarking");
        int nm = marks == null ? 0 : marks.size;
        int[] markFrom = new int[nm];
        double[] strength = new double[nm];
        k = 0;
        for (JsonValue r = marks == null ? null : marks.child; r != null; r = r.next, k++) {
            markFrom[k] = r.getInt("from");
            strength[k] = r.getDouble("strength");
        }
        return new SweeperKnobs(m.getDouble("sweeperBehindM", DEFAULT.behindM),
                m.getDouble("sweeperBallPull", DEFAULT.ballPull), m.getDouble("sweeperGoalSideM", DEFAULT.goalSideM),
                m.getDouble("stopperRadiusGain", DEFAULT.stopperRadiusGain),
                m.getDouble("stopperWeight", DEFAULT.stopperWeight), m.getDouble("blockDropM", DEFAULT.blockDropM),
                m.getDouble("stopperGoalSideM", DEFAULT.stopperGoalSideM),
                m.getDouble("stopperLeadShare", DEFAULT.stopperLeadShare),
                m.getDouble("sweeperClaimS", DEFAULT.claimS), m.getDouble("sweeperClaimLeadS", DEFAULT.claimLeadS),
                from, free, m.getDouble("sweeperCarryUtility", DEFAULT.carryUtility),
                m.getDouble("sweeperCarryToM", DEFAULT.carryToM), markFrom, strength);
    }
}

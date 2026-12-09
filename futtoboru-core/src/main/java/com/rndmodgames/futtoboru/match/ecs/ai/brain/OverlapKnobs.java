package com.rndmodgames.futtoboru.match.ecs.ai.brain;

import com.badlogic.gdx.utils.JsonValue;

/**
 * TAC66-25 (D86): the overlapping full back as a movement pattern ({@code overlap} block of brains.json, placeholder
 * D30). When a team-mate on his flank has the ball at his feet in the other half, a full back with the OVERLAP duty
 * runs past him on the outside and a holding man drops into the space he left; the man on the ball looks for the run.
 *
 * @param from      season start years (ascending) from which a row of {@code strength} holds
 * @param strength  how fully the side plays the pattern (0..1): it scales how far past the carrier he runs and the
 *                  carrier's eye for him; 0 (before the first row) no pattern, the OVERLAP duty's spot only
 * @param aheadM    metres past the carrier (as he sees the onside line) the overlapper runs to, at strength 1
 * @param outsideM  metres outside the carrier (toward the touchline) he runs, short of the line
 * @param wideM     the carrier must be at least this many metres from the middle (on the full back's flank)
 * @param passGain  the carrier's pass utility to the overlapper is multiplied by 1 + passGain x strength
 * @param coverDropM metres behind his back line's mean depth the holding man drops into the full back's space
 */
public record OverlapKnobs(int[] from, double[] strength, double aheadM, double outsideM, double wideM, double passGain,
        double coverDropM) {

    /** No block: no pattern (the OVERLAP duty plays its TAC65-05 spot only). */
    public static final OverlapKnobs DEFAULT = new OverlapKnobs(new int[0], new double[0], 8, 5, 10, 0.25, 2);

    public OverlapKnobs {
        if (!(from.length == strength.length && aheadM >= 0 && aheadM <= 30 && outsideM >= 0 && outsideM <= 20
                && wideM >= 0 && wideM <= 30 && passGain >= 0 && passGain <= 3 && coverDropM >= -10
                && coverDropM <= 20)) {
            throw new IllegalArgumentException("brains.json: overlap knob out of range");
        }
        for (int k = 0; k < from.length; k++) {
            if (!(strength[k] >= 0 && strength[k] <= 1) || k > 0 && from[k] <= from[k - 1]) {
                throw new IllegalArgumentException("brains.json: overlap.rows out of order or range");
            }
        }
    }

    /** The pattern's strength in the season starting {@code seasonStartYear}: the last row on or before it, else 0. */
    public double strength(int seasonStartYear) {
        double m = 0;
        for (int k = 0; k < from.length && from[k] <= seasonStartYear; k++) {
            m = strength[k];
        }
        return m;
    }

    /** The knobs of an {@code overlap} block; {@link #DEFAULT} for null. */
    public static OverlapKnobs parse(JsonValue m) {
        if (m == null) {
            return DEFAULT;
        }
        JsonValue rows = m.get("rows");
        int n = rows == null ? 0 : rows.size;
        int[] from = new int[n];
        double[] strength = new double[n];
        int k = 0;
        for (JsonValue r = rows == null ? null : rows.child; r != null; r = r.next, k++) {
            from[k] = r.getInt("from");
            strength[k] = r.getDouble("strength");
        }
        return new OverlapKnobs(from, strength, m.getDouble("aheadM", DEFAULT.aheadM),
                m.getDouble("outsideM", DEFAULT.outsideM), m.getDouble("wideM", DEFAULT.wideM),
                m.getDouble("passGain", DEFAULT.passGain), m.getDouble("coverDropM", DEFAULT.coverDropM));
    }
}

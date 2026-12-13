package com.rndmodgames.futtoboru.match.ecs.ai.brain;

import com.badlogic.gdx.utils.JsonValue;

/**
 * TAC66-26 (D86): fluid interchange, the "total football" of the early 1970s ({@code interchange} block of
 * brains.json, placeholder D30). With the {@code interchange} setting a man drawn out of his place into a team-mate's
 * (his own line or the next) trades places with him for good when that shortens the way both must go to a place, so a
 * place left empty is filled by whoever is nearer instead of waiting for its own man. It costs understanding (a man in
 * another's place, or a pass to one, goes less truly, by the pair's cohesion and the side's familiarity) and legs (the
 * side tires faster).
 *
 * @param from         season start years (ascending) from which a row of {@code strength} holds
 * @param strength     how fully a side can play it (0..1): it scales the zone a trade is made in and the extra drain;
 *                     0 (before the first row) the setting does nothing
 * @param leaveM       a man further than this (metres) from his place has left it
 * @param zoneM        he trades with a team-mate whose place he stands within this many metres (x strength) of
 * @param returnM      a trade must cut the two men's ground to their places by more than this many metres
 * @param swapS        seconds a man who traded settles before he trades again
 * @param drainGain    the side's reserve drain grows by this share x strength (more running)
 * @param cohesionCost a man in another's place: his pass noise x (1 + cohesionCost x (1 - understanding)), the
 *                     understanding the mean of his pair's cohesion with that place's own man and the familiarity;
 *                     the same again for a pass to such a man
 */
public record InterchangeKnobs(int[] from, double[] strength, double leaveM, double zoneM, double returnM, double swapS,
        double drainGain, double cohesionCost) {

    /** No block: the setting does nothing. */
    public static final InterchangeKnobs DEFAULT = new InterchangeKnobs(new int[0], new double[0], 12, 12, 4, 5, 0.1,
            2);

    public InterchangeKnobs {
        if (!(from.length == strength.length && leaveM > 0 && leaveM <= 40 && zoneM >= 0 && zoneM <= 40
                && returnM > 0 && returnM <= leaveM && swapS >= 0 && swapS <= 120 && drainGain >= 0 && drainGain <= 1
                && cohesionCost >= 0 && cohesionCost <= 3)) {
            throw new IllegalArgumentException("brains.json: interchange knob out of range");
        }
        for (int k = 0; k < from.length; k++) {
            if (!(strength[k] >= 0 && strength[k] <= 1) || k > 0 && from[k] <= from[k - 1]) {
                throw new IllegalArgumentException("brains.json: interchange.rows out of order or range");
            }
        }
    }

    /** The strength in the season starting {@code seasonStartYear}: the last row on or before it, else 0. */
    public double strength(int seasonStartYear) {
        double m = 0;
        for (int k = 0; k < from.length && from[k] <= seasonStartYear; k++) {
            m = strength[k];
        }
        return m;
    }

    /** The knobs of an {@code interchange} block; {@link #DEFAULT} for null. */
    public static InterchangeKnobs parse(JsonValue m) {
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
        return new InterchangeKnobs(from, strength, m.getDouble("leaveM", DEFAULT.leaveM),
                m.getDouble("zoneM", DEFAULT.zoneM), m.getDouble("returnM", DEFAULT.returnM),
                m.getDouble("swapS", DEFAULT.swapS), m.getDouble("drainGain", DEFAULT.drainGain),
                m.getDouble("cohesionCost", DEFAULT.cohesionCost));
    }
}

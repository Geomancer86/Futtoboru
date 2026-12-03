package com.rndmodgames.futtoboru.match.ecs.body;

/**
 * B-14 (FUT-03, producer D-T3): the nineteen ratings that reached no engine input before ENG-MEN2, copied out of the
 * people data by the match input (3..23 scale, as {@link AthleteInputs}). Each has one named effect in the engine
 * ({@code SkillComponent}, read by the AI, the actions and perception); tackling and concentration came first (B-04,
 * B-16) and live on {@link AthleteInputs} itself. The order of {@link #NAMES} is the order of the snapshot bytes (S3)
 * and never changes; a new rating is appended. B-06H IQ-06 appended {@code footballIq} (Football sense, MATCH_AI_HYBRID 7),
 * the twentieth (snapshot S4).
 */
public record Traits(double jumping, double courage, double determination, double leadership, double perception,
        double positioning, double teamwork, double longShots, double trickShots, double oneTwos, double freeKicks,
        double cornerKicks, double penaltyKicks, double throwIns, double marking, double areaControl, double punching,
        double rushingOut, double areaPositioning, double footballIq) {

    /** The ratings in snapshot order (the field names). */
    public static final String[] NAMES = {"jumping", "courage", "determination", "leadership", "perception",
        "positioning", "teamwork", "longShots", "trickShots", "oneTwos", "freeKicks", "cornerKicks", "penaltyKicks",
        "throwIns", "marking", "areaControl", "punching", "rushingOut", "areaPositioning", "footballIq"};

    /** How many ratings ({@link #NAMES}). */
    public static final int COUNT = NAMES.length;

    /** Every rating at the middle of the scale ({@link AthleteInputs#AVERAGE}). */
    public static final Traits AVERAGE = uniform(AthleteInputs.AVERAGE);

    /** Every rating at {@code r}. */
    public static Traits uniform(double r) {
        return new Traits(r, r, r, r, r, r, r, r, r, r, r, r, r, r, r, r, r, r, r, r);
    }

    /** The ratings from an array in {@link #NAMES} order (length {@link #COUNT}). */
    public static Traits of(double[] r) {
        if (r == null || r.length != COUNT) {
            throw new IllegalArgumentException("traits: " + COUNT + " ratings");
        }
        return new Traits(r[0], r[1], r[2], r[3], r[4], r[5], r[6], r[7], r[8], r[9], r[10], r[11], r[12], r[13],
                r[14], r[15], r[16], r[17], r[18], r[19]);
    }

    /** The ratings as an array in {@link #NAMES} order (a new array). */
    public double[] toArray() {
        return new double[] {jumping, courage, determination, leadership, perception, positioning, teamwork,
            longShots, trickShots, oneTwos, freeKicks, cornerKicks, penaltyKicks, throwIns, marking, areaControl,
            punching, rushingOut, areaPositioning, footballIq};
    }

    /** Every rating mapped by {@code f} (shifts, clamps). */
    public Traits map(java.util.function.DoubleUnaryOperator f) {
        double[] r = toArray();
        for (int k = 0; k < r.length; k++) {
            r[k] = f.applyAsDouble(r[k]);
        }
        return of(r);
    }
}

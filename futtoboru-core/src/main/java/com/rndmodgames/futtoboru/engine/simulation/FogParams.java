package com.rndmodgames.futtoboru.engine.simulation;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * ENG-FOGSTOP (D80): the numbers of the fog stop ({@link FogStops}), read from the dated era data of the home club's
 * country ({@code rules.fog*} of {@code era/baseline.json}), all {@code placeholder} (D30).
 *
 * @param monthFirst      the first fog month (1..12, a northern month: a southern country reads it six months on)
 * @param monthLast       the last fog month (wraps the new year when before {@code monthFirst})
 * @param thickenChance   the chance the day's fog thickens during play
 * @param thickenMax      the most thickness the fog gains
 * @param thickenMinutes  the minutes the fog takes to gain it, from its onset
 * @param goalDistanceM   metres from the middle to each goal: the referee must see that far
 * @param fullVisibilityM the visibility at which the chance per minute is {@code maxHazard}
 * @param maxHazard       the chance per minute of a stop when the visibility is down to {@code fullVisibilityM}
 */
public record FogParams(int monthFirst, int monthLast, double thickenChance, double thickenMax, int thickenMinutes,
        double goalDistanceM, double fullVisibilityM, double maxHazard) {

    public static final String MONTH_FIRST = "rules.fogMonthFirst";
    public static final String MONTH_LAST = "rules.fogMonthLast";
    public static final String THICKEN_CHANCE = "rules.fogThickenChance";
    public static final String THICKEN_MAX = "rules.fogThickenMax";
    public static final String THICKEN_MINUTES = "rules.fogThickenMinutes";
    public static final String GOAL_DISTANCE = "rules.fogGoalDistanceM";
    public static final String FULL_VISIBILITY = "rules.fogFullVisibilityM";
    public static final String MAX_HAZARD = "rules.fogMaxHazard";

    /** The parameters in {@code r} (an era read). */
    public static FogParams of(EraProfile.Resolved r) {
        return new FogParams(r.getInt(MONTH_FIRST), r.getInt(MONTH_LAST), r.getDouble(THICKEN_CHANCE),
                r.getDouble(THICKEN_MAX), Math.max(1, r.getInt(THICKEN_MINUTES)), r.getDouble(GOAL_DISTANCE), r.getDouble(FULL_VISIBILITY),
                r.getDouble(MAX_HAZARD));
    }

    /** The parameters on {@code day} for {@code country} (a data id; null: the era default). */
    public static FogParams on(LocalDate day, String country) {
        return of(EraRules.on(day, country));
    }

    /** The parameters on {@code day} for {@code home}'s country. */
    public static FogParams at(Club home, LocalDate day) {
        return on(day, home != null ? EraRules.countryOf(home) : null);
    }

    /** True when {@code month} (1..12, northern) is a fog month, wrapping the new year. */
    public boolean fogMonth(int month) {
        return monthFirst <= monthLast ? month >= monthFirst && month <= monthLast
                : month >= monthFirst || month <= monthLast;
    }
}

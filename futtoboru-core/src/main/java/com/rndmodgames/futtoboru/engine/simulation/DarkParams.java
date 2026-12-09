package com.rndmodgames.futtoboru.engine.simulation;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * DATA-DARKPARAMS (D80): the numbers of the darkness stop ({@link DarkStops}) and the kick-off light
 * ({@link com.rndmodgames.futtoboru.engine.grounds.KickOffLight}), read from the dated era data of the home club's
 * country ({@code rules.dark*} and {@code rules.kickOff*} of {@code era/baseline.json}), all {@code placeholder} (D30).
 *
 * @param startElevation sun elevation (degrees) below which the referee looks at the light
 * @param fullElevation  sun elevation (degrees) at which the gloom is full
 * @param maxHazard      the chance per minute of a stop in full gloom
 * @param maxVoids       a fixture voided this many times is seen through
 * @param kickOffHour    the hour a date-only fixture kicks off at
 * @param earlyGate      the gate lost per half hour earlier than the usual kick-off
 * @param lateGate       the gate won per half hour later than the usual kick-off
 * @param aiMaxBand      the worst light word an AI host accepts (1..5)
 * @param cuts           the four cuts of the stop chance between the five light words
 * @param choices        the afternoon kick-offs a host may pick
 */
public record DarkParams(double startElevation, double fullElevation, double maxHazard, int maxVoids, int kickOffHour,
        double earlyGate, double lateGate, int aiMaxBand, double[] cuts, List<LocalTime> choices) {

    public static final String START_ELEVATION = "rules.darkStartElevation";
    public static final String FULL_ELEVATION = "rules.darkFullElevation";
    public static final String MAX_HAZARD = "rules.darkMaxHazard";
    public static final String MAX_VOIDS = "rules.darkMaxVoids";
    public static final String KICK_OFF_HOUR = "rules.darkKickOffHour";
    public static final String EARLY_GATE = "rules.kickOffEarlyGate";
    public static final String LATE_GATE = "rules.kickOffLateGate";
    public static final String AI_MAX_BAND = "rules.kickOffAiMaxBand";
    /** The four cuts, {@code rules.kickOffCut1} .. {@code rules.kickOffCut4}. */
    public static final String CUT = "rules.kickOffCut";
    /** The first and last choice, in minutes of the day, and the step between them in minutes. */
    public static final String EARLIEST = "rules.kickOffEarliest";
    public static final String LATEST = "rules.kickOffLatest";
    public static final String STEP = "rules.kickOffStepMinutes";

    /** The parameters in {@code r} (an era read). */
    public static DarkParams of(EraProfile.Resolved r) {
        double[] cuts = new double[4];
        for (int i = 0; i < cuts.length; i++) {
            cuts[i] = r.getDouble(CUT + (i + 1));
        }
        int step = Math.max(1, r.getInt(STEP));
        List<LocalTime> choices = new ArrayList<>();
        for (int m = r.getInt(EARLIEST); m <= r.getInt(LATEST); m += step) {
            choices.add(LocalTime.ofSecondOfDay(m * 60L));
        }
        return new DarkParams(r.getDouble(START_ELEVATION), r.getDouble(FULL_ELEVATION), r.getDouble(MAX_HAZARD),
                r.getInt(MAX_VOIDS), r.getInt(KICK_OFF_HOUR), r.getDouble(EARLY_GATE), r.getDouble(LATE_GATE),
                r.getInt(AI_MAX_BAND), cuts, List.copyOf(choices));
    }

    /** The parameters on {@code day} for {@code country} (a data id; null: the era default). */
    public static DarkParams on(LocalDate day, String country) {
        return of(EraRules.on(day, country));
    }

    /** The parameters on {@code day} for {@code home}'s country. */
    public static DarkParams at(Club home, LocalDate day) {
        return on(day, home != null ? EraRules.countryOf(home) : null);
    }
}

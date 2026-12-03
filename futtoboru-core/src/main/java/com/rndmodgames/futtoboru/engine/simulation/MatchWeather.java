package com.rndmodgames.futtoboru.engine.simulation;

import java.time.LocalDate;
import java.time.Month;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;

/**
 * Ground and weather of a match (E-17a): one surface and a constant wetness, drawn from
 * {@code root.fork("weather:" + date + ":" + ground)} so two matches on the same ground and day share it and a result
 * never depends on the order of the day's matches. The shares per month are placeholders (D30) until the weather
 * research gives sourced ones: winter months freeze or soak the ground more often.
 *
 * <p>MATCH-04: the wind of the day, drawn on its own stream {@code root.fork("wind:" + date + ":" + ground)} so the
 * surface and wetness draws are the same as before it existed. A wind down the ground favours the side with it in
 * each half of the instant result ({@link #windEdge}); a wind across it favours neither. ECS-WIND: the ECS engine
 * blows the ball in flight with it ({@code EcsMatchEngineAdapter.windOf}).
 *
 * @param surface    state of the turf
 * @param wetness    {@link PitchConditions} scale, 0 dry .. 0.8 waterlogged
 * @param wind       MATCH-04: strength of the wind
 * @param windAcross MATCH-04: the wind blows across the ground (no end has it at its back)
 */
public record MatchWeather(Surface surface, double wetness, Wind wind, boolean windAcross) {

    /**
     * MATCH-04: strength of the wind and how much it lifts the goal expectation of the side with it at its back (and
     * lowers the other's) in a half. Shares and edges are placeholders (D30) until CAL-01.
     */
    public enum Wind {
        CALM(0.0), BREEZE(0.04), STRONG(0.10), GALE(0.20);

        /** placeholder (D30): the with-the-wind side's goal expectation x (1 + edge), the other's x (1 - edge) */
        public final double edge;

        Wind(double edge) {
            this.edge = edge;
        }
    }

    /** A dry firm pitch on a still day. */
    public static final MatchWeather DRY = new MatchWeather(Surface.DRY, PitchConditions.DRY);

    /** MATCH-04: cumulative shares calm / breeze / strong (the rest a gale), winter and the rest. placeholder (D30) */
    private static final double[] WINTER_WIND = { 0.30, 0.62, 0.86 };
    private static final double[] OTHER_WIND = { 0.45, 0.77, 0.94 };
    /** MATCH-04: share of windy days whose wind blows across the ground. placeholder (D30) */
    private static final double WIND_ACROSS_SHARE = 0.25;

    public MatchWeather {
        if (surface == null || wind == null || !(wetness >= 0 && wetness <= 1)) {
            throw new IllegalArgumentException(surface + " " + wetness + " " + wind);
        }
        windAcross = windAcross && wind != Wind.CALM;
    }

    /** A still day. */
    public MatchWeather(Surface surface, double wetness) {
        this(surface, wetness, Wind.CALM, false);
    }

    /** MATCH-04: the same ground with this wind. */
    public MatchWeather withWind(Wind w, boolean across) {
        return new MatchWeather(surface, wetness, w, across);
    }

    /** MATCH-04: the edge the wind gives the side with it at its back (0 when calm or across the ground). */
    public double windEdge() {
        return windAcross ? 0.0 : wind.edge;
    }

    /** Ground key: the home club's stadium data id, else the club's data id, else its runtime id. */
    public static String groundOf(Club home) {
        if (home.getStadium() != null && home.getStadium().getDataId() != null) {
            return home.getStadium().getDataId();
        }
        return home.getDataId() != null ? home.getDataId() : "club-" + home.getId();
    }

    /** Weather of {@code ground} on {@code date} with its wind (MATCH-04); DRY and still when the date is unknown. */
    public static MatchWeather of(RandomSource root, LocalDate date, String ground) {
        if (date == null) {
            return DRY;
        }
        RandomSource w = root.fork("wind:" + date + ":" + ground);
        double r = w.nextDouble();
        boolean across = w.nextDouble() < WIND_ACROSS_SHARE;
        Month m = date.getMonth();
        boolean winter = m == Month.NOVEMBER || m == Month.DECEMBER || m == Month.JANUARY || m == Month.FEBRUARY
                || m == Month.MARCH;
        double[] cut = winter ? WINTER_WIND : OTHER_WIND;
        Wind wind = r < cut[0] ? Wind.CALM : r < cut[1] ? Wind.BREEZE : r < cut[2] ? Wind.STRONG : Wind.GALE;
        return turfOf(root, date, ground).withWind(wind, across);
    }

    /** The surface and wetness alone (E-17a's draw, the same stream as before MATCH-04). */
    private static MatchWeather turfOf(RandomSource root, LocalDate date, String ground) {
        double r = root.fork("weather:" + date + ":" + ground).nextDouble();
        Month m = date.getMonth();
        boolean winter = m == Month.DECEMBER || m == Month.JANUARY || m == Month.FEBRUARY;
        if (winter) {
            if (r < 0.10) {
                return new MatchWeather(Surface.FROZEN, PitchConditions.DRY);
            }
            if (r < 0.20) {
                return new MatchWeather(Surface.MUDDY, PitchConditions.WATERLOGGED);
            }
            if (r < 0.45) {
                return new MatchWeather(Surface.WET, PitchConditions.RAIN);
            }
            if (r < 0.65) {
                return new MatchWeather(Surface.WET, PitchConditions.DRIZZLE);
            }
            return new MatchWeather(Surface.DRY, PitchConditions.DAMP);
        }
        if (r < 0.05) {
            return new MatchWeather(Surface.MUDDY, PitchConditions.WATERLOGGED);
        }
        if (r < 0.25) {
            return new MatchWeather(Surface.WET, PitchConditions.RAIN);
        }
        if (r < 0.40) {
            return new MatchWeather(Surface.DRY, PitchConditions.DRIZZLE);
        }
        return DRY;
    }
}

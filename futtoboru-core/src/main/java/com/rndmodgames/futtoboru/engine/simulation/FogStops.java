package com.rndmodgames.futtoboru.engine.simulation;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.Climate;
import com.rndmodgames.futtoboru.match.ecs.view.AtmosphereEra;
import com.rndmodgames.futtoboru.match.ecs.view.ViewWeather;

/**
 * ENG-FOGSTOP: the referee may stop a match when the fog comes down. Fog was as common a cause of abandonment in
 * 1888-1900 England as darkness, most of all in towns from November to January. The day's fog is the weather model's
 * ({@link ViewWeather#fog}, the thickness the viewer draws and ECS sight reads, {@link MatchSight}); it is fixed per
 * match, so on a still or breezy day of the fog months ({@link FogParams#fogMonth}) whose ground already has fog, a
 * seeded thickening may set in: from a drawn minute the fog thickens, by a drawn share of
 * {@link FogParams#thickenMax} over {@link FogParams#thickenMinutes}, and stays. Once the referee cannot see both goals from the middle (the visibility
 * below {@link FogParams#goalDistanceM}) he may stop play: a chance per minute rising as the square of how far the
 * visibility has fallen ({@link #hazard}).
 *
 * <p>The same path as the darkness stop ({@link DarkStops}): the same law (the referee's power to stop play from 1889,
 * the {@code darkness-cue} row; default deny), the minute drawn before the match on its own stream
 * ({@code fogstop:<match key>}) so both engines stop at the same minute and no other draw moves, the earlier of the two
 * stops wins (at most one stop a match), and darkness and fog share the voids budget ({@link DarkParams#maxVoids}).
 * The aftermath is darkness's: replay or score stands by the competition's rule, the gate choice, a letter with the
 * reason {@link #WHY}. A floodlit ground does not help against fog. Every club alike (D31).
 */
public final class FogStops {

    /** Why the match was stopped ({@link Match#getAbandonedWhy()}, {@link Match#getPostponedWhy()}). */
    public static final String WHY = "fog";

    private FogStops() {
    }

    /** Visibility in metres at a fog thickness (the ECS sight's, {@link MatchSight#FOG_VISIBILITY_M}); infinite at 0. */
    public static double visibility(double thickness) {
        return thickness > 0 ? MatchSight.FOG_VISIBILITY_M / thickness : Double.POSITIVE_INFINITY;
    }

    /** The chance the referee stops the match in a minute played at this visibility: rises as the shortfall squared. */
    public static double hazard(double visibilityM, FogParams p) {
        if (!(visibilityM < p.goalDistanceM())) {
            return 0;
        }
        double t = (p.goalDistanceM() - visibilityM) / (p.goalDistanceM() - p.fullVisibilityM());
        double g = t >= 1 ? 1 : t;
        return p.maxHazard() * g * g;
    }

    /**
     * The fog's thickness at {@code minute}: the day's {@code base} until {@code onset}, then rising evenly to
     * {@code base + extra} over {@code span} minutes, and staying there.
     */
    public static double thickness(double base, int onset, double extra, int span, int minute) {
        if (minute <= onset) {
            return base;
        }
        return base + extra * Math.min(1.0, (minute - onset) / (double) Math.max(1, span));
    }

    /**
     * True when the day's fog may thicken: a fog month in the country, fog on the ground already, and no strong wind or
     * gale to blow it away. No draw.
     */
    public static boolean mayThicken(MatchWeather weather, LocalDate day, String country, FogParams p) {
        if (weather == null || day == null || baseFog(weather) <= 0) {
            return false;
        }
        if (weather.wind() == MatchWeather.Wind.STRONG || weather.wind() == MatchWeather.Wind.GALE) {
            return false;
        }
        return p.fogMonth(Climate.month(day, country).getValue());
    }

    /** The day's fog thickness on the ground (0 when clear), as the viewer draws it. */
    public static double baseFog(MatchWeather weather) {
        return weather == null ? 0 : ViewWeather.fog(weather.wetness(), weather.surface());
    }

    /**
     * The minute the referee stops the match for fog, 0 when it is played out. Pure: reads only its arguments; no draw
     * unless the fog may thicken ({@link #mayThicken}), then one for whether it does, two for its onset and amount, and
     * one per minute the referee cannot see both goals.
     */
    public static int stopMinute(MatchWeather weather, LocalDate day, String country, RandomSource rng, FogParams p) {
        if (rng == null || !mayThicken(weather, day, country, p)) {
            return 0;
        }
        if (rng.nextDouble() >= p.thickenChance()) {
            return 0;
        }
        int onset = (int) (rng.nextDouble() * DarkStops.LAST_MINUTE); // 0..89
        double extra = p.thickenMax() * rng.nextDouble();
        double base = baseFog(weather);
        for (int minute = 1; minute <= DarkStops.LAST_MINUTE; minute++) {
            double h = hazard(visibility(thickness(base, onset, extra, p.thickenMinutes(), minute)), p);
            if (h > 0 && rng.nextDouble() < h) {
                return minute;
            }
        }
        return 0;
    }

    /**
     * The fog stop minute of {@code match} about to be played, 0 when it is played out: an exhibition, a fixture
     * already voided {@link DarkParams#maxVoids} times (darkness and fog alike), or a day before the law is never
     * stopped.
     *
     * @param era     the atmosphere table of the game's data (null: no law known, never stopped)
     * @param weather the match's weather ({@link MatchWeather#of}, the neutral ground's or the home club's)
     * @param rng     the match's fog stream ({@code root.fork("fogstop:" + key)})
     */
    public static int decide(AtmosphereEra era, Match match, Club home, MatchWeather weather, RandomSource rng) {
        if (match == null || home == null || match.getMatchDateTime() == null || match.getExhibition() != null) {
            return 0;
        }
        LocalDate day = match.getMatchDateTime().toLocalDate();
        if (DarkStops.voids(match) >= DarkParams.at(home, day).maxVoids()) {
            return 0;
        }
        String country = EraRules.countryOf(home);
        if (!DarkStops.lawInForce(era, day, country)) {
            return 0;
        }
        return stopMinute(weather, day, country, rng, FogParams.at(home, day));
    }
}

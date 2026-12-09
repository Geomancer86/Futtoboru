package com.rndmodgames.futtoboru.match.ecs.view;

import java.time.LocalDateTime;

/**
 * The daylight of a match (E-21i, module 11): a pure function of the kick-off date and time, the match clock and the
 * ground's latitude, so a December 3 pm kick-off fades into the gloom through the second half while a September
 * afternoon barely changes. No floodlights (1888: only the 1878 experiments, no regular use), so the sun is the only
 * light. Pattern of DarkBlade's {@code SkyColor} grade, re-done here as a sun elevation plus a dusk curve.
 *
 * <p>The sun is a textbook approximation (declination and equation of time by day of year), good to a few minutes;
 * clocks are Greenwich time (railway time, legal from 1880). The numbers that shape the look ({@link #LIGHT_ELEVATION},
 * {@link #DARK_ELEVATION}, {@link #MAX_ALPHA}, {@link #HALF_TIME_MINUTES}, the weather dimming) are {@code placeholder}
 * (D30).
 */
public final class LightGrade {

    /** Latitude used when the ground's place has none stored: northern England (Preston, Blackburn, Bolton). */
    public static final double DEFAULT_LATITUDE = 53.75;
    /** Longitude east (negative west) used with {@link #DEFAULT_LATITUDE}. */
    public static final double DEFAULT_LONGITUDE = -2.6;
    /** Kick-off hour used when the fixture carries a date only (midnight). */
    public static final int DEFAULT_KICK_OFF_HOUR = 15;
    /** Sun elevation (degrees) at and above which the light is full. placeholder */
    public static final double LIGHT_ELEVATION = 8;
    /** Sun elevation (degrees) at and below which the grade is fully dark (near the end of civil dusk). placeholder */
    public static final double DARK_ELEVATION = -6;
    /** Alpha of the dusk wash when fully dark: the play stays readable. placeholder */
    public static final double MAX_ALPHA = 0.62;
    /** Wall-clock minutes of the half-time interval (the match clock stops for it, the sun does not). placeholder */
    public static final double HALF_TIME_MINUTES = 10;
    /** Dusk colour: deep blue-grey. */
    public static final int DUSK_RGB = 0x0E1424;

    private LightGrade() {
    }

    /**
     * Alpha of the dusk wash 0..{@link #MAX_ALPHA}.
     *
     * @param kickOff      kick-off date and time; null (a scene with no date) gives full light
     * @param matchSeconds seconds on the match clock
     * @param latitude     degrees north of the ground; NaN for {@link #DEFAULT_LATITUDE}
     * @param longitude    degrees east of the ground; NaN for {@link #DEFAULT_LONGITUDE}
     * @param weatherDim   degrees of sun the cloud and fog take away (0 clear; {@link #weatherDim})
     */
    public static double alpha(LocalDateTime kickOff, double matchSeconds, double latitude, double longitude,
            double weatherDim) {
        if (kickOff == null) {
            return 0;
        }
        double elevation = elevationAt(kickOff, matchSeconds, latitude, longitude);
        return MAX_ALPHA * darkness(elevation - Math.max(0, weatherDim));
    }

    /** Darkness 0 (full light) .. 1 (dusk) for a sun elevation in degrees: a smooth step between the two limits. */
    public static double darkness(double elevation) {
        double t = (LIGHT_ELEVATION - elevation) / (LIGHT_ELEVATION - DARK_ELEVATION);
        t = t < 0 ? 0 : (t > 1 ? 1 : t);
        return t * t * (3 - 2 * t);
    }

    /** Degrees of sun the weather takes away: the overcast of rain and snow and the fog thickness. placeholder */
    public static double weatherDim(ViewWeather.Kind kind, double fog) {
        return (kind == null ? 0 : kind.tint) * 25 + Math.max(0, fog) * 8;
    }

    /** Wall-clock minutes since kick-off for a match-clock time: the half-time interval is added after 45 minutes. */
    public static double wallMinutes(double matchSeconds) {
        double minutes = Math.max(0, matchSeconds) / 60.0;
        return minutes > 45 ? minutes + HALF_TIME_MINUTES : minutes;
    }

    /** Kick-off clock time in hours; a date-only fixture (midnight) kicks off at {@link #DEFAULT_KICK_OFF_HOUR}. */
    static double clockHours(LocalDateTime kickOff) {
        double h = kickOff.getHour() + kickOff.getMinute() / 60.0;
        return h == 0 ? DEFAULT_KICK_OFF_HOUR : h;
    }

    /**
     * Sun elevation in degrees.
     *
     * @param dayOfYear  1..366
     * @param clockHours Greenwich clock time in hours
     * @param latitude   degrees north
     * @param longitude  degrees east
     */
    public static double sunElevation(int dayOfYear, double clockHours, double latitude, double longitude) {
        double declination = declination(dayOfYear);
        double hourAngle = hourAngle(dayOfYear, clockHours, longitude);
        double phi = Math.toRadians(latitude);
        double s = Math.sin(phi) * Math.sin(declination)
                + Math.cos(phi) * Math.cos(declination) * Math.cos(hourAngle);
        return Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, s))));
    }

    /**
     * FUT-03 C-02: sun azimuth in degrees clockwise from north (180 = due south, about 219 at 3 pm on 21 December in
     * Lancashire), from the same declination and hour angle as {@link #sunElevation}.
     */
    public static double sunAzimuth(int dayOfYear, double clockHours, double latitude, double longitude) {
        double dec = declination(dayOfYear);
        double ha = hourAngle(dayOfYear, clockHours, longitude);
        double phi = Math.toRadians(latitude);
        double a = 180 + Math.toDegrees(Math.atan2(Math.sin(ha),
                Math.cos(ha) * Math.sin(phi) - Math.tan(dec) * Math.cos(phi)));
        return ((a % 360) + 360) % 360;
    }

    /** Sun elevation (degrees) at a moment of the match; NaN coordinates mean {@link #DEFAULT_LATITUDE} and longitude. */
    public static double elevationAt(LocalDateTime kickOff, double matchSeconds, double latitude, double longitude) {
        return sunElevation(kickOff.getDayOfYear(), matchHours(kickOff, matchSeconds), lat(latitude), lon(longitude));
    }

    /** Sun azimuth (degrees from north) at a moment of the match; NaN coordinates as {@link #elevationAt}. */
    public static double azimuthAt(LocalDateTime kickOff, double matchSeconds, double latitude, double longitude) {
        return sunAzimuth(kickOff.getDayOfYear(), matchHours(kickOff, matchSeconds), lat(latitude), lon(longitude));
    }

    private static double matchHours(LocalDateTime kickOff, double matchSeconds) {
        return clockHours(kickOff) + wallMinutes(matchSeconds) / 60.0;
    }

    private static double lat(double latitude) {
        return Double.isNaN(latitude) ? DEFAULT_LATITUDE : latitude;
    }

    private static double lon(double longitude) {
        return Double.isNaN(longitude) ? DEFAULT_LONGITUDE : longitude;
    }

    /** Solar declination in radians for a day of the year. */
    private static double declination(int dayOfYear) {
        return Math.toRadians(-23.44 * Math.cos(2 * Math.PI / 365 * (dayOfYear + 10)));
    }

    /** Hour angle in radians (0 at local solar noon, positive in the afternoon), with the equation of time. */
    private static double hourAngle(int dayOfYear, double clockHours, double longitude) {
        double b = 2 * Math.PI * (dayOfYear - 81) / 364.0;
        double equationMinutes = 9.87 * Math.sin(2 * b) - 7.53 * Math.cos(b) - 1.5 * Math.sin(b);
        double solarHours = clockHours + longitude / 15.0 + equationMinutes / 60.0;
        return Math.toRadians(15 * (solarHours - 12));
    }
}

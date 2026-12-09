package com.rndmodgames.futtoboru.match.ecs.view;

import java.time.LocalDateTime;

/**
 * VIEW-NIGHT (E-21i, the rest): the light state of a match moment, a pure function of the kick-off date and time, the
 * match clock, the ground's latitude and whether the ground has floodlights. Daylight is {@link LightGrade} (sun
 * elevation by date, clock time and latitude); the lights come on once the dusk is deep enough and only on a ground
 * with the flag. A ground without the flag never has lights (so a 1888 ground, no matter the hour). View only: no
 * random source, no match state, nothing the sim reads.
 *
 * <p>Every number is {@code placeholder} (D30).
 */
public final class NightLight {

    /** Darkness 0..1 ({@link LightGrade#darkness}) from which the sky counts as night (stars come out). placeholder */
    public static final double NIGHT_DARKNESS = 0.9;
    /** Kick-off clock hour from which a match is an evening match (it kicks off at night in winter, in dusk in summer). */
    public static final int EVENING_HOUR = 18;
    /** Height of a pylon in metres. placeholder */
    public static final double PYLON_HEIGHT_M = 22;
    /** Metres a pylon stands beyond the corner of the pitch, along each axis. placeholder */
    public static final double PYLON_OUTSET_M = 4;
    /** Reach of the pool of light of one pylon on the pitch, metres. placeholder */
    public static final double POOL_REACH_M = 52;
    /** Strength of a pool at full light. placeholder */
    public static final double POOL_INTENSITY = 0.85;
    /** Lamp colour of the lights: a warm white. */
    public static final int LAMP_RGB = 0xFFF1CC;
    /** Night sky colour at the top of the frame. */
    public static final int NIGHT_SKY_RGB = 0x070B1A;

    /**
     * The light of a moment.
     *
     * @param sunElevation degrees of the sun above the horizon (negative: below it)
     * @param darkness     0 (full light) .. 1 (dusk done), {@link LightGrade#darkness} of the sun
     * @param night        the sky is dark enough for stars
     * @param pylons       the ground has floodlight pylons (the flag; they stand by day too)
     * @param lightsOn     the pylons are lit
     * @param lampFade     0..1 how bright the lights are (they come up as the dusk deepens)
     */
    public record State(double sunElevation, double darkness, boolean night, boolean pylons, boolean lightsOn,
            double lampFade) {
    }

    private NightLight() {
    }

    /** The light at {@code matchSeconds} on the match clock; a null kick-off (a scene with no date) is full daylight. */
    public static State at(LocalDateTime kickOff, double matchSeconds, double latitude, double longitude,
            boolean floodlit) {
        if (kickOff == null) {
            return new State(90, 0, false, floodlit, false, 0);
        }
        double elevation = LightGrade.elevationAt(kickOff, matchSeconds, latitude, longitude);
        double darkness = LightGrade.darkness(elevation);
        double fade = floodlit ? ViewLights.lampFade(darkness) : 0;
        return new State(elevation, darkness, darkness >= NIGHT_DARKNESS, floodlit, fade > 0, fade);
    }

    /**
     * True when the match kicks off in the dark (an evening kick-off with the sun already down, or low enough for the
     * dusk to be deep) on a ground with no floodlights: it cannot happen on a correct schedule (before 1955 nothing
     * kicks off at night, a ground without lights is not given an evening slot). The viewer reports it and draws plain
     * dusk, never lamps.
     */
    public static boolean unlitNightMatch(LocalDateTime kickOff, double latitude, double longitude, boolean floodlit) {
        if (kickOff == null || floodlit) {
            return false;
        }
        double h = kickOff.getHour() + kickOff.getMinute() / 60.0;
        if (h < EVENING_HOUR) {
            return false;
        }
        return LightGrade.darkness(LightGrade.elevationAt(kickOff, 0, latitude, longitude)) >= NIGHT_DARKNESS;
    }

    /** The plain sky colour {@code day} turned toward the night sky by {@code darkness} (0 keeps it exactly). */
    public static int skyColour(int day, double darkness) {
        if (darkness <= 0) {
            return day;
        }
        int rgb = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int a = day >> shift & 0xFF;
            int b = NIGHT_SKY_RGB >> shift & 0xFF;
            rgb |= (int) Math.round(a + (b - a) * Math.min(1, darkness)) << shift;
        }
        return rgb;
    }

    /** The ground of {@code home} has floodlights: the works are built and the country allows lights on {@code when}. */
    public static boolean groundLit(com.rndmodgames.futtoboru.data.Club home, LocalDateTime when) {
        return when != null && com.rndmodgames.futtoboru.engine.grounds.Floodlights.lit(home)
                && com.rndmodgames.futtoboru.engine.grounds.Floodlights.allowed(home, when.toLocalDate());
    }

    /** Ground x (metres) of pylon {@code i} (0..3): the four corners, just outside the pitch. */
    public static double pylonX(int i, double halfLength) {
        return (i & 1) == 0 ? -(halfLength + PYLON_OUTSET_M) : halfLength + PYLON_OUTSET_M;
    }

    /** Ground y (metres) of pylon {@code i} (0..3). */
    public static double pylonY(int i, double halfWidth) {
        return (i & 2) == 0 ? -(halfWidth + PYLON_OUTSET_M) : halfWidth + PYLON_OUTSET_M;
    }
}

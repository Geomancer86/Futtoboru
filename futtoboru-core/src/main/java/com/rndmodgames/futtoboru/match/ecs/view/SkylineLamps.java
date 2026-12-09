package com.rndmodgames.futtoboru.match.ecs.view;

import java.time.LocalDateTime;

/**
 * FUT-03 E-04: the town's gas lamps in the skyline strip. At dusk small warm dots come on in the street line of the
 * {@link SkylineArt}, one after another along the strip like a lamplighter walking his round. These are the town's
 * lamps only: nothing lights the pitch (floodlit exhibition nights are another lane's). View only, a pure function of
 * the dusk of {@link LightGrade} (so of the kick-off and the match clock) and of fixed per-lamp numbers; no random
 * source, no match state.
 *
 * <p>VIEW-LAMPS-ERA: the kind of lamp follows the date ({@link StreetLamps}: gas, electric, sodium, from
 * {@code era/street_lamps.json}) and a ground may list its own lamp points ({@link GroundLamps}); a ground with none keeps
 * the generated layout, evenly strewn along the strip. Every number here is {@code placeholder} (D30).
 */
public final class SkylineLamps {

    /** Lamps along the strip at the {@code lamps} knob's top value; the knob uses the first ones. placeholder (D30) */
    public static final int MAX_LAMPS = 64;
    /** Dusk 0..1 below which no lamp is lit (daylight, or a bright winter afternoon). placeholder (D30) */
    public static final double FIRST_DUSK = 0.25;
    /** Dusk 0..1 by which every lamp is fully lit. placeholder (D30) */
    public static final double LAST_DUSK = 0.85;
    /** Dusk span over which one lamp fades up, so the round is a ripple and no lamp pops. placeholder (D30) */
    public static final double FADE = 0.12;
    /** Rows above the strip's foot (street level) of the lamp heads, lowest and highest. placeholder (D30) */
    static final int HEIGHT_MIN = 5;
    static final int HEIGHT_MAX = 9;

    private SkylineLamps() {
    }

    /** The lamp look of the match day: gas for a scene with no date. */
    public static StreetLamps.Look look(LocalDateTime kickOff) {
        return StreetLamps.shared().at(kickOff == null ? null : kickOff.toLocalDate());
    }

    /** Dusk 0..1 (0 daylight, 1 fully dark) of the match moment; 0 for a scene with no date. */
    public static double dusk(LocalDateTime kickOff, double matchSeconds, double latitude, double longitude) {
        if (kickOff == null) {
            return 0;
        }
        return Math.min(1, LightGrade.alpha(kickOff, matchSeconds, latitude, longitude, 0) / LightGrade.MAX_ALPHA);
    }

    /** Strip column of lamp {@code i}: even spacing over {@code width} with a fixed jitter of up to a third of a gap. */
    public static int column(int i, int width) {
        double gap = (double) width / MAX_LAMPS;
        double jitter = unit(VfxEvents.mix(0x1A4B5L + i)) - 0.5;
        return Math.floorMod((int) Math.round((i + 0.5 + jitter * 0.66) * gap), width);
    }

    /** As {@link #column(int, int)}, or the ground's own point when {@code points} is not null. */
    public static int column(int i, int width, GroundLamps.Points points) {
        return points == null ? column(i, width) : points.column(i, width);
    }

    /** As {@link #height(int)}, or the ground's own point when {@code points} is not null. */
    public static int height(int i, GroundLamps.Points points) {
        return points == null ? height(i) : points.height()[i];
    }

    /** Height (rows above the strip's foot) of lamp {@code i}'s head. */
    public static int height(int i) {
        return HEIGHT_MIN + (int) (unit(VfxEvents.mix(0x7C3E9L + i)) * (HEIGHT_MAX - HEIGHT_MIN + 1));
    }

    /**
     * How lit lamp {@code n} of {@code count} is, 0..1, at the given dusk. The lamplighter's round: lamp {@code n}
     * lights after the one before it (order along the strip, spread over {@link #FIRST_DUSK}..{@link #LAST_DUSK}).
     */
    public static double lit(int n, int count, double dusk) {
        if (count <= 0) {
            return 0;
        }
        double start = FIRST_DUSK + (LAST_DUSK - FIRST_DUSK - FADE) * (n + 0.5) / count;
        return Math.max(0, Math.min(1, (dusk - start) / FADE));
    }

    private static double unit(long bits) {
        return (bits >>> 11) * 0x1.0p-53;
    }
}

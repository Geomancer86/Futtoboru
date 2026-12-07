package com.rndmodgames.futtoboru.match.ecs;

import java.util.List;

import com.rndmodgames.futtoboru.match.ecs.pitch.Rect;

/**
 * ENG-SIGHT-a (MATCH_VIEWER_PLAN §3 row 15, MATCH_ERA_ATMOSPHERE §3.6, FUT-03 B-15): how far the men can see on the
 * day, an optional input of {@link EcsMatchInput}. Fog gives a visibility in metres; an exhibition night under the
 * lamps gives the unlit patches of the ground ({@code darkZone} rectangles, pitch metres, centre spot at 0, x along
 * the pitch). Perception reads it only through {@link #sightFactor}, which is 1 while {@link #EFFECT_WEIGHT} is 0, so
 * a match plays bit for bit as without it; ENG-SIGHT-b turns the weight on, with bands. Pure: no random draw, no
 * state.
 *
 * @param visibilityM how far a man sees through the fog, metres; {@link Double#POSITIVE_INFINITY} on a clear day
 * @param darkZones   the unlit patches of the ground and the minute each goes dark (0: from kick-off)
 */
public record Sight(double visibilityM, List<DarkZone> darkZones) {

    /**
     * Weight of the whole effect: 0 = sight changes nothing (ENG-SIGHT-a). placeholder (D30): ENG-SIGHT-b sets it, with
     * bands.
     */
    public static final double EFFECT_WEIGHT = 0.0;
    /** How much of a man's clarity fog takes at the edge of the visibility (and beyond). placeholder (D30) */
    public static final double FOG_LOSS = 0.8;
    /** How much of it a target standing in an unlit patch loses. placeholder (D30) */
    public static final double DARK_LOSS = 0.5;
    /** The least clarity a man keeps however thick the fog and dark (the ball is never lost entirely). placeholder */
    public static final double MIN_FACTOR = 0.1;

    /** A clear day with no lamps: nothing limits sight. */
    public static final Sight CLEAR = new Sight(Double.POSITIVE_INFINITY, List.of());

    /**
     * An unlit patch of the ground from a minute on.
     *
     * @param area       the patch, pitch metres
     * @param fromMinute the match minute it goes dark (0: from kick-off; a lamp failure: its minute)
     */
    public record DarkZone(Rect area, int fromMinute) {

        public DarkZone {
            if (area == null || fromMinute < 0) {
                throw new IllegalArgumentException("dark zone " + area + " from " + fromMinute);
            }
        }
    }

    public Sight {
        if (!(visibilityM > 0)) {
            throw new IllegalArgumentException("visibility " + visibilityM);
        }
        darkZones = darkZones == null ? List.of() : List.copyOf(darkZones);
    }

    /** True when nothing limits sight (no fog, no unlit patch). */
    public boolean clear() {
        return visibilityM == Double.POSITIVE_INFINITY && darkZones.isEmpty();
    }

    /** True when the day has fog. */
    public boolean foggy() {
        return visibilityM != Double.POSITIVE_INFINITY;
    }

    /**
     * How clearly an observer at (ox, oy) sees a target at (tx, ty) at match minute {@code minute}: 1 = as on a clear
     * day, falling with distance in fog and when the target stands in an unlit patch; perception divides its noise by
     * it. Exactly 1 while {@link #EFFECT_WEIGHT} is 0.
     */
    public double sightFactor(double ox, double oy, double tx, double ty, double minute) {
        return sightFactor(ox, oy, tx, ty, minute, EFFECT_WEIGHT);
    }

    /**
     * Test seam (ENG-SIGHT-a): {@link #sightFactor(double, double, double, double, double)} at effect weight
     * {@code weight} (0..1). Game code calls the one without a weight.
     */
    public double sightFactor(double ox, double oy, double tx, double ty, double minute, double weight) {
        if (weight == 0) {
            return 1.0;
        }
        double loss = 0;
        if (foggy()) {
            double dx = tx - ox;
            double dy = ty - oy;
            loss += FOG_LOSS * Math.min(1, Math.sqrt(dx * dx + dy * dy) / visibilityM);
        }
        if (dark(tx, ty, minute)) {
            loss += DARK_LOSS;
        }
        return Math.max(MIN_FACTOR, Math.min(1, 1 - weight * loss));
    }

    /** True when (x, y) lies in a patch that is dark at {@code minute}. */
    public boolean dark(double x, double y, double minute) {
        for (int k = 0; k < darkZones.size(); k++) {
            DarkZone z = darkZones.get(k);
            if (minute >= z.fromMinute() && z.area().contains(x, y)) {
                return true;
            }
        }
        return false;
    }
}

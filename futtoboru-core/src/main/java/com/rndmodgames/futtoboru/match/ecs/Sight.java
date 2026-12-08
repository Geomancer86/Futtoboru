package com.rndmodgames.futtoboru.match.ecs;

import java.util.List;

import com.rndmodgames.futtoboru.match.ecs.pitch.Rect;

/**
 * ENG-SIGHT-a/b (MATCH_VIEWER_PLAN §3 row 15, MATCH_ERA_ATMOSPHERE §3.6, FUT-03 B-15): how far the men can see on the
 * day, an optional input of {@link EcsMatchInput}. Fog gives a visibility in metres; an exhibition night under the
 * lamps gives the unlit patches of the ground ({@code darkZone} rectangles, pitch metres, centre spot at 0, x along
 * the pitch). Perception reads it only through {@link #sightFactor}: a man sees a far target in fog, or one standing in
 * an unlit patch, less clearly, so his beliefs about it are noisier (ENG-SIGHT-b) and a long ball into the murk is
 * aimed at where a man only seemed to be. A sight of {@link #weight} 0 is exactly 1 everywhere, so a match plays bit
 * for bit as without it (the neutrality proof, {@code SightNeutralityTest}). Pure: no random draw, no state.
 *
 * @param visibilityM how far a man sees through the fog, metres; {@link Double#POSITIVE_INFINITY} on a clear day
 * @param darkZones   the unlit patches of the ground and the minute each goes dark (0: from kick-off)
 * @param weight      weight of the whole effect, 0..1 ({@link #EFFECT_WEIGHT} in play; 0: sight changes nothing)
 * @param duskFromMinute ENG-SIGHT-c: the match minute the gloom of dusk begins (the sun past the darkness stop's
 *                    start elevation); {@link Double#POSITIVE_INFINITY}: the match ends in the light
 * @param duskFullMinute ENG-SIGHT-c: the minute the gloom is full (it rises evenly between the two); read only by the
 *                    sides' adaptation ({@code SightAdaptation}), not by perception (its noise is fog and lamps only)
 */
public record Sight(double visibilityM, List<DarkZone> darkZones, double weight, double duskFromMinute,
        double duskFullMinute) {

    /**
     * Weight of the whole effect in play: 0 = sight changes nothing (ENG-SIGHT-a), 1 = the losses below as they stand.
     * ENG-SIGHT-b turns it on at full weight and tunes the losses instead. placeholder (D30)
     */
    public static final double EFFECT_WEIGHT = 1.0;
    /**
     * How much of a man's clarity fog takes at the edge of the visibility (and beyond), growing with the square of the
     * distance (a man nearby is seen almost as on a clear day; one far off fades fast). In the thickest fog (80 m) a
     * mate 40 m off is read with ~1.3 times the noise of a clear day and a long ball to him weighs 0.75 of one
     * (perception feeds the choice, {@code OnBallRole}); 60 m off, ~2.3 times and 0.44. A rainy day's mist (~160 m)
     * costs a 40 m ball only ~6 %. ENG-SIGHT-b probe (24 matches, dry ground, only sight differing, against clear):
     * thick fog 95 long balls a match against 123, 20.2 % of them found against 22.7 %, ground passes found 39.2 %
     * against 37.2 %, goals 3.88 against 4.67. Linear in the distance it cost every wet day too much (E-20 draws
     * 21.2 %). placeholder (D30)
     */
    public static final double FOG_LOSS = 1.0;
    /** How much of it a target in an unlit patch loses (~1.7 times the noise of a lit one). placeholder (D30) */
    public static final double DARK_LOSS = 0.4;
    /**
     * The least clarity a man keeps however thick the fog and dark: the ball and the men are never lost entirely (at
     * most ~3.3 times the noise of a clear day). placeholder (D30)
     */
    public static final double MIN_FACTOR = 0.3;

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
        if (!(weight >= 0 && weight <= 1)) {
            throw new IllegalArgumentException("sight weight " + weight);
        }
        darkZones = darkZones == null ? List.of() : List.copyOf(darkZones);
        if (!(duskFromMinute >= 0) || !(duskFullMinute > duskFromMinute || duskFromMinute == Double.POSITIVE_INFINITY)) {
            throw new IllegalArgumentException("dusk " + duskFromMinute + ".." + duskFullMinute);
        }
    }

    /** A day without dusk in play, at effect weight {@code weight}. */
    public Sight(double visibilityM, List<DarkZone> darkZones, double weight) {
        this(visibilityM, darkZones, weight, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY);
    }

    /** The day's sight at the weight in play ({@link #EFFECT_WEIGHT}). */
    public Sight(double visibilityM, List<DarkZone> darkZones) {
        this(visibilityM, darkZones, EFFECT_WEIGHT);
    }

    /** Test seam (ENG-SIGHT-a/b): the same day at effect weight {@code w} (0: sight changes nothing). */
    public Sight withWeight(double w) {
        return new Sight(visibilityM, darkZones, w, duskFromMinute, duskFullMinute);
    }

    /**
     * ENG-SIGHT-c: the same day with the gloom of dusk rising from minute {@code from} to full at {@code full}
     * ({@code from} infinite: no dusk in play).
     */
    public Sight withDusk(double from, double full) {
        return new Sight(visibilityM, darkZones, weight, from, full);
    }

    /** ENG-SIGHT-c: true when the gloom of dusk falls before the match ends. */
    public boolean dusky() {
        return duskFromMinute != Double.POSITIVE_INFINITY;
    }

    /** ENG-SIGHT-c: the gloom of dusk at {@code minute}, 0 (light enough) .. 1 (full). */
    public double gloom(double minute) {
        if (!dusky() || minute <= duskFromMinute) {
            return 0;
        }
        return Math.min(1, (minute - duskFromMinute) / (duskFullMinute - duskFromMinute));
    }

    /**
     * ENG-SIGHT-c: the share (0..1) of a pitch of half-length {@code halfLength} and half-width {@code halfWidth}
     * that lies in an unlit patch at {@code minute} (the patches do not overlap: one grid cell each, run-merged).
     */
    public double darkShare(double minute, double halfLength, double halfWidth) {
        double area = 4 * halfLength * halfWidth;
        if (darkZones.isEmpty() || !(area > 0)) {
            return 0;
        }
        double dark = 0;
        for (int k = 0; k < darkZones.size(); k++) {
            DarkZone z = darkZones.get(k);
            if (minute >= z.fromMinute()) {
                Rect r = z.area();
                dark += (r.maxX() - r.minX()) * (r.maxY() - r.minY());
            }
        }
        return Math.min(1, dark / area);
    }

    /**
     * True when nothing limits sight (no fog, no unlit patch). ENG-SIGHT-c: dusk alone does not count (it moves the
     * sides' choices, not their perception; see {@link #dusky}).
     */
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
     * it. Exactly 1 while {@link #weight} is 0.
     */
    public double sightFactor(double ox, double oy, double tx, double ty, double minute) {
        return sightFactor(ox, oy, tx, ty, minute, weight);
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
            double r2 = (dx * dx + dy * dy) / (visibilityM * visibilityM);
            loss += FOG_LOSS * Math.min(1, r2);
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

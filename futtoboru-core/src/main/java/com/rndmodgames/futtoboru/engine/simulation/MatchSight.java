package com.rndmodgames.futtoboru.engine.simulation;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.ExhibitionPlan;
import com.rndmodgames.futtoboru.match.ecs.Sight;
import com.rndmodgames.futtoboru.match.ecs.pitch.Rect;
import com.rndmodgames.futtoboru.match.ecs.view.ExhibitionLamps;
import com.rndmodgames.futtoboru.match.ecs.view.ViewWeather;

/**
 * ENG-SIGHT-a: the ECS engine's {@link Sight} for a fixture, from what the game already decided: the fog of the day's
 * weather (the same thickness the viewer draws, {@link ViewWeather#fog}) and the unlit patches of an exhibition night
 * (its lamps as the viewer stands them, {@link ExhibitionLamps#set}, and a PARTIAL failure's lamps from their minute).
 * Pure: no random draw, so building it moves no stream. The numbers are placeholders (D30).
 */
public final class MatchSight {

    /** Visibility at fog thickness 1, metres: thickness 0.1 sees 400 m, the thickest fog (0.5) 80 m. placeholder */
    static final double FOG_VISIBILITY_M = 40.0;
    /** Side of the grid cells the ground is read in for unlit patches, metres. placeholder */
    static final double CELL_M = 8.0;

    private MatchSight() {
    }

    /** The sight of {@code fixture} on a pitch of {@code lengthM} by {@code widthM}. */
    public static Sight of(MatchFixture fixture, double lengthM, double widthM) {
        return of(fixture.weather(), fixture.exhibition(), lengthM, widthM);
    }

    /** The sight of a day with this weather and lamp plan (null: not an exhibition) on a pitch of this size. */
    public static Sight of(MatchWeather weather, ExhibitionPlan plan, double lengthM, double widthM) {
        double visibility = visibility(weather);
        List<Sight.DarkZone> zones = plan == null ? List.of() : darkZones(plan, lengthM / 2, widthM / 2);
        if (visibility == Double.POSITIVE_INFINITY && zones.isEmpty()) {
            return Sight.CLEAR;
        }
        return new Sight(visibility, zones);
    }

    /** How far a man sees in the day's fog, metres; infinite with no fog. */
    static double visibility(MatchWeather weather) {
        double fog = weather == null ? 0 : ViewWeather.fog(weather.wetness(), weather.surface());
        return fog > 0 ? FOG_VISIBILITY_M / fog : Double.POSITIVE_INFINITY;
    }

    /**
     * The unlit patches of an exhibition night: the grid cells whose centre no burning lamp reaches (its
     * {@link ExhibitionLamps.Spec#sightReach}, ENG-SIGHT-b), from kick-off with every lamp lit, and from a PARTIAL
     * failure's minute for the cells only its dark lamps lit. Cells next to each other along a row are merged into one
     * rectangle. A FLICKER
     * changes nothing (the lamps steady); a TOTAL ends the match ({@code abandonAtMinute}).
     */
    static List<Sight.DarkZone> darkZones(ExhibitionPlan plan, double halfLength, double halfWidth) {
        ExhibitionLamps lamps = new ExhibitionLamps();
        lamps.set(plan, halfLength, halfWidth);
        int n = lamps.size();
        boolean[] all = new boolean[n];
        boolean[] after = new boolean[n];
        boolean partial = plan.getFailure() == ExhibitionPlan.Failure.PARTIAL;
        for (int k = 0; k < n; k++) {
            all[k] = true;
            // the same lamp test as ExhibitionLamps.level
            after[k] = !(partial && (plan.getFailureLamps() >> (k % 31) & 1) != 0);
        }
        List<Sight.DarkZone> out = new ArrayList<>();
        int cols = Math.max(1, (int) Math.ceil(2 * halfLength / CELL_M));
        int rows = Math.max(1, (int) Math.ceil(2 * halfWidth / CELL_M));
        double cw = 2 * halfLength / cols;
        double rh = 2 * halfWidth / rows;
        double reach = lamps.spec().sightReach(); // ENG-SIGHT-b: not the drawn pool (reach)
        for (int r = 0; r < rows; r++) {
            double y0 = -halfWidth + r * rh;
            int runFrom = -1;
            int runMinute = -1;
            for (int c = 0; c <= cols; c++) {
                int minute = -1; // -1: lit all match
                if (c < cols) {
                    double cx = -halfLength + (c + 0.5) * cw;
                    double cy = y0 + 0.5 * rh;
                    if (!reached(lamps, all, reach, cx, cy)) {
                        minute = 0;
                    } else if (partial && !reached(lamps, after, reach, cx, cy)) {
                        minute = plan.getFailureMinute();
                    }
                }
                if (minute != runMinute) {
                    if (runMinute >= 0) {
                        out.add(new Sight.DarkZone(new Rect(-halfLength + runFrom * cw, -halfLength + c * cw, y0,
                                y0 + rh), runMinute));
                    }
                    runFrom = c;
                    runMinute = minute;
                }
            }
        }
        return out;
    }

    /** True when a lamp of {@code on} reaches (x, y) on the ground. */
    private static boolean reached(ExhibitionLamps lamps, boolean[] on, double reach, double x, double y) {
        for (int k = 0; k < lamps.size(); k++) {
            if (on[k]) {
                double dx = x - lamps.x(k);
                double dy = y - lamps.y(k);
                if (dx * dx + dy * dy <= reach * reach) {
                    return true;
                }
            }
        }
        return false;
    }
}

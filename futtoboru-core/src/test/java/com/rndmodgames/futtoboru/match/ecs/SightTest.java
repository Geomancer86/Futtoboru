package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.pitch.Rect;

/** ENG-SIGHT-a: {@link Sight#sightFactor} is 1 at weight 0 and falls with distance and darkness through the seam. */
class SightTest {

    /** Thick fog (80 m) and the east half of the pitch dark from kick-off, a corner from minute 30. */
    private static final Sight FOG_AND_DARK = new Sight(80, List.of(
            new Sight.DarkZone(new Rect(0, 52, -34, 34), 0),
            new Sight.DarkZone(new Rect(-52, -40, -34, -20), 30)));

    @Test
    void theEffectWeightIsZeroAndTheFactorIsExactlyOne() {
        assertEquals(0.0, Sight.EFFECT_WEIGHT);
        for (double tx = -52; tx <= 52; tx += 13) {
            for (double ty = -34; ty <= 34; ty += 17) {
                assertEquals(1.0, FOG_AND_DARK.sightFactor(-40, 0, tx, ty, 60), "at " + tx + "," + ty);
                assertEquals(1.0, FOG_AND_DARK.sightFactor(-40, 0, tx, ty, 60, 0.0));
            }
        }
        assertEquals(1.0, Sight.CLEAR.sightFactor(0, 0, 50, 30, 10, 1.0), "a clear day limits nothing");
    }

    @Test
    void itFallsWithDistanceInFog() {
        Sight fog = new Sight(80, List.of());
        double near = fog.sightFactor(0, 0, 5, 0, 10, 1.0);
        double mid = fog.sightFactor(0, 0, 40, 0, 10, 1.0);
        double far = fog.sightFactor(0, 0, 80, 0, 10, 1.0);
        assertTrue(1.0 > near && near > mid && mid > far, near + " " + mid + " " + far);
        assertEquals(1 - Sight.FOG_LOSS, far, 1e-12, "at the edge of the visibility");
        assertEquals(far, fog.sightFactor(0, 0, 200, 0, 10, 1.0), 1e-12, "no worse beyond it");
        assertTrue(fog.sightFactor(0, 0, 40, 0, 10, 0.5) > mid, "a smaller weight takes less");
    }

    @Test
    void itFallsWhenTheTargetStandsInTheDark() {
        Sight dark = new Sight(Double.POSITIVE_INFINITY, FOG_AND_DARK.darkZones());
        assertEquals(1.0, dark.sightFactor(-20, 0, -10, 0, 10, 1.0), "lit target");
        assertEquals(1 - Sight.DARK_LOSS, dark.sightFactor(-20, 0, 10, 0, 10, 1.0), 1e-12, "target in the dark");
        // the corner lamp fails at minute 30
        assertEquals(1.0, dark.sightFactor(0, 0, -45, -25, 29, 1.0));
        assertEquals(1 - Sight.DARK_LOSS, dark.sightFactor(0, 0, -45, -25, 30, 1.0), 1e-12);
        // fog and dark together, never below the floor
        assertEquals(Sight.MIN_FACTOR, FOG_AND_DARK.sightFactor(-52, 0, 52, 0, 10, 1.0), 1e-12);
    }

    @Test
    void clearAndNullAreNoLimit() {
        assertTrue(Sight.CLEAR.clear());
        assertFalse(FOG_AND_DARK.clear());
        assertTrue(new Sight(80, null).foggy());
        assertThrows(IllegalArgumentException.class, () -> new Sight(0, List.of()));
        EcsMatchInput in = new EcsMatchInput("s", new UniformPitch(Surface.DRY, 0));
        assertSame(Sight.CLEAR, in.sight());
        assertSame(Sight.CLEAR, in.withSight(null).sight());
        assertSame(FOG_AND_DARK, in.withSight(FOG_AND_DARK).withSlope(0.01).withAbandon(60)
                .withWind(EcsMatchInput.Wind.CALM, null).sight(), "every with- keeps the sight");
    }
}

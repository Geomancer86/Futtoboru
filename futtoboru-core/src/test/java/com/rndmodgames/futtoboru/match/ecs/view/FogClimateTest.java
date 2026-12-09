package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/** FUT-03 C-11 / E-07: fog v2 maths and the fog and smog data by town and month (view only). */
class FogClimateTest {

    private final FogClimate climate = FogClimate.shipped();

    @Test
    void everyClubTownHasASmokeLevel() {
        for (String id : GroundPlaces.clubIds()) {
            assertTrue(climate.towns().contains(id), "no smoke level for " + id);
        }
        assertEquals(GroundPlaces.clubIds(), climate.towns());
    }

    @Test
    void industrialTownsAreSmokierAndWinterIsFoggier() {
        assertTrue(climate.townSmoke("sheffield-wednesday") > climate.townSmoke("south-shore"));
        LocalDate dec = LocalDate.of(1889, 12, 14);
        LocalDate jul = LocalDate.of(1889, 7, 13);
        assertTrue(climate.chance("stoke", dec) > 4 * climate.chance("stoke", jul));
        assertTrue(climate.chance("stoke", dec) > climate.chance("old-carthusians", dec));
        assertTrue(climate.smog("stoke", dec) > climate.smog("old-carthusians", dec));
    }

    @Test
    void theSmokePeaksAroundEightyEightyAndEasesAfter() {
        assertTrue(climate.era(1888) >= climate.era(1880));
        assertTrue(climate.era(1888) > climate.era(1930));
        assertTrue(climate.era(1930) > climate.era(1956));
        assertTrue(climate.era(1965) < climate.era(1956) / 2, "after the 1956 Act");
        assertEquals(0, climate.smog("stoke", null));
    }

    @Test
    void theHazyDaysFollowTheChanceAndAreReproducible() {
        long seed = 12345;
        int hazy = 0;
        int days = 0;
        for (int d = 0; d < 365 * 20; d++) {
            LocalDate day = LocalDate.of(1885, 1, 1).plusDays(d);
            double a = climate.ambientFog("sheffield-wednesday", day, seed);
            assertEquals(a, climate.ambientFog("sheffield-wednesday", day, seed), "same day, same fog");
            assertTrue(a == 0 || a >= 0.15 && a <= 0.45, "thickness " + a);
            days++;
            hazy += a > 0 ? 1 : 0;
        }
        double share = hazy / (double) days;
        assertTrue(share > 0.01 && share < 0.12, "share of hazy days " + share);
        // none in a clean town in mid-summer 1970
        assertEquals(0, climate.ambientFog("old-carthusians", LocalDate.of(1970, 7, 4), seed), 0.0);
    }

    @Test
    void theSmogColourGoesFromMistToSulphurBrown() {
        assertEquals(FogClimate.MIST_RGB, FogClimate.colour(0));
        assertEquals(FogClimate.SMOG_RGB, FogClimate.colour(1));
        int mid = FogClimate.colour(0.5);
        assertTrue(ArtMath.red(mid) < ArtMath.red(FogClimate.MIST_RGB) && ArtMath.red(mid) > ArtMath.red(FogClimate.SMOG_RGB));
    }

    @Test
    void theHazeGrowsWithDepthAndNeverBecomesMud() {
        double span = 50;
        double near = FogPass.hazeAlpha(0.5, 0, span);
        double mid = FogPass.hazeAlpha(0.5, 25, span);
        double far = FogPass.hazeAlpha(0.5, 50, span);
        assertEquals(0, near, 1e-9);
        assertTrue(near < mid && mid < far);
        assertEquals(0.5 * 0.7 * 0.8, far, 0.01, "the far touchline holds 80 % of the haze");
        assertTrue(far <= FogPass.MAX_HAZE);
        assertEquals(0, FogPass.hazeAlpha(0, 30, span));
    }

    @Test
    void theBallAndTheNearestMenStayLegible() {
        for (double fog = 0.1; fog <= 1.0; fog += 0.1) {
            assertEquals(Math.min(fog, FogPass.FLOOR_ALPHA), FogPass.floorAlpha(fog, 0), 1e-9);
            assertEquals(Math.min(fog, FogPass.FLOOR_ALPHA), FogPass.floorAlpha(fog, FogPass.FLOOR_M), 1e-9);
            assertEquals(fog, FogPass.floorAlpha(fog, FogPass.FEATHER_M), 1e-9);
            double last = 0;
            for (double d = 0; d <= 30; d += 0.5) {
                double a = FogPass.floorAlpha(fog, d);
                assertTrue(a >= last - 1e-12 && a <= fog + 1e-12, "monotone and never above the fog");
                last = a;
            }
        }
    }

    @Test
    void theBanksBreatheAsAClosedFormOfTime() {
        double lo = 1;
        double hi = 0;
        for (double t = 0; t < 600; t += 1) {
            double b = FogPass.breath(7, 3, t);
            assertEquals(b, FogPass.breath(7, 3, t), 0.0, "no state");
            assertTrue(b >= 0.3 && b <= 1.0);
            lo = Math.min(lo, b);
            hi = Math.max(hi, b);
        }
        assertTrue(hi - lo > 0.2, "it actually breathes: " + lo + ".." + hi);
        assertTrue(Math.abs(FogPass.breath(7, 3, 10.0) - FogPass.breath(7, 3, 10.05)) < 0.05, "and slowly");
    }

    @Test
    void theFogKnobsGrowWithTheQualityLevel() {
        GraphicsQuality q = GraphicsQuality.load();
        q.select(GraphicsQuality.LOW);
        assertEquals(0, q.knob(FogPass.MODULE, "strips"));
        q.select(GraphicsQuality.ULTRA);
        assertTrue(q.knob(FogPass.MODULE, "strips") >= 12 && q.knob(FogPass.MODULE, "patches") >= 8);
    }
}

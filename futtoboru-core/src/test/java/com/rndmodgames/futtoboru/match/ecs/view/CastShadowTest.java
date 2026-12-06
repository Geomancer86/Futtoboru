package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.MatchSystems;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/** FUT-03 C-01/C-02/C-03: sun azimuth, the shadow quad on the ground through the camera, and the pass (view-only). */
class CastShadowTest {

    private static final LocalDateTime WINTER_3PM = LocalDateTime.of(1888, 12, 21, 15, 0);
    private static final LocalDateTime SEPTEMBER_3PM = LocalDateTime.of(1888, 9, 15, 15, 0);

    // ---- C-02: the sun -------------------------------------------------------------------------------------------

    @Test
    void aWinterAfternoonSunIsLowInTheSouthWest() {
        int day = WINTER_3PM.getDayOfYear();
        double e = LightGrade.sunElevation(day, 15, 53.75, -2.6);
        double a = LightGrade.sunAzimuth(day, 15, 53.75, -2.6);
        assertEquals(4.4, e, 0.6, "elevation at 3 pm, 21 Dec, 53.75 N");
        assertEquals(219, a, 2.0, "azimuth at 3 pm, 21 Dec, 53.75 N");
        assertEquals(e, LightGrade.elevationAt(WINTER_3PM, 0, Double.NaN, Double.NaN), 1e-12, "NaN = Lancashire");
        assertEquals(a, LightGrade.azimuthAt(WINTER_3PM, 0, Double.NaN, Double.NaN), 1e-12);
    }

    @Test
    void theSunIsSouthAtSolarNoonEastInTheMorningWestInTheAfternoon() {
        int day = 172;
        // solar noon at 2.6 W is about 12:10 GMT (longitude 10.4 min, equation of time about -2 min in June)
        assertEquals(180, LightGrade.sunAzimuth(day, 12 + 12 / 60.0, 53.75, -2.6), 3);
        assertTrue(LightGrade.sunAzimuth(day, 9, 53.75, -2.6) < 150);
        assertTrue(LightGrade.sunAzimuth(day, 16, 53.75, -2.6) > 210);
        double a = LightGrade.sunAzimuth(10, 23.9, 53.75, -2.6);
        assertTrue(a >= 0 && a < 360, "wrapped into 0..360: " + a);
    }

    @Test
    void theShadowFallsAwayFromTheSunOnThePitchAxes() {
        double[] d = new double[2];
        // +x points east: a sun due south throws the shadow north, which is +y (90 degrees anticlockwise of east)
        CastShadow.sunDirection(180, 90, d);
        assertEquals(0, d[0], 1e-9);
        assertEquals(1, d[1], 1e-9);
        // a sun in the west throws it east, along +x
        CastShadow.sunDirection(270, 90, d);
        assertEquals(1, d[0], 1e-9);
        assertEquals(0, d[1], 1e-9);
        // the 3 pm winter sun on a north-facing pitch (+x = east): north-east, so +x and +y
        CastShadow.sunDirection(219, 90, d);
        assertTrue(d[0] > 0 && d[1] > 0);
        assertEquals(1, Math.hypot(d[0], d[1]), 1e-9);
    }

    @Test
    void theThrowIsClampedAndFollowsTheElevation() {
        double h = 1.75;
        assertEquals(CastShadow.LEN_MAX * h, CastShadow.sunThrow(h, 4.4), 1e-9, "winter throw clamped to 3.5 h");
        assertTrue(h / Math.tan(Math.toRadians(4.4)) > 22, "unclamped it would be about 22.7 m");
        assertEquals(h / Math.tan(Math.toRadians(30)), CastShadow.sunThrow(h, 30), 1e-9);
        assertEquals(h / Math.tan(Math.toRadians(60)), CastShadow.sunThrow(h, 60), 1e-9);
        assertEquals(CastShadow.LEN_MAX * h, CastShadow.sunThrow(h, -3), 1e-9, "below the horizon: clamped, not NaN");
    }

    @Test
    void sunStrengthFadesWithElevationOvercastAndDusk() {
        assertEquals(CastShadow.A_MAX, CastShadow.sunStrength(40, 0, 0), 1e-12);
        assertEquals(0, CastShadow.sunStrength(-1, 0, 0), 1e-12);
        assertEquals(0, CastShadow.sunStrength(40, 1, 0), 1e-12, "grey day: no cast shadow");
        assertEquals(0, CastShadow.sunStrength(40, 0, 1), 1e-12);
        assertTrue(CastShadow.sunStrength(4.4, 0, 0) < CastShadow.sunStrength(9, 0, 0));
        assertEquals(1, CastShadow.overcast(ViewWeather.Kind.RAIN, 0));
        assertEquals(1, CastShadow.overcast(ViewWeather.Kind.CLEAR, 0.3));
        assertEquals(0, CastShadow.overcast(ViewWeather.Kind.CLEAR, 0.1));
        // the contact ellipse is kept and fades by at most CONTACT_DIM
        assertEquals(0.5f, CastShadow.contactAlpha(0.5f, 0), 1e-6);
        assertEquals(0.25f, CastShadow.contactAlpha(0.5f, CastShadow.A_MAX), 1e-6);
        assertEquals(0.25f, CastShadow.contactAlpha(0.5f, 5), 1e-6);
    }

    @Test
    void theGroundBearingIsAStablePlaceholderPerSeed() {
        double a = CastShadow.groundBearing(42);
        assertEquals(a, CastShadow.groundBearing(42));
        assertNotEquals(a, CastShadow.groundBearing(43));
        for (long seed = -50; seed < 50; seed++) {
            double b = CastShadow.groundBearing(seed);
            assertTrue(b >= 0 && b < 360, "bearing " + b);
        }
        ViewFrame frame = new ViewFrame(GraphicsQuality.load());
        assertEquals(CastShadow.groundBearing(frame.groundSeed()), frame.groundBearing());
        frame.setGroundBearing(12.5);
        assertEquals(12.5, frame.groundBearing());
    }

    @Test
    void everyClubHasATown() throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("gamedata/core/clubs.json")) {
            JsonValue clubs = new JsonReader().parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            for (JsonValue c = clubs.child; c != null; c = c.next) {
                String id = c.getString("id");
                double lat = GroundPlaces.latitude(id);
                assertTrue(lat > 50 && lat < 59, id + " latitude " + lat);
                assertTrue(GroundPlaces.longitude(id) > -7 && GroundPlaces.longitude(id) < 2, id);
            }
        }
        assertTrue(Double.isNaN(GroundPlaces.latitude("nowhere")));
        assertTrue(Double.isNaN(GroundPlaces.latitude(null)));
    }

    // ---- C-01: the quad --------------------------------------------------------------------------------------------

    @Test
    void theQuadIsBaseAcrossTheFeetAndTopAlongTheLight() {
        double[] c = new double[8];
        CastShadow.corners(10, 5, -0.2, 0.3, 0, 1, 2, 1, c);
        // base perpendicular to +y and pointing +x (screen right): B0 left, B1 right
        assertArrayEquals(new double[] { 9.8, 5, 9.8, 7, 10.3, 7, 10.3, 5 }, c);
        // a shadow thrown toward the camera keeps its base left to right
        CastShadow.corners(0, 0, -0.5, 0.5, 0, -1, 1, 1, c);
        assertTrue(c[0] < c[6], "B0 left of B1");
        // a point light widens the head end
        CastShadow.corners(0, 0, -0.5, 0.5, 1, 0, 1, 2, c);
        assertEquals(2, Math.abs(c[5] - c[3]), 1e-9);
        assertEquals(1, Math.abs(c[7] - c[1]), 1e-9);
    }

    @Test
    void groundCornersProjectLikeThePitchLines() {
        ViewCamera cam = new ViewFrame(GraphicsQuality.load()).viewCamera();
        cam.resize(1280, 720);
        double[] c = new double[8];
        CastShadow.corners(0, 0, -0.3, 0.3, 0, 1, 6, 1, c); // thrown 6 m away from the camera
        double baseW = cam.screenX(c[6], c[7]) - cam.screenX(c[0], c[1]);
        double topW = cam.screenX(c[4], c[5]) - cam.screenX(c[2], c[3]);
        assertTrue(topW < baseW, "the far end is narrower: " + topW + " < " + baseW);
        double feetY = cam.screenY(c[1], 0);
        double headY = cam.screenY(c[3], 0);
        assertNotEquals(feetY, headY);
        // compressed by height / depth: 6 m of ground away from the camera spans fewer rows than 6 m across
        assertTrue(Math.abs(headY - feetY) < cam.scale(3) * 6, "foreshortened");
        // and the man standing there is taller on screen than his shadow is long
        assertTrue(Math.abs(headY - feetY) < cam.scale(0) * 1.75 * 3.5);
    }

    @Test
    void theStrongestLightsArePickedAndCapped() {
        CastShadow.Lights lights = new CastShadow.Lights();
        lights.addSun(0, 1, 30, 0.2);
        lights.addPoint(0, 0, 10, 1, 40, 1); // right on top: strongest
        lights.addPoint(30, 0, 10, 1, 40, 1); // further: weaker
        lights.addPoint(0, 0, 10, 1, 40, 0); // daytime lamp: not registered
        assertEquals(3, lights.size());
        int[] index = new int[4];
        double[] alpha = new double[4];
        assertEquals(1, lights.pick(0, 0, 1, index, alpha));
        assertEquals(1, index[0], "the lamp overhead");
        assertEquals(0, lights.pick(0, 0, 0, index, alpha), "quality low: none");
        int n = lights.pick(0, 0, 4, index, alpha);
        assertEquals(3, n);
        assertTrue(alpha[0] >= alpha[1] && alpha[1] >= alpha[2]);
        assertTrue(alpha[0] + alpha[1] + alpha[2] <= CastShadow.A_MAX + 1e-9, "all together at most A_MAX");
        double[] ray = new double[4];
        assertTrue(lights.throwOf(2, 10, 0, 1.75, ray));
        assertEquals(-1, ray[0], 1e-9, "away from the lamp");
        assertTrue(ray[3] > 1, "widened");
        CastShadow.Lights low = new CastShadow.Lights();
        low.addPoint(0, 0, 1, 1, 10, 1);
        assertFalse(low.throwOf(0, 3, 0, 1.75, ray), "a lamp below the head throws nothing");
    }

    // ---- the pass ---------------------------------------------------------------------------------------------------

    private static MatchViewer daylit(MatchWorld w, LocalDateTime kickOff) {
        MatchViewer v = ViewPassesTest.viewer(w);
        v.view().setDaylight(kickOff, Double.NaN, Double.NaN);
        return v;
    }

    @Test
    void theSunThrowsOneShadowPerManAndLeavesTheSimulationAlone() {
        MatchWorld w = ViewPassesTest.world();
        MatchViewer v = daylit(w, SEPTEMBER_3PM);
        long hash = w.stateHash();
        w.draw(0.0);
        assertEquals(hash, w.stateHash(), "view only");
        ShadowPass shadows = w.engine().getSystem(ShadowPass.class);
        assertEquals(26, shadows.count(), "contact ellipses kept, one per actor");
        assertEquals(25, shadows.castCount(), "22 men and 3 officials, one sun each (the ball is on the ground)");
        assertTrue(shadows.sunElevation() > 20, "a September afternoon");
        for (int i = 0; i < shadows.castCount(); i++) {
            assertTrue(shadows.cast(i, 9) < shadows.cast(i, 8), "fades toward the head");
            assertTrue(shadows.cast(i, 8) <= CastShadow.A_MAX + 1e-6);
        }
        float faintest = 1;
        for (int i = 0; i < shadows.count(); i++) {
            faintest = Math.min(faintest, shadows.quad(i, 4));
        }
        assertTrue(faintest < ShadowPass.PERSON_ALPHA && faintest >= ShadowPass.PERSON_ALPHA - CastShadow.CONTACT_DIM,
                "the contact ellipse dims under a cast shadow but stays: " + faintest);
        // the ball climbs: its drop shadow stays (same count) and a faint cast ellipse joins
        for (int i = 0; i < 20 && ViewPassesTest.ball(w).z < 1; i++) {
            v.frame(1.0 / 60);
        }
        assertTrue(ViewPassesTest.ball(w).z > ShadowPass.BALL_CAST_MIN_Z);
        assertEquals(26, shadows.count());
        assertEquals(26, shadows.castCount(), "plus the ball's cast shadow");
    }

    @Test
    void noCastShadowsOnAGreyDayAtLowQualityOrWithNoDate() {
        MatchWorld rainy = new MatchWorld(new PhysicsParams(), new UniformPitch(Surface.DRY, PitchConditions.RAIN),
                RandomSource.seeded(1888L).fork("match:view"));
        MatchSystems.installSimulation(rainy);
        for (int i = 0; i < 22; i++) {
            rainy.spawn(i < 11 ? SpawnRole.HOME_PLAYER : SpawnRole.AWAY_PLAYER);
        }
        rainy.spawn(SpawnRole.BALL).add(BallComponent.atRest(0, 0, rainy.params().ballDryMassKg));
        MatchViewer v = daylit(rainy, SEPTEMBER_3PM);
        v.frame(1.0 / 60);
        ShadowPass shadows = rainy.engine().getSystem(ShadowPass.class);
        assertEquals(0, shadows.castCount(), "rain: overcast");
        assertEquals(23, shadows.count(), "contact shadows stay");

        MatchWorld w = ViewPassesTest.world();
        MatchViewer low = daylit(w, SEPTEMBER_3PM);
        low.view().quality().select(GraphicsQuality.LOW);
        low.frame(1.0 / 60);
        assertEquals(0, w.engine().getSystem(ShadowPass.class).castCount(), "low: contact only");
        low.view().quality().select(GraphicsQuality.ULTRA);
        low.frame(1.0 / 60);
        assertTrue(w.engine().getSystem(ShadowPass.class).castCount() >= 25, "ultra: the sun (lamps later)");

        MatchWorld undated = ViewPassesTest.world();
        ViewPassesTest.viewer(undated).frame(1.0 / 60);
        assertEquals(0, undated.engine().getSystem(ShadowPass.class).castCount(), "a scene with no date: no sun");
        assertTrue(Double.isNaN(undated.engine().getSystem(ShadowPass.class).sunAzimuth()));
    }

    @Test
    void aDecemberKickOffHasALowSouthWestSun() {
        MatchWorld w = ViewPassesTest.world();
        daylit(w, WINTER_3PM);
        w.draw(0.0);
        ShadowPass shadows = w.engine().getSystem(ShadowPass.class);
        assertEquals(219, shadows.sunAzimuth(), 2.5);
        assertTrue(shadows.castCount() > 0, "low sun at kick-off still casts");
        assertTrue(shadows.sunElevation() < 6);
    }

    private static void assertArrayEquals(double[] expected, double[] actual) {
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], actual[i], 1e-9, "index " + i);
        }
    }
}

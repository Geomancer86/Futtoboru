package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.MatchSystems;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallSystem;
import com.rndmodgames.futtoboru.ui.gfx.ArtGuard;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;

/**
 * E-21b draw passes, headless: camera follow, skyline smoke, shadows, depth-sorted actors, the state hash untouched
 * with every pass on (stand-in players included), headless runs never ask for art, and the art loads under
 * {@link NoGl} onto one atlas page.
 */
@Tag("slow") // D111: 2.5 s, over the 2 s of a per-merge test
class ViewPassesTest {

    @AfterEach
    void reset() {
        ArtGuard.forbid(false);
    }

    /** 22 players, a lofted ball, three officials. */
    static MatchWorld world() {
        MatchWorld w = new MatchWorld(new PhysicsParams(), new UniformPitch(Surface.DRY, PitchConditions.DAMP),
                RandomSource.seeded(1888L).fork("match:view"));
        MatchSystems.installSimulation(w);
        for (int i = 0; i < 22; i++) {
            w.spawn(i < 11 ? SpawnRole.HOME_PLAYER : SpawnRole.AWAY_PLAYER);
        }
        BallComponent b = BallComponent.atRest(0, 0, w.params().ballDryMassKg);
        w.spawn(SpawnRole.BALL).add(b);
        for (int i = 0; i < 3; i++) {
            w.spawn(SpawnRole.OFFICIAL);
        }
        w.engine().getSystem(BallSystem.class).physics().kick(b, 9.0, Math.toRadians(35), Math.toRadians(15), 3);
        return w;
    }

    static MatchViewer viewer(MatchWorld w) {
        ViewFrame frame = new ViewFrame(GraphicsQuality.load());
        MatchViewer v = new MatchViewer(w, frame, new ViewerClock(w.tickSeconds(), 16, 60, 1.0, () -> 0L),
                new StandInPlayers(w, frame.pitch().halfLength(), frame.pitch().halfWidth()));
        v.view().viewCamera().resize(1280, 720);
        return v;
    }

    static BallComponent ball(MatchWorld w) {
        return w.engine().getEntities().get(22).getComponent(BallComponent.class);
    }

    @Test
    void everyPassWithStandInsLeavesTheSimulationAlone() {
        MatchWorld headless = world();
        headless.runTicks(300);
        MatchWorld viewed = world();
        MatchViewer v = viewer(viewed);
        viewed.setDrawGuard(true);
        ArtGuard.forbid(true); // headless (no batch): no pass may ask for art
        // F-02: the goal moment, camera shake, name labels and a pointer over the view are all on, and still read-only
        v.view().setNames(new ActorLabels.Names() {
            public String surname(int team, int slot) {
                return "Name" + slot;
            }

            public String position(int team, int slot) {
                return "Half Back";
            }
        });
        v.view().setPointer(300, 200);
        while (viewed.tickCount() < 300) {
            if (viewed.tickCount() == 120) {
                v.view().moment().onEvent(new com.rndmodgames.futtoboru.match.ecs.events.MatchEvent(120, 4,
                        com.rndmodgames.futtoboru.match.ecs.events.MatchEventType.GOAL,
                        com.rndmodgames.futtoboru.match.ecs.pitch.Team.HOME, 5, -1, 55, 0, 0), v.view().viewSeconds(),
                        v.view().shake());
            }
            v.frame(1.0 / 60);
        }
        assertEquals(300, viewed.tickCount());
        assertEquals(headless.stateHash(), viewed.stateHash());
        assertEquals(26, v.interpolation().size(), "ball, 22 stand-ins and 3 officials have view transforms");
    }

    @Test
    void cameraFollowsTheBall() {
        MatchWorld w = world();
        MatchViewer v = viewer(w);
        v.frame(1.0 / 60);
        ViewCamera cam = v.view().viewCamera();
        assertEquals(0, cam.x(), 0.5, "snapped to the ball at kick-off");
        for (int i = 0; i < 180; i++) {
            v.frame(1.0 / 60);
        }
        BallComponent b = ball(w);
        assertTrue(b.x > 5, "the ball travelled: " + b.x);
        assertTrue(cam.x() > 2 && cam.x() <= b.x + CameraDirector.LEAD_M + 0.5, "camera moved toward the ball: " + cam.x() + " vs " + b.x);
    }

    @Test
    void actorsAreSortedFarToNearWithGoalsAndFlags() {
        MatchWorld w = world();
        MatchViewer v = viewer(w);
        for (int i = 0; i < 20; i++) {
            v.frame(1.0 / 60);
        }
        ActorPass actors = w.engine().getSystem(ActorPass.class);
        int up = actors.overheadBall() != null ? 1 : 0; // VIEW-OVERHEAD: a lofted ball leaves the sort
        assertEquals(26 + 8 + 2 - up, actors.size(), "26 actors, 4 posts, 4 corner flags, 2 trainers");
        double lastY = Double.POSITIVE_INFINITY;
        int balls = 0;
        for (int i = 0; i < actors.size(); i++) {
            ViewTransform t = actors.transformAt(i);
            if (t != null) {
                assertTrue(t.y <= lastY + 1e-6, "far (larger y) first");
                lastY = t.y;
                balls += actors.kindAt(i) == ActorPass.BALL ? 1 : 0;
            }
        }
        assertEquals(1, balls + up);
    }

    /** VIEW-OVERHEAD: a ball at 3 m leaves the depth sort for the overhead pass; a ball at 0.2 m stays in it. */
    @Test
    void aHighBallIsDrawnOverheadAndALowBallInTheDepthSort() {
        assertTrue(ActorPass.overhead(3.0));
        assertTrue(!ActorPass.overhead(0.2));
        for (double z : new double[] { 3.0, 0.2 }) {
            MatchWorld w = new MatchWorld(new PhysicsParams(), new UniformPitch(Surface.DRY, PitchConditions.DAMP),
                    RandomSource.seeded(1888L).fork("match:view"));
            MatchSystems.installSimulation(w);
            for (int i = 0; i < 22; i++) {
                w.spawn(i < 11 ? SpawnRole.HOME_PLAYER : SpawnRole.AWAY_PLAYER);
            }
            BallComponent b = BallComponent.atRest(0, 0, w.params().ballDryMassKg);
            b.z = z;
            w.spawn(SpawnRole.BALL).add(b);
            MatchViewer v = viewer(w);
            long hash = w.stateHash();
            w.draw(0.0); // before the first tick the view shows the state as it is
            assertEquals(hash, w.stateHash(), "view only");
            ActorPass actors = w.engine().getSystem(ActorPass.class);
            OverheadPass overhead = w.engine().getSystem(OverheadPass.class);
            int balls = 0;
            for (int i = 0; i < actors.size(); i++) {
                balls += actors.kindAt(i) == ActorPass.BALL ? 1 : 0;
            }
            int shadow = ballShadow(v);
            assertTrue(w.engine().getSystem(ShadowPass.class).quad(shadow, 2) > 0, "the shadow stays on the ground");
            if (z > 2) {
                assertEquals(0, balls, "a 3 m ball is not in the depth sort");
                assertNotNull(actors.overheadBall());
                assertTrue(overhead.drewBall());
            } else {
                assertEquals(1, balls, "a 0.2 m ball sorts with the actors");
                assertTrue(actors.overheadBall() == null);
                assertTrue(!overhead.drewBall());
            }
        }
        assertTrue(SystemPriority.DRAW_ACTORS < SystemPriority.DRAW_OVERHEAD
                && SystemPriority.DRAW_OVERHEAD < SystemPriority.DRAW_VFX
                && SystemPriority.DRAW_OVERHEAD < SystemPriority.DRAW_GRADE, "after the actors; VFX and dusk over it");
    }

    @Test
    void ballShadowShrinksAndFadesWithHeight() {
        MatchWorld w = world();
        MatchViewer v = viewer(w);
        ShadowPass shadows = w.engine().getSystem(ShadowPass.class);
        v.frame(1.0 / 60);
        int ballIndex = ballShadow(v);
        float groundWidth = shadows.quad(ballIndex, 2);
        float groundAlpha = shadows.quad(ballIndex, 4);
        double topZ = 0;
        float topWidth = groundWidth;
        float topAlpha = groundAlpha;
        for (int i = 0; i < 90; i++) {
            v.frame(1.0 / 60);
            double z = ball(w).z;
            if (z > topZ) {
                topZ = z;
                topWidth = shadows.quad(ballIndex, 2);
                topAlpha = shadows.quad(ballIndex, 4);
            }
        }
        assertTrue(topZ > 3, "the ball climbed: " + topZ);
        assertTrue(topWidth < groundWidth, topWidth + " < " + groundWidth);
        assertTrue(topAlpha < groundAlpha);
        assertEquals(26, shadows.count());
        v.view().quality().switches().setModule(ShadowPass.MODULE, false);
        v.frame(1.0 / 60);
        assertEquals(0, shadows.count(), "module off: no shadows");
    }

    /** Index of the ball among the shadow quads (the ball's pose source comes first). */
    private static int ballShadow(MatchViewer v) {
        for (int i = 0; i < v.interpolation().size(); i++) {
            if (v.interpolation().get(i).entity.getComponent(BallComponent.class) != null) {
                return i;
            }
        }
        throw new AssertionError("no ball");
    }

    @Test
    void smokeDriftComesFromTheCosmeticSourceOnly() {
        MatchWorld a = world();
        MatchWorld b = world();
        MatchViewer va = viewer(a);
        MatchViewer vb = viewer(b);
        vb.view().reseedCosmetic(99);
        SkylinePass sa = a.engine().getSystem(SkylinePass.class);
        SkylinePass sb = b.engine().getSystem(SkylinePass.class);
        boolean differed = false;
        for (int i = 0; i < 1200; i++) {
            va.frame(1.0 / 60);
            vb.frame(1.0 / 60);
            differed |= Math.abs(sa.drift() - sb.drift()) > 1e-6;
        }
        assertTrue(differed, "another cosmetic seed, other gusts");
        assertEquals(a.stateHash(), b.stateHash(), "the match does not care");
    }

    private static MatchWorld wetWorld(Surface surface, double wetness) {
        MatchWorld w = new MatchWorld(new PhysicsParams(), new UniformPitch(surface, wetness),
                RandomSource.seeded(1888L).fork("match:view"));
        MatchSystems.installSimulation(w);
        w.spawn(SpawnRole.BALL).add(BallComponent.atRest(0, 0, w.params().ballDryMassKg));
        return w;
    }

    @Test
    void weatherFollowsTheMatchInputAndNeverTouchesTheState() {
        MatchWorld headless = wetWorld(Surface.MUDDY, PitchConditions.WATERLOGGED);
        headless.runTicks(200);
        MatchWorld wet = wetWorld(Surface.MUDDY, PitchConditions.WATERLOGGED);
        MatchViewer v = viewer(wet);
        v.view().reseedCosmetic(7);
        wet.setDrawGuard(true);
        ArtGuard.forbid(true);
        while (wet.tickCount() < 200) {
            v.frame(1.0 / 60);
        }
        WeatherPass rain = wet.engine().getSystem(WeatherPass.class);
        FogPass fog = wet.engine().getSystem(FogPass.class);
        assertEquals(ViewWeather.Kind.HEAVY, rain.kind());
        assertTrue(rain.particles() > 100, "heavy rain falls: " + rain.particles());
        assertTrue(fog.tintAlpha() > 0.2f && fog.fog() > 0, "overcast and misty");
        assertEquals(headless.stateHash(), wet.stateHash(), "weather is drawing only");

        MatchWorld dry = wetWorld(Surface.DRY, PitchConditions.DRY);
        MatchViewer vd = viewer(dry);
        for (int i = 0; i < 60; i++) {
            vd.frame(1.0 / 60);
        }
        assertEquals(0, dry.engine().getSystem(WeatherPass.class).particles());
        assertEquals(0f, dry.engine().getSystem(FogPass.class).tintAlpha());
        assertEquals(ViewWeather.Kind.SNOW, ViewWeather.of(0, Surface.FROZEN));
        assertTrue(ViewWeather.mud(0.8, 5400) > ViewWeather.mud(0.8, 0), "mud builds over the match");
        assertEquals(0, ViewWeather.mud(0, 5400));
    }

    @Test
    void artLoadsOnOnePageAndNeverInsideATick() {
        NoGl.install();
        try {
            ViewFrame frame = new ViewFrame(GraphicsQuality.load());
            ViewArt art = frame.art();
            assertNotNull(art.pitch());
            assertSame(art.white().getTexture(), art.pitch().getTexture(), "pitch on the white piece's page");
            assertSame(art.white().getTexture(), art.skyline().getTexture());
            assertSame(art.white().getTexture(), art.ball(3).getTexture());
            assertEquals(1, art.atlas().pages().size());
            assertEquals(art.pitchArt().width, art.pitch().getRegionWidth());
            frame.disposeArt();
            ArtGuard.enterSimulation();
            try {
                assertThrows(IllegalStateException.class, frame::art);
            } finally {
                ArtGuard.exitSimulation();
            }
        } finally {
            NoGl.uninstall();
        }
    }
}

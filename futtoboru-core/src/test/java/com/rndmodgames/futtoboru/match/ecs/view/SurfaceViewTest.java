package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.ui.gfx.ArtGuard;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/**
 * VIEW-SURFACE (E-21g/h), headless: wear that builds faster on wet ground and repeats, prints in snow and mud, a
 * splash when the ball lands in a puddle, cloud shadows from the match seed, fixed buffers, every effect off at low,
 * and an A/A run of two whole viewers that draw the same and leave the match alone.
 */
@Tag("slow") // D111: 5 s, over the 2 s of a per-merge test
class SurfaceViewTest {

    private static final LocalDateTime DECEMBER = LocalDateTime.of(1888, 12, 22, 14, 30);

    @AfterEach
    void reset() {
        ArtGuard.forbid(false);
    }

    /** A bare world (no simulation systems: positions are set by hand) with a few men and the marks pass. */
    private static final class Rig {
        final MatchWorld w;
        final ViewFrame frame = new ViewFrame(GraphicsQuality.load());
        final BodyComponent[] men;
        final BallComponent ball;
        final InterpolationPass interpolation;
        final MarksPass marks;
        final VfxEventPass events;
        long fakeTick;

        Rig(Surface surface, double wetness, int count) {
            w = new MatchWorld(new PhysicsParams(), new UniformPitch(surface, wetness),
                    RandomSource.seeded(1888L).fork("match:surface"));
            men = new BodyComponent[count];
            for (int i = 0; i < count; i++) {
                Entity e = w.spawn(SpawnRole.HOME_PLAYER);
                men[i] = new BodyComponent(Team.HOME, 1 + i, 0.4, 75, 0, 0, 0);
                e.add(men[i]);
            }
            ball = BallComponent.atRest(0, 0, w.params().ballDryMassKg);
            w.spawn(SpawnRole.BALL).add(ball);
            interpolation = w.addDrawPass(new InterpolationPass(w, new BodyPose(), new BallPose()));
            events = w.addDrawPass(new VfxEventPass(frame, interpolation));
            marks = w.addDrawPass(new MarksPass(frame, interpolation));
            frame.setWetness(wetness);
            frame.setSurface(surface);
        }

        /** One capture at a match clock of {@code matchSeconds}, then a marks update of {@code dt}. */
        void step(double matchSeconds, double dt) {
            w.tick();
            fakeTick = Math.round(matchSeconds / w.tickSeconds());
            frame.setTickSeconds(w.tickSeconds());
            frame.begin(1.0 / 60, 1.0, fakeTick);
            interpolation.draw(frame);
            marks.update(dt);
        }

        /**
         * Plays to {@code minutes}: two men roam each goalmouth box and one the centre circle on a fixed walk (no
         * random source), one update every half second.
         */
        void play(double minutes) {
            double hl = frame.pitch().halfLength();
            double dt = 0.5;
            for (double t = 0; t < minutes * 60; t += dt) {
                for (int i = 0; i < men.length; i++) {
                    double phase = t * (0.11 + 0.017 * i) + i * 1.7;
                    double wobble = Math.sin(t * (0.07 + 0.01 * i) + i);
                    if (i == men.length - 1) {
                        men[i].x = 7 * Math.sin(phase);
                        men[i].y = 7 * Math.cos(phase * 1.3);
                    } else {
                        double end = i % 2 == 0 ? 1 : -1;
                        men[i].x = end * (hl - 4 - 4 * (0.5 + 0.5 * wobble));
                        men[i].y = 9 * Math.sin(phase);
                    }
                }
                step(t, dt);
            }
        }

        double goalmouth() {
            return marks.wearAround(frame.pitch().halfLength() - 6, 0, 2);
        }
    }

    // ---- wear -----------------------------------------------------------------------------------------------------

    @Test
    void wetAndHeavyGroundWearsFaster() {
        double dry = MarksPass.wearScale(0, Surface.DRY);
        double wet = MarksPass.wearScale(PitchConditions.RAIN, Surface.WET);
        double heavy = MarksPass.wearScale(PitchConditions.WATERLOGGED, Surface.MUDDY);
        assertEquals(1.0, dry, 1e-9);
        assertTrue(wet > dry && heavy > wet, dry + " < " + wet + " < " + heavy);
    }

    @Test
    void byThe80thMinuteOfAWetDecemberMatchTheGoalmouthsAreMud() {
        Rig wet20 = new Rig(Surface.WET, PitchConditions.RAIN, 3);
        wet20.frame.setDaylight(DECEMBER, Double.NaN, Double.NaN);
        wet20.play(20);
        Rig dry20 = new Rig(Surface.DRY, PitchConditions.DRY, 3);
        dry20.play(20);
        Rig wet80 = new Rig(Surface.WET, PitchConditions.RAIN, 3);
        wet80.play(80);
        double early = wet20.goalmouth();
        double late = wet80.goalmouth();
        assertTrue(late > early, "wear builds over the match: " + early + " -> " + late);
        assertTrue(late > 0.8, "goalmouth mud by the 80th minute: " + late);
        assertTrue(early > dry20.goalmouth() * 1.3, "wet ground wears faster than dry: " + early + " vs "
                + dry20.goalmouth());
        assertTrue(late > 3 * wet80.marks.wearAround(0, 25, 5), "the goalmouth wears more than the touchline");
    }

    @Test
    void wearIsTheSameEveryRun() {
        Rig a = new Rig(Surface.MUDDY, 0.7, 5);
        Rig b = new Rig(Surface.MUDDY, 0.7, 5);
        a.play(15);
        b.play(15);
        assertTrue(a.marks.wearTotal() > 0);
        assertEquals(a.marks.wearTotal(), b.marks.wearTotal(), "same match, same wear");
        assertEquals(a.marks.puddleTotal(), b.marks.puddleTotal(), "same match, same puddles");
        assertEquals(a.marks.decals(), b.marks.decals());
    }

    // ---- prints ---------------------------------------------------------------------------------------------------

    private static int count(MarksPass marks, int kind) {
        int n = 0;
        for (int k = 0; k < marks.decals(); k++) {
            n += marks.decalKind(k) == kind ? 1 : 0;
        }
        return n;
    }

    @Test
    void snowKeepsPrintsLongerThanMud() {
        Rig snow = new Rig(Surface.FROZEN, 0, 5);
        snow.play(2);
        Rig mud = new Rig(Surface.MUDDY, 0.7, 5);
        mud.play(2);
        Rig dry = new Rig(Surface.DRY, 0, 5);
        dry.play(2);
        assertTrue(count(snow.marks, MarksPass.PRINT) > 10, "prints in the snow");
        assertTrue(count(mud.marks, MarksPass.MUD_PRINT) > 10, "prints in the mud");
        assertEquals(0, count(dry.marks, MarksPass.PRINT) + count(dry.marks, MarksPass.MUD_PRINT), "none on dry turf");
        assertTrue(MarksPass.PRINT_LIFE > MarksPass.MUD_PRINT_LIFE, "snow keeps the prints longer");
    }

    @Test
    void theDecalRingNeverGrows() {
        Rig snow = new Rig(Surface.FROZEN, 0, 5);
        snow.play(30);
        int cap = (int) snow.frame.quality().knob(MarksPass.MODULE, "cap");
        assertEquals(cap, snow.marks.decalCapacity(), "ring sized once from the quality knob");
        assertEquals(cap, snow.marks.decals(), "a long walk fills the ring and recycles the oldest");
    }

    // ---- puddles --------------------------------------------------------------------------------------------------

    @Test
    void aBallLandingInAPuddleSplashes() {
        Rig rig = new Rig(Surface.MUDDY, 0.9, 5);
        rig.play(20);
        double hl = rig.frame.pitch().halfLength();
        double px = Double.NaN;
        double py = 0;
        for (double y = -12; y <= 12 && Double.isNaN(px); y += 1) {
            for (double x = hl - 12; x <= hl; x += 1) {
                if (rig.marks.puddleAt(x + 0.5, y + 0.5) >= MarksPass.PUDDLE_MIN) {
                    px = x + 0.5;
                    py = y + 0.5;
                    break;
                }
            }
        }
        assertFalse(Double.isNaN(px), "a puddle formed in the goalmouth");
        // the ball lands there: its ground contact counter moves on, as the ball system does it
        rig.events.draw(rig.frame);
        int before = rig.frame.vfx().size();
        rig.ball.contactX = px;
        rig.ball.contactY = py;
        rig.ball.vx = 6;
        rig.ball.groundContacts++;
        rig.step(20 * 60 + 1, 0.5);
        rig.events.draw(rig.frame);
        boolean splash = false;
        for (int k = 0; k < rig.frame.vfx().size(); k++) {
            splash |= rig.frame.vfx().event(rig.frame.vfx().slot(k)) == VfxCatalog.Event.PUDDLE;
        }
        assertTrue(rig.frame.vfx().size() > before && splash, "the landing throws up a splash");
        assertTrue(rig.marks.rippleAt(px, py) > 0, "and ripples the puddle");
        assertFalse(rig.marks.ballLanded(-hl - 1, 40), "no water off the grid");
    }

    // ---- quality --------------------------------------------------------------------------------------------------

    @Test
    void lowQualityGivesNoWearPrintsPuddlesOrClouds() {
        Rig rig = new Rig(Surface.MUDDY, 0.9, 5);
        rig.frame.quality().select(GraphicsQuality.LOW);
        rig.play(10);
        assertEquals(0, rig.marks.wearTotal());
        assertEquals(0, rig.marks.decals());
        assertEquals(0, rig.marks.puddleTotal());

        ViewFrame frame = cloudyFrame();
        frame.quality().select(GraphicsQuality.LOW);
        CloudPass clouds = new CloudPass(frame);
        clouds.update();
        assertEquals(0, clouds.active());

        ViewFrame on = cloudyFrame();
        on.quality().switches().setModule(CloudPass.MODULE, false);
        CloudPass off = new CloudPass(on);
        off.update();
        assertEquals(0, off.active(), "the switch off gives nothing");
    }

    // ---- clouds ---------------------------------------------------------------------------------------------------

    /** The first seed from 1 with broken cloud on a clear day. */
    private static long cloudySeed() {
        for (long s = 1; s < 100; s++) {
            if (CloudPass.cover(s, ViewWeather.Kind.CLEAR, 0) > 0) {
                return s;
            }
        }
        throw new AssertionError("no cloudy seed");
    }

    private static ViewFrame cloudyFrame() {
        ViewFrame frame = new ViewFrame(GraphicsQuality.load());
        frame.setVfxSeed(cloudySeed());
        frame.setWetness(PitchConditions.DRY);
        frame.setSurface(Surface.DRY);
        frame.setTickSeconds(1.0 / 30);
        return frame;
    }

    @Test
    void cloudShadowsOnlyOnBrokenCloudDaysAndNeverUnderFog() {
        int broken = 0;
        for (long s = 0; s < 200; s++) {
            broken += CloudPass.cover(s, ViewWeather.Kind.CLEAR, 0) > 0 ? 1 : 0;
            assertEquals(0, CloudPass.cover(s, ViewWeather.Kind.CLEAR, 0.2), "no shadows under fog");
            assertEquals(0, CloudPass.cover(s, ViewWeather.Kind.RAIN, 0), "no sun in the rain");
            assertEquals(0, CloudPass.cover(s, ViewWeather.Kind.SNOW, 0), "no sun in the snow");
        }
        assertTrue(broken > 60 && broken < 190, "some days broken cloud, some clear: " + broken);

        ViewFrame wet = cloudyFrame();
        wet.setWetness(PitchConditions.RAIN);
        wet.setSurface(Surface.WET);
        CloudPass c = new CloudPass(wet);
        c.update();
        assertEquals(0, c.active(), "a misty wet day casts no cloud shadow");
    }

    @Test
    void cloudsDriftSlowlyAndTheSameMatchLooksTheSame() {
        ViewFrame fa = cloudyFrame();
        ViewFrame fb = cloudyFrame();
        CloudPass a = new CloudPass(fa);
        CloudPass b = new CloudPass(fb);
        fa.begin(1.0 / 60, 1.0, 900);
        fb.begin(1.0 / 60, 1.0, 900);
        a.update();
        b.update();
        assertTrue(a.active() > 0 && a.active() <= CloudPass.MAX_CLOUDS);
        double x0 = a.cloudX(0);
        double y0 = a.cloudY(0);
        for (int i = 0; i < a.active(); i++) {
            assertEquals(a.cloudX(i), b.cloudX(i), "A/A: same seed, same clouds");
            assertEquals(a.cloudY(i), b.cloudY(i));
        }
        fa.begin(1.0 / 60, 1.0, 930); // one second later
        a.update();
        double moved = Math.hypot(a.cloudX(0) - x0, a.cloudY(0) - y0);
        assertTrue(moved > 0.5 && moved < CloudPass.WIND_MAX + 0.01, "slow drift: " + moved + " m/s");

        ViewFrame fc = cloudyFrame();
        fc.setVfxSeed(cloudySeed() + 1000);
        while (CloudPass.cover(fc.vfxSeed(), ViewWeather.Kind.CLEAR, 0) <= 0) {
            fc.setVfxSeed(fc.vfxSeed() + 1);
        }
        fc.begin(1.0 / 60, 1.0, 900);
        CloudPass c = new CloudPass(fc);
        c.update();
        assertTrue(c.cloudX(0) != x0 || c.cloudY(0) != y0, "another match, other clouds");
    }

    @Test
    void duskFadesTheCloudShadows() {
        ViewFrame noon = cloudyFrame();
        noon.setDaylight(LocalDateTime.of(1888, 9, 8, 13, 0), Double.NaN, Double.NaN);
        noon.begin(1.0 / 60, 1.0, 30 * 60);
        CloudPass bright = new CloudPass(noon);
        bright.update();
        ViewFrame dusk = cloudyFrame();
        dusk.setDaylight(LocalDateTime.of(1888, 12, 22, 15, 15), Double.NaN, Double.NaN);
        dusk.begin(1.0 / 60, 1.0, 30 * 85 * 60);
        CloudPass dim = new CloudPass(dusk);
        dim.update();
        assertTrue(bright.strength() > 0, "a September afternoon has cloud shadows");
        assertTrue(dim.strength() < bright.strength(), "late December light fades them: " + dim.strength());
    }

    @Test
    void cloudUpdateDoesNotAllocate() {
        ViewFrame frame = cloudyFrame();
        CloudPass clouds = new CloudPass(frame);
        clouds.update();
        com.sun.management.ThreadMXBean mx = (com.sun.management.ThreadMXBean) java.lang.management.ManagementFactory
                .getThreadMXBean();
        long id = Thread.currentThread().getId();
        long before = mx.getThreadAllocatedBytes(id);
        for (int i = 0; i < 500; i++) {
            frame.begin(1.0 / 60, 0.5, i);
            clouds.update();
        }
        assertTrue(mx.getThreadAllocatedBytes(id) - before < 4096, "cloud update allocates nothing per frame");
    }

    // ---- A/A of two whole viewers ---------------------------------------------------------------------------------

    @Test
    void twoViewersOfTheSameMatchDrawTheSameAndLeaveTheMatchAlone() {
        for (Surface surface : new Surface[] { Surface.DRY, Surface.MUDDY }) {
            double wetness = surface == Surface.DRY ? 0 : 0.8;
            MatchWorld headless = VfxParticlesTest.world(surface, wetness);
            headless.runTicks(300);
            MatchWorld wa = VfxParticlesTest.world(surface, wetness);
            MatchWorld wb = VfxParticlesTest.world(surface, wetness);
            long seed = cloudySeed();
            MatchViewer va = VfxParticlesTest.viewer(wa, DECEMBER, seed);
            MatchViewer vb = VfxParticlesTest.viewer(wb, DECEMBER, seed);
            wa.setDrawGuard(true);
            ArtGuard.forbid(true);
            while (wa.tickCount() < 300) {
                va.frame(1.0 / 60);
                vb.frame(1.0 / 60);
            }
            MarksPass ma = wa.engine().getSystem(MarksPass.class);
            MarksPass mb = wb.engine().getSystem(MarksPass.class);
            CloudPass ca = wa.engine().getSystem(CloudPass.class);
            CloudPass cb = wb.engine().getSystem(CloudPass.class);
            assertTrue(ma.wearTotal() > 0, surface + ": the live viewer wears the turf (it never did before)");
            assertEquals(ma.wearTotal(), mb.wearTotal(), surface + ": same wear");
            assertEquals(ma.puddleTotal(), mb.puddleTotal(), surface + ": same puddles");
            assertEquals(ma.decals(), mb.decals(), surface + ": same decals");
            assertEquals(ca.active(), cb.active(), surface + ": same clouds");
            assertEquals(surface == Surface.DRY, ca.active() > 0, surface + ": clouds only on the dry day");
            for (int i = 0; i < ca.active(); i++) {
                assertEquals(ca.cloudX(i), cb.cloudX(i));
                assertEquals(ca.cloudY(i), cb.cloudY(i));
            }
            assertEquals(headless.stateHash(), wa.stateHash(), surface + ": the surface is drawing only");
            ArtGuard.forbid(false);
        }
    }
}

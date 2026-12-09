package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.MatchSystems;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/** E-21h pitch wear and ground marks, headless: wear where bodies stand, decals only on wet ground, quality switch. */
class MarksPassTest {

    private final MatchWorld w = new MatchWorld(new PhysicsParams(), new UniformPitch(Surface.WET, PitchConditions.RAIN),
            RandomSource.seeded(1888L).fork("match:marks"));
    private final ViewFrame frame = new ViewFrame(GraphicsQuality.load());
    private final Entity player;
    private final BodyComponent body;
    private final InterpolationPass interpolation;
    private final MarksPass marks;

    MarksPassTest() {
        MatchSystems.installSimulation(w);
        player = w.spawn(SpawnRole.HOME_PLAYER);
        body = new BodyComponent(Team.HOME, 0, 0.4, 75, 0, 0, 0);
        player.add(body);
        interpolation = w.addDrawPass(new InterpolationPass(w, new BodyPose()));
        marks = new MarksPass(frame, interpolation);
    }

    /** One simulation tick with the body at (x, y), captured and blended, then one marks update. */
    private void step(double x, double y) {
        body.x = x;
        body.y = y;
        w.tick();
        frame.begin(1.0 / 60, 1.0, w.tickCount());
        interpolation.draw(frame);
        marks.update(1.0 / 30);
    }

    /** A run at 8 m/s along x that stops dead. */
    private void runAndBrake() {
        double x = -10;
        for (int i = 0; i < 20; i++) {
            step(x, 5);
            x += 8.0 / 30;
        }
        for (int i = 0; i < 4; i++) {
            step(x, 5);
        }
    }

    @Test
    void wearBuildsWhereABodyStandsAndHeavierInTheGoalmouth() {
        frame.setWetness(PitchConditions.RAIN);
        for (int i = 0; i < 300; i++) {
            step(30.5, 20.5);
        }
        double hl = frame.pitch().halfLength();
        float far = marks.wearAt(30.5, 20.5);
        assertTrue(far > 0, "wear under the body");
        assertEquals(0, marks.wearAt(-20.5, -20.5), "nothing where nobody stood");
        MarksPassTest other = new MarksPassTest();
        other.frame.setWetness(PitchConditions.RAIN);
        for (int i = 0; i < 300; i++) {
            other.step(hl - 1.5, 0.5);
        }
        assertTrue(other.marks.wearAt(hl - 1.5, 0.5) > far, "goalmouth wears faster");
    }

    @Test
    void decalsOnlyOnWetGround() {
        frame.setWetness(0);
        frame.setSurface(Surface.DRY);
        runAndBrake();
        assertEquals(0, marks.decals(), "dry ground: scuffs only");
        assertTrue(marks.wearAt(-10, 5) > 0, "dry ground still wears");

        MarksPassTest wet = new MarksPassTest();
        wet.frame.setWetness(PitchConditions.RAIN);
        wet.frame.setSurface(Surface.WET);
        wet.runAndBrake();
        assertTrue(wet.marks.decals() > 0, "braking leaves studmarks on wet ground");
        boolean skid = false;
        boolean splash = false;
        for (int k = 0; k < wet.marks.decals(); k++) {
            skid |= wet.marks.decalKind(k) == MarksPass.SKID;
            splash |= wet.marks.decalKind(k) == MarksPass.SPLASH;
        }
        assertTrue(skid && splash, "skid on the brake, splash on the charge");
    }

    /**
     * FIX-VIEW-BALL-LINES: at half time the simulation mirrors every man to his second-half spot in one tick. That jump
     * is not a run: it must leave no splash and no studmark (read as a brake it was a skid tens of metres long, a line
     * across the screen for ten match minutes), and the man's motion reads cleanly from his new spot.
     */
    @Test
    void halfTimeChangeOfEndsLeavesNoMarkAcrossThePitch() {
        frame.setWetness(PitchConditions.RAIN);
        frame.setSurface(Surface.WET);
        double x = -30;
        for (int i = 0; i < 20; i++) { // a stroll, too slow to brake, turn or splash
            step(x, 12);
            x += 1.0 / 30;
        }
        assertEquals(0, marks.decals(), "a stroll leaves no decal");
        x = -x; // the change of ends: (x, y) -> (-x, -y)
        for (int i = 0; i < 20; i++) {
            step(x, -12);
            x -= 1.0 / 30;
        }
        assertEquals(0, marks.decals(), "the change of ends leaves no splash or studmark line");
        assertTrue(MarksPass.teleport(60 * 30, 0) && !MarksPass.teleport(9, 0), "a sprint is a run, the mirror a jump");
        assertEquals(0, MarksPass.brakeDrop(60 * 30, 0, 0, 0), "a jump is never read as a brake");
    }

    @Test
    void sideMarksTakeTheSidesColourAndRingTheKeeper() {
        Entity away = w.spawn(SpawnRole.AWAY_PLAYER);
        away.add(new BodyComponent(Team.AWAY, 3, 0.4, 75, 5, 5, 0));
        frame.setSprites(new IndexActorSprites(SpriteIndex.load(), "1888-89", "preston-north-end", "accrington"));
        step(0, 0);
        marks.collectSideMarks();
        assertEquals(2, marks.sideMarks());
        for (int i = 0; i < marks.sideMarks(); i++) {
            boolean keeper = marks.sideMarkKeeper(i);
            // the home body is slot 0 (keeper), the away one slot 3
            assertEquals(keeper ? 0xE8E4D6 : 0xA82C28, marks.sideMarkColour(i));
        }
    }

    private int prints() {
        int n = 0;
        for (int k = 0; k < marks.decals(); k++) {
            n += marks.decalKind(k) == MarksPass.PRINT ? 1 : 0;
        }
        return n;
    }

    private void walk(int ticks) {
        double x = -10;
        for (int i = 0; i < ticks; i++) {
            step(x, 5);
            x += 4.0 / 30;
        }
    }

    @Test
    void printsAppearOnlyOnSnowAndFadeSlowly() {
        frame.setSurface(Surface.DRY);
        frame.setWetness(0);
        walk(120);
        assertEquals(0, prints(), "no prints off snow");

        MarksPassTest snow = new MarksPassTest();
        snow.frame.setSurface(Surface.FROZEN);
        snow.frame.setWetness(0);
        snow.walk(120);
        assertTrue(snow.prints() >= 3, "a walker leaves prints in snow");
        assertTrue(snow.marks.decalFade(0) > 0.9f, "fresh print is clear");
        assertTrue(MarksPass.PRINT_LIFE > MarksPass.DECAL_LIFE, "prints outlast stud marks");
    }

    @Test
    void puddlesOnlyWhenWetAndGrowWithWetness() {
        frame.setSurface(Surface.DRY);
        frame.setWetness(0);
        for (int i = 0; i < 600; i++) {
            step(frame.pitch().halfLength() - 1.5, 0.5);
        }
        assertEquals(0, marks.puddleTotal(), "dry pitch: no puddles");

        MarksPassTest damp = new MarksPassTest();
        damp.frame.setWetness(PitchConditions.RAIN);
        MarksPassTest soaked = new MarksPassTest();
        soaked.frame.setWetness(0.9);
        double hl = frame.pitch().halfLength();
        for (int i = 0; i < 600; i++) {
            damp.step(hl - 1.5, 0.5);
            soaked.step(hl - 1.5, 0.5);
        }
        assertTrue(damp.marks.puddleTotal() > 0, "wet pitch: puddles form");
        assertTrue(soaked.marks.puddleTotal() > damp.marks.puddleTotal(), "wetter pitch, more water");

        MarksPassTest snow = new MarksPassTest();
        snow.frame.setSurface(Surface.FROZEN);
        snow.frame.setWetness(0.9);
        for (int i = 0; i < 600; i++) {
            snow.step(hl - 1.5, 0.5);
        }
        assertEquals(0, snow.marks.puddleTotal(), "frozen ground holds no water");
    }

    @Test
    void aManCrossingAPuddleRipplesIt() {
        frame.setWetness(0.9);
        double hl = frame.pitch().halfLength();
        for (int i = 0; i < 600; i++) {
            step(hl - 1.5, 0.5);
        }
        double px = Double.NaN;
        double py = 0;
        for (double y = -8; y <= 8 && Double.isNaN(px); y += 1) {
            for (double x = hl - 8; x <= hl; x += 1) {
                if (marks.puddleAt(x + 0.5, y + 0.5) >= MarksPass.PUDDLE_MIN) {
                    px = x + 0.5;
                    py = y + 0.5;
                    break;
                }
            }
        }
        assertTrue(!Double.isNaN(px), "a puddle formed near the goalmouth");
        assertEquals(0, marks.rippleAt(px, py), "still water");
        step(px, py);
        marks.update(1.0 / 30);
        assertTrue(marks.rippleAt(px, py) > 0, "a man crossing makes a ripple");
        for (int i = 0; i < 60; i++) {
            step(-30, -20);
        }
        assertEquals(0, marks.rippleAt(px, py), "the ripple dies out");
    }

    @Test
    void updateDoesNotAllocate() {
        frame.setSurface(Surface.FROZEN);
        frame.setWetness(0.9);
        walk(60);
        marks.update(1.0 / 30);
        com.sun.management.ThreadMXBean mx = (com.sun.management.ThreadMXBean) java.lang.management.ManagementFactory
                .getThreadMXBean();
        long id = Thread.currentThread().getId();
        long before = mx.getThreadAllocatedBytes(id);
        for (int i = 0; i < 200; i++) {
            marks.update(1.0 / 30);
        }
        assertTrue(mx.getThreadAllocatedBytes(id) - before < 4096, "marks update allocates nothing per frame");
    }

    @Test
    void moduleOffDrawsNothing() {
        frame.setWetness(PitchConditions.RAIN);
        frame.quality().switches().setMaster(false);
        step(0, 0);
        marks.draw(frame);
        assertEquals(0, marks.cellsDrawn());
        assertEquals(0, marks.puddleCellsDrawn());
        assertEquals(0, marks.decals(), "quality off records no prints");
    }
}

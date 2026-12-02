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

    @Test
    void moduleOffDrawsNothing() {
        frame.setWetness(PitchConditions.RAIN);
        frame.quality().switches().setMaster(false);
        step(0, 0);
        marks.draw(frame);
        assertEquals(0, marks.cellsDrawn());
    }
}

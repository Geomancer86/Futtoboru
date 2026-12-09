package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.engine.grounds.Turf;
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

/** WEAR-01 view: the surface marks start from the ground's turf (bare goalmouths in March); fresh turf starts clean. */
class TurfStartTest {

    private ViewFrame frame;

    private MarksPass start(float[] turf) {
        MatchWorld w = new MatchWorld(new PhysicsParams(), new UniformPitch(Surface.DRY, PitchConditions.DRY),
                RandomSource.seeded(1888L).fork("match:turf"));
        MatchSystems.installSimulation(w);
        Entity p = w.spawn(SpawnRole.HOME_PLAYER);
        p.add(new BodyComponent(Team.HOME, 0, 0.4, 75, 0, 0, 0));
        frame = new ViewFrame(GraphicsQuality.load());
        frame.setTurf(turf);
        InterpolationPass interpolation = w.addDrawPass(new InterpolationPass(w, new BodyPose()));
        MarksPass marks = new MarksPass(frame, interpolation);
        w.tick();
        frame.begin(1.0 / 60, 1.0, w.tickCount());
        interpolation.draw(frame);
        marks.update(1.0 / 30);
        return marks;
    }

    @Test
    void aWornGroundStartsWithBareGoalmouthsAndAFreshOneClean() {
        float[] worn = new float[Turf.CELLS];
        for (int r = 2; r <= Turf.ROWS - 3; r++) {
            worn[r * Turf.COLS] = 1f;
            worn[r * Turf.COLS + Turf.COLS - 1] = 1f;
        }
        MarksPass fresh = start(null);
        double hl = frame.pitch().halfLength();
        assertEquals(0f, fresh.wearAt(-hl + 2, 0.5), "fresh turf starts clean");
        MarksPass marks = start(worn);
        assertTrue(marks.wearAt(-hl + 2, 0.5) > 0.4f, "bare goalmouth at kick-off: " + marks.wearAt(-hl + 2, 0.5));
        assertTrue(marks.wearAt(hl - 2, 0.5) > 0.4f);
        assertEquals(0f, marks.wearAt(-20.5, -30.5), 0.05f, "open field far from play is untouched");
        assertTrue(marks.wearAt(-hl + 2, 0.5) <= MarksPass.TURF_START_MAX + 0.05f);
    }
}

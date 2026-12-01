package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.match.ecs.view.PreMatchScene;

/** F-21: the toss line is phrased from what the engine decided (kick-off side and ends), not from a draw. */
class PreMatchTextTest {

    @Test
    void tossLineFollowsTheEnginesKickOffSideAndEnds() {
        EcsMatchEngine.Live live = new EcsMatchEngine().start(
                new EcsMatchInput("f21", new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, 45,
                        EcsMatchInput.Side.stub(), EcsMatchInput.Side.stub(), false, 4200),
                RandomSource.seeded(21L).fork("match:f21"));
        assertEquals(Team.HOME, live.kickingOff());
        assertEquals(4200, live.input().attendance());
        PreMatchScene scene = new PreMatchScene(new PitchGeometry(PitchParams.defaults1888()), live.firstHalfEnds(),
                live.kickingOff());
        assertEquals("Aston Villa won the toss and chose to defend the left-hand goal; Preston kick off.",
                PreMatchText.toss(scene, "Preston", "Aston Villa"));
    }

    @Test
    void gateAndGroundLines() {
        assertEquals("Gate: about 4,200", PreMatchText.attendance(4200));
        assertTrue(PreMatchText.attendance(0).contains("3"), "no gate given: the engine's default crowd");
        assertEquals("Ground: dry", PreMatchText.ground(Surface.DRY.ordinal()));
        assertEquals("Ground: frozen hard", PreMatchText.ground(Surface.FROZEN.ordinal()));
        assertEquals("Ground: dry", PreMatchText.ground(-1));
    }
}

package com.rndmodgames.futtoboru.engine.report;

import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.report.MatchStats.Row;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;

/** FIX-MATCHREV (MATCHREV-03): the live tally counts ball control as play goes, not only at the breaks. */
class TallyLiveTests {

    @Test
    void possessionIsNotFiftyFiftyAfterTwentyMinutesOfPlay() {
        EcsMatchEngine.Live live = new EcsMatchEngine().start(
                new EcsMatchInput("m1", new UniformPitch(Surface.DRY, PitchConditions.DRY)),
                RandomSource.seeded(1888L).fork("match:m1"));
        while (!live.finished() && live.events().size() < 60) {
            live.tick();
        }
        MatchStats stats = MatchStats.fromEvents(live.events(), live.tally());
        int home = stats.value(Row.POSSESSION, true);
        System.out.println("possession after " + live.events().size() + " events: " + home);
        assertNotEquals(50, home, "ball control counted live");
    }
}

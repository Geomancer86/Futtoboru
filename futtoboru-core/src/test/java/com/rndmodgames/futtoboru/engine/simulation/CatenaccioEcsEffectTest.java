package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Locale;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchResult;
import com.rndmodgames.futtoboru.match.ecs.Families;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * TAC65-06: catenaccio plays as the bolt in ECS. Over a few short seeded 1967-68 matches against the same 4-2-4, a
 * catenaccio home side concedes fewer through balls (the away side's passes into the path of a man running in behind,
 * {@code PossessionComponent.throughBalls}: the libero and the stoppers leave no room for them) and scores fewer goals
 * than a 4-2-4 home side; a catenaccio match is replay-exact. Small N, not a season, placeholder knobs (D30).
 * FIX-FOULS65 (ecs-0.70): 16 to 32 seeds; the goals stood 16 v 17 at 16 seeds, one goal from noise, and fewer
 * free kicks after 1895 tipped them (32 seeds: 26 v 32).
 */
@Tag("slow")
class CatenaccioEcsEffectTest {

    private static final int SEEDS = 32;
    private static final int HALF = 30;
    private static final int SEASON = 1967;

    private static EcsMatchEngine engine() {
        TickProfiles data = TickProfiles.loadDefault();
        PhysicsParams era = new PhysicsParams().withEra(EraProfile.loadDefault().at(LocalDate.of(1967, 10, 1)),
                SEASON);
        return new EcsMatchEngine(data.apply(era, data.unwatched(null)));
    }

    private static EcsMatchInput input(String key, Shape home) {
        return new EcsMatchInput(key, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, HALF,
                new EcsMatchInput.Side(TeamSheet.stub(home), TeamStyle.COMBINATION),
                new EcsMatchInput.Side(TeamSheet.stub(Shape.FOUR_TWO_FOUR), TeamStyle.COMBINATION));
    }

    /** Totals over the seeds: [through balls conceded by home (played by away), home goals]. */
    private static int[] play(Shape home) {
        int through = 0;
        int goals = 0;
        int awayPasses = 0;
        int completed = 0;
        for (int s = 0; s < SEEDS; s++) {
            String key = "tac65-06-" + s;
            EcsMatchEngine.Live live = engine().start(input(key, home), RandomSource.seeded(1967L + s)
                    .fork("match:" + key));
            var world = live.world();
            Entity ballE = world.engine().getEntitiesFor(Families.all(BallComponent.class)).get(0);
            PossessionComponent poss = ballE.getComponent(PossessionComponent.class);
            TeamTacticsComponent tc = null;
            for (Entity e : world.engine().getEntitiesFor(Families.all(TeamTacticsComponent.class))) {
                TeamTacticsComponent t = e.getComponent(TeamTacticsComponent.class);
                if (t.team == Team.HOME) {
                    tc = t;
                }
            }
            assertEquals(home, tc.shape);
            long seen = poss.touches;
            int thrown = 0;
            boolean pending = false;
            while (!live.finished()) {
                live.tick();
                if (poss.touches != seen) {
                    seen = poss.touches;
                    int now = poss.throughBalls[Team.AWAY.ordinal()];
                    if (now != thrown) {
                        thrown = now;
                        pending = true; // this touch was an away through ball: who has the next one?
                    } else if (pending) {
                        pending = false;
                        if (poss.lastTouchTeam == Team.AWAY.ordinal()) {
                            completed++;
                        }
                    }
                    if (poss.lastTouchTeam == Team.AWAY.ordinal()
                            && poss.lastTouchIntent == com.rndmodgames.futtoboru.match.ecs.action.ActionIntent.PASS.ordinal()) {
                        awayPasses++;
                    }
                }
            }
            through += poss.throughBalls[Team.AWAY.ordinal()];
            goals += live.homeGoals();
        }
        System.out.println(String.format(Locale.ROOT, "TAC65-06 %s: through balls conceded %d (of %d away passes,"
                + " %d reached an away man), goals scored %d (%d matches)", home.label(), through, awayPasses,
                completed, goals, SEEDS));
        return new int[] {through, goals};
    }

    @Test
    void catenaccioConcedesFewerThroughBallsAndScoresFewerGoalsThanAFourTwoFour() {
        int[] bolt = play(Shape.CATENACCIO);
        int[] fourTwoFour = play(Shape.FOUR_TWO_FOUR);
        assertTrue(bolt[0] < fourTwoFour[0], "through balls: catenaccio " + bolt[0] + " vs 4-2-4 " + fourTwoFour[0]);
        assertTrue(bolt[1] < fourTwoFour[1], "goals: catenaccio " + bolt[1] + " vs 4-2-4 " + fourTwoFour[1]);
    }

    @Test
    void aCatenaccioMatchReplaysBitForBit() {
        EcsMatchResult a = engine().play(input("tac65-06-replay", Shape.CATENACCIO), RandomSource.seeded(67L));
        EcsMatchResult b = engine().play(input("tac65-06-replay", Shape.CATENACCIO), RandomSource.seeded(67L));
        assertEquals(a.finalStateHash(), b.finalStateHash());
        assertEquals(EcsMatchEngine.ENGINE_VERSION, a.engineVersion());
    }
}

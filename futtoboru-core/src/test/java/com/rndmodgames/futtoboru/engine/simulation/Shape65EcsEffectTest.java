package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Locale;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.utils.ImmutableArray;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchResult;
import com.rndmodgames.futtoboru.match.ecs.Families;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * TAC65-05: the anchored 1958-70 shapes play differently in ECS. Over a few short seeded 1966-67 matches against the
 * same 4-2-4, a 4-4-2 home side gets more touches from its midfield (its wing halves) than a 4-2-4 home side, and an
 * anchored match is replay-exact. Small N, not a season.
 */
@Tag("slow")
class Shape65EcsEffectTest {

    private static final int SEEDS = 3;
    private static final int HALF = 15;
    private static final int SEASON = 1966;

    private static EcsMatchEngine engine() {
        TickProfiles data = TickProfiles.loadDefault();
        PhysicsParams era = new PhysicsParams().withEra(EraProfile.loadDefault().at(LocalDate.of(1966, 10, 1)),
                SEASON);
        return new EcsMatchEngine(data.apply(era, data.unwatched(null)));
    }

    private static EcsMatchInput input(String key, Shape home) {
        return new EcsMatchInput(key, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, HALF,
                new EcsMatchInput.Side(TeamSheet.stub(home), TeamStyle.COMBINATION),
                new EcsMatchInput.Side(TeamSheet.stub(Shape.FOUR_TWO_FOUR), TeamStyle.COMBINATION));
    }

    /** Home touches by men in a HALF-line slot, per match. */
    private static double midfieldTouches(Shape home) {
        long total = 0;
        long all = 0;
        for (int s = 0; s < SEEDS; s++) {
            String key = "tac65-" + s;
            EcsMatchEngine.Live live = engine().start(input(key, home), RandomSource.seeded(1966L + s)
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
            ImmutableArray<Entity> bodies = world.engine().getEntitiesFor(
                    Families.all(BodyComponent.class, AthleteComponent.class, IdentityComponent.class));
            long seen = poss.touches;
            while (!live.finished()) {
                live.tick();
                if (poss.touches == seen) {
                    continue;
                }
                seen = poss.touches;
                if (poss.lastTouchTeam != Team.HOME.ordinal()) {
                    continue;
                }
                all++;
                for (Entity e : bodies) {
                    if (e.getComponent(IdentityComponent.class).index != poss.lastTouchIndex) {
                        continue;
                    }
                    int slot = tc.slotOf[e.getComponent(BodyComponent.class).slot];
                    if (slot >= 0 && tc.slot(slot).position().getLine() == Position.Line.HALF) {
                        total++;
                    }
                    break;
                }
            }
        }
        System.out.println(String.format(Locale.ROOT, "TAC65-05 %s: midfield touches %.1f a match (of %.1f)",
                home.label(), total / (double) SEEDS, all / (double) SEEDS));
        return total / (double) SEEDS;
    }

    @Test
    void aFourFourTwoGetsMoreMidfieldTouchesThanAFourTwoFour() {
        double fourFourTwo = midfieldTouches(Shape.FOUR_FOUR_TWO);
        double fourTwoFour = midfieldTouches(Shape.FOUR_TWO_FOUR);
        assertTrue(fourFourTwo > fourTwoFour, "4-4-2 " + fourFourTwo + " vs 4-2-4 " + fourTwoFour);
    }

    @Test
    void anAnchoredMatchReplaysBitForBit() {
        EcsMatchResult a = engine().play(input("tac65-replay", Shape.FOUR_FOUR_TWO), RandomSource.seeded(65L));
        EcsMatchResult b = engine().play(input("tac65-replay", Shape.FOUR_FOUR_TWO), RandomSource.seeded(65L));
        assertEquals(a.finalStateHash(), b.finalStateHash());
        assertEquals(EcsMatchEngine.ENGINE_VERSION, a.engineVersion());
    }
}

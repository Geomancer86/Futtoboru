package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.BenchComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.laws.RulesProfile;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * SUB-05c (D73, ERA_RULES_1946_1966.md 6.4): in the ECS match a keeper replaced by an outfield substitute sends the
 * best-handling fit outfield man in goal and the substitute plays his place (as the instant result); a passenger is
 * replaced when hurt before 70', read at the minute he was hurt, not at the dead ball.
 */
class SubstituteKeeperSwapEcsTests {

    private static final EraProfile ERA = EraProfile.loadDefault();
    /** Home's best handler (an inside right in 2-3-5). */
    private static final int HANDLER = 7;

    private static RulesProfile league1965() {
        LocalDate day = LocalDate.of(1965, 9, 4);
        return RulesProfile.fromEra(ERA.scoped(day, "england", "football-league", null), 1965);
    }

    private static EcsMatchEngine.Live start(int halfMinutes, String seed) {
        PhysicsParams p = new PhysicsParams();
        p.rules = league1965();
        List<AthleteInputs> eleven = new ArrayList<>(TeamSheet.stub(Shape.TWO_THREE_FIVE).players());
        AthleteInputs h = eleven.get(HANDLER);
        eleven.set(HANDLER, h.withSkills(h.kicking(), h.technique(), h.heading(), 23, h.dribbling()));
        TeamSheet home = new TeamSheet(Shape.TWO_THREE_FIVE, eleven)
                .withBench(List.of(AthleteInputs.stub(Position.HALF_BACK)));
        EcsMatchInput in = new EcsMatchInput(seed, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0,
                halfMinutes, new EcsMatchInput.Side(home, TeamStyle.DRIBBLING),
                new EcsMatchInput.Side(TeamSheet.stub(Shape.TWO_THREE_FIVE), TeamStyle.DRIBBLING));
        return new EcsMatchEngine(p).start(in, RandomSource.seeded(1965L).fork("match:" + seed));
    }

    private static <T extends com.badlogic.ashley.core.Component> T first(MatchWorld world, Class<T> type) {
        for (Entity e : world.engine().getEntities()) {
            T c = e.getComponent(type);
            if (c != null) {
                return c;
            }
        }
        throw new AssertionError("no " + type.getSimpleName());
    }

    private static Entity body(MatchWorld world, int slot) {
        for (Entity e : world.engine().getEntities()) {
            BodyComponent b = e.getComponent(BodyComponent.class);
            if (b != null && b.team == Team.HOME && b.slot == slot) {
                return e;
            }
        }
        throw new AssertionError("no body " + slot);
    }

    private static TeamTacticsComponent homeTactics(MatchWorld world) {
        for (Entity e : world.engine().getEntities()) {
            TeamTacticsComponent t = e.getComponent(TeamTacticsComponent.class);
            if (t != null && t.team == Team.HOME) {
                return t;
            }
        }
        throw new AssertionError("no tactics");
    }

    private static int minute(MatchWorld world, PlayStateComponent play) {
        long into = play.half == 1 ? world.tickCount() : world.tickCount() - play.secondHalfFrom();
        int m = (int) (45L * Math.max(0, into) / play.halfTicks);
        return (play.half - 1) * 45 + Math.min(m, 44);
    }

    /** Hurts home's keeper with {@code severity} at the first tick in play after 100 ticks; plays to the end. */
    private static MatchWorld keeperHurt(int severity) {
        return keeperHurtLive(severity).world();
    }

    private static EcsMatchEngine.Live keeperHurtLive(int severity) {
        EcsMatchEngine.Live live = start(1, "sub05c");
        MatchWorld world = live.world();
        PlayStateComponent play = first(world, PlayStateComponent.class);
        boolean hurt = false;
        while (!live.finished()) {
            if (!hurt && live.ticksDone() >= 100 && play.inPlay()) {
                body(world, 0).getComponent(InjuryComponent.class).injure(severity, 0, 1);
                hurt = true;
            }
            live.tick();
        }
        return live;
    }

    private static void assertBestHandlerInGoal(MatchWorld world) {
        BenchComponent sub = first(world, BenchComponent.class);
        assertTrue(sub.active, "the substitute came on");
        assertEquals(0, sub.slot, "for the keeper");
        TeamTacticsComponent tc = homeTactics(world);
        assertEquals(HANDLER, tc.gloves, "the best handler took the gloves");
        assertEquals(0, tc.slotOf[HANDLER], "he keeps goal");
        assertEquals(HANDLER, tc.slotOf[0], "the substitute plays his place");
        assertTrue(body(world, HANDLER).getComponent(AthleteComponent.class).isKeeper());
        AthleteComponent subMan = body(world, 0).getComponent(AthleteComponent.class);
        assertFalse(subMan.isKeeper(), "the outfield substitute does not keep goal");
        assertEquals(Position.HALF_BACK, subMan.position);
    }

    @Test
    void aKeeperCarriedOffSendsTheBestHandlerInGoalAndTheSubstituteOutfield() {
        assertBestHandlerInGoal(keeperHurt(InjuryComponent.OFF));
    }

    /** SUB-05d: the logged change names the man who went in goal, and its voice beat says so. */
    @Test
    void theLoggedChangeNamesTheManInGoalForTheVoice() {
        com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog log = keeperHurtLive(InjuryComponent.OFF).result()
                .events();
        com.rndmodgames.futtoboru.match.ecs.events.MatchEvent sub = null;
        for (int i = 0; i < log.size(); i++) {
            if (log.type(i) == com.rndmodgames.futtoboru.match.ecs.events.MatchEventType.SUBSTITUTION) {
                sub = log.get(i);
            }
        }
        assertTrue(sub != null, "the change is logged");
        assertEquals(com.rndmodgames.futtoboru.match.ecs.events.MatchEvent.ref(0, 0), sub.actor(), "for the keeper");
        assertEquals(com.rndmodgames.futtoboru.match.ecs.events.MatchEvent.ref(0, HANDLER), sub.other(),
                "the best handler went in goal");
        assertEquals(com.rndmodgames.futtoboru.match.ecs.body.SubstitutionSystem.VOICE_KEEPER_KEY,
                com.rndmodgames.futtoboru.match.ecs.body.SubstitutionSystem.voiceKey(sub));
    }

    @Test
    void aPassengerKeeperIsReplacedTheSameWay() {
        assertBestHandlerInGoal(keeperHurt(InjuryComponent.PASSENGER));
    }

    @Test
    void thePassengerCutOffIsTheMinuteHeWasHurtNotTheDeadBall() {
        EcsMatchEngine.Live live = start(1, "sub05c-cut");
        MatchWorld world = live.world();
        PlayStateComponent play = first(world, PlayStateComponent.class);
        int hurtAt = -1;
        int onAt = -1;
        BenchComponent sub = first(world, BenchComponent.class);
        boolean held = false;
        while (!live.finished() && onAt < 0) {
            if (hurtAt < 0 && play.half == 2 && play.inPlay() && minute(world, play) == 69) {
                body(world, 4).getComponent(InjuryComponent.class).injure(InjuryComponent.PASSENGER, 0, 1);
                hurtAt = minute(world, play);
                sub.active = true; // the substitute is not ready (held off the bench) until after 70'
                held = true;
            }
            if (held && minute(world, play) >= 71) {
                sub.active = false;
                held = false;
            }
            live.tick();
            if (!held && sub.active) {
                onAt = minute(world, play);
            }
        }
        assertEquals(69, hurtAt, "hurt at 69'");
        assertTrue(onAt >= InstantSubstitutes.PASSENGER_LATEST,
                "he came on after 70' (" + onAt + "')");
        assertEquals(4, sub.slot, "a passenger hurt at 69' is replaced at the later dead ball");
    }

    @Test
    void aPassengerHurtAfter70IsNotReplaced() {
        EcsMatchEngine.Live live = start(1, "sub05c-late");
        MatchWorld world = live.world();
        PlayStateComponent play = first(world, PlayStateComponent.class);
        boolean hurt = false;
        while (!live.finished()) {
            if (!hurt && play.half == 2 && play.inPlay() && minute(world, play) == 72) {
                body(world, 4).getComponent(InjuryComponent.class).injure(InjuryComponent.PASSENGER, 0, 1);
                hurt = true;
            }
            live.tick();
        }
        assertTrue(hurt);
        assertFalse(first(world, BenchComponent.class).active);
    }

    @Test
    void theBestHandlerRuleIsShared() {
        assertEquals(2, InstantSubstitutes.bestHandler(Arrays.asList(13.0, null, 20.0, 20.0, 5.0)));
        assertEquals(0, InstantSubstitutes.bestHandler(Arrays.asList(13.0, 13.0)), "slot order on a tie");
        assertEquals(-1, InstantSubstitutes.bestHandler(Arrays.asList(null, null)));
        assertEquals(-1, InstantSubstitutes.bestHandler(List.of()));
    }
}

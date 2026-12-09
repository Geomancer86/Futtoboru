package com.rndmodgames.futtoboru.match.ecs.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchResult;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/** F-16: the half-time team talk. */
@org.junit.jupiter.api.Tag("slow")
class TeamTalkTest {

    private static final EcsMatchInput INPUT = new EcsMatchInput("m1", new UniformPitch(Surface.DRY, PitchConditions.DRY));

    private static RandomSource rng() {
        return RandomSource.seeded(1888L).fork("match:m1");
    }

    private static TeamTacticsComponent tactics(EcsMatchEngine.Live live, Team side) {
        for (Entity e : live.world().engine().getEntitiesFor(Family.all(TeamTacticsComponent.class).get())) {
            TeamTacticsComponent tc = e.getComponent(TeamTacticsComponent.class);
            if (tc.team == side) {
                return tc;
            }
        }
        throw new AssertionError("no tactics for " + side);
    }

    private static void tickTo(EcsMatchEngine.Live live, long tick) {
        while (live.ticksDone() < tick) {
            live.tick();
        }
    }

    @Test
    void aTalkBitesOnlyFromTheSecondHalf() {
        EcsMatchEngine.Live live = new EcsMatchEngine().start(INPUT, rng());
        live.command(MatchCommand.talk(100, Team.HOME, TeamTalk.ROUSE));
        tickTo(live, live.totalTicks() / 2 - 600);
        assertSame(TeamTalk.NONE, tactics(live, Team.HOME).talk, "ordered in the first half, held back");
        assertEquals(TeamTalk.Effect.NONE, tactics(live, Team.HOME).talkEffect);
        tickTo(live, live.totalTicks() / 2 + 600);
        assertTrue(live.inSecondHalf());
        assertSame(TeamTalk.ROUSE, tactics(live, Team.HOME).talk);
        assertSame(TeamTalk.NONE, tactics(live, Team.AWAY).talk, "the other side is untouched");
    }

    @Test
    void theScoreScalesTheEffect() {
        assertEquals(0.10, TeamTalk.PRAISE.effect(0).reserveDelta());
        assertEquals(0.0, TeamTalk.PRAISE.effect(-2).reserveDelta(), "praise backfires two down");
        assertTrue(TeamTalk.PRAISE.effect(-3).shotRangeM() < 0);
        assertEquals(1, TeamTalk.DEMAND_MORE.effect(0).extraChasers());
        assertEquals(0, TeamTalk.DEMAND_MORE.effect(2).extraChasers(), "wasted when well ahead");
        assertTrue(TeamTalk.ROUSE.effect(0).chargeRange() > TeamTalk.ROUSE.effect(1).chargeRange());
        assertTrue(TeamTalk.CALM.effect(0).chargeRange() < 1 && TeamTalk.CALM.effect(0).shortPassM() > 0);
        assertEquals(TeamTalk.Effect.NONE, TeamTalk.NONE.effect(-5));
    }

    @Test
    void aTalkIsSavedInTheOrdersAndReplaysIdentically() {
        EcsMatchEngine engine = new EcsMatchEngine();
        EcsMatchEngine.Live live = engine.start(INPUT, rng());
        tickTo(live, live.totalTicks() / 2 + 10);
        live.order(Team.HOME, MatchCommand.Kind.TALK, TeamTalk.DEMAND_MORE.ordinal());
        live.aiTalk(Team.AWAY);
        while (!live.finished()) {
            live.tick();
        }
        EcsMatchResult played = live.result();
        List<MatchCommand> saved = MatchCommand.decode(MatchCommand.encode(live.commands()));
        assertEquals(live.commands(), saved);
        assertTrue(saved.stream().anyMatch(c -> c.kind() == MatchCommand.Kind.TALK && c.side() == Team.HOME));
        assertEquals(played, engine.replay(INPUT, rng(), saved));
        assertNotEquals(engine.play(INPUT, rng()).finalStateHash(), played.finalStateHash(), "a talk changes the match");
    }

    @Test
    void autoTalksAreLoggedAndTheAiRuleIsDeterministic() {
        EcsMatchEngine engine = new EcsMatchEngine();
        EcsMatchEngine.Live live = engine.start(INPUT, rng());
        live.autoTalks(Team.HOME, Team.AWAY);
        while (!live.finished()) {
            live.tick();
        }
        assertEquals(engine.replay(INPUT, rng(), live.commands()), live.result());
        assertEquals(TeamTalk.ROUSE, TeamTalk.aiChoice(-2, 5));
        assertEquals(TeamTalk.DEMAND_MORE, TeamTalk.aiChoice(-1, -5));
        assertEquals(TeamTalk.DEMAND_MORE, TeamTalk.aiChoice(0, 1));
        assertEquals(TeamTalk.CALM, TeamTalk.aiChoice(0, -1));
        assertEquals(TeamTalk.CALM, TeamTalk.aiChoice(1, 0));
        assertEquals(TeamTalk.NONE, TeamTalk.aiChoice(3, 0));
    }

    @Test
    void noTalkIsTheMatchOfToday() {
        EcsMatchEngine engine = new EcsMatchEngine();
        EcsMatchResult plain = engine.play(INPUT, rng());
        assertEquals(plain, engine.replay(INPUT, rng(), List.of(MatchCommand.talk(0, Team.HOME, TeamTalk.NONE))));
    }
}

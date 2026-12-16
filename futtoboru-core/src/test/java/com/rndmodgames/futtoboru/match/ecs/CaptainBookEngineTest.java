package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.ai.CaptainBook;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.body.Traits;
import com.rndmodgames.futtoboru.match.ecs.pitch.MatchEnds;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * TAC-05: the captain's book on the ECS engine. Its triggers fire at dead balls as logged orders (a replay of the log
 * plays the same match), a plan of the book takes hold by the era's bench rule (1888: only at the break), the
 * captain's adherence follows his leadership and football sense, and a side with no book plays as before.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class CaptainBookEngineTest {

    private static final int HALF_MINUTES = 2;

    /** eleven men in 2-3-5 rated {@code r} in everything */
    private static TeamSheet sheet(double r) {
        List<AthleteInputs> men = new ArrayList<>();
        for (Shape.Slot s : Shape.TWO_THREE_FIVE.slots()) {
            men.add(new AthleteInputs(s.position(), r, r, r, r, r, r, 25, 1.0, null, r, r, r, r, r, r, r,
                    Traits.uniform(r)));
        }
        return new TeamSheet(Shape.TWO_THREE_FIVE, men);
    }

    private static List<TacticKnobs> neutral() {
        List<TacticKnobs> k = new ArrayList<>();
        for (int i = 0; i < TeamInstruction.values().length; i++) {
            k.add(TacticKnobs.NEUTRAL);
        }
        return k;
    }

    /** whatever the score at the break: the chasing plan (1-2-7, dribbling); a heavy ground: go to the man */
    private static CaptainBook book() {
        List<CaptainBook.Rule> rules = List.of(
                new CaptainBook.Rule(CaptainBook.When.LEVEL_AT_HALF, 0, CaptainBook.Then.CHASING, null),
                new CaptainBook.Rule(CaptainBook.When.AHEAD_AT_HALF, 0, CaptainBook.Then.CHASING, null),
                new CaptainBook.Rule(CaptainBook.When.BEHIND_AT_HALF, 0, CaptainBook.Then.CHASING, null),
                new CaptainBook.Rule(CaptainBook.When.HEAVY_GROUND, 0, CaptainBook.Then.ORDER, TeamInstruction.PRESS));
        return new CaptainBook(9, rules, new CaptainBook.Plan(Shape.ONE_TWO_SEVEN, TeamStyle.DRIBBLING, neutral()),
                null, true, false);
    }

    private static EcsMatchInput input(String key, CaptainBook homeBook) {
        EcsMatchInput.Side home = new EcsMatchInput.Side(sheet(20), TeamStyle.COMBINATION, List.of(), null, homeBook);
        EcsMatchInput.Side away = new EcsMatchInput.Side(sheet(13), TeamStyle.COMBINATION, List.of(), null);
        return new EcsMatchInput(key, new UniformPitch(Surface.MUDDY, 0.8), 0.0, HALF_MINUTES, home, away, false, 0);
    }

    private static RandomSource rng(String key) {
        return RandomSource.seeded(1888L).fork("match:" + key);
    }

    private static EcsMatchEngine.Live played(EcsMatchInput in) {
        EcsMatchEngine.Live live = new EcsMatchEngine().start(in, rng(in.matchKey()));
        live.autoCaptains(Team.HOME, Team.AWAY);
        while (!live.finished()) {
            live.tick();
        }
        return live;
    }

    private static TeamTacticsComponent tactics(EcsMatchEngine.Live live, Team side) {
        for (Entity e : live.world().engine().getEntitiesFor(Families.all(TeamTacticsComponent.class))) {
            TeamTacticsComponent tc = e.getComponent(TeamTacticsComponent.class);
            if (tc.team == side) {
                return tc;
            }
        }
        throw new AssertionError("no tactics for " + side);
    }

    @Test
    void theBookFiresAsLoggedOrdersAndTheReplayPlaysTheSameMatch() {
        EcsMatchInput in = input("book", book());
        EcsMatchEngine.Live live = played(in);
        long halfTicks = (long) HALF_MINUTES * 60 * new EcsMatchEngine().params().tickHz;
        List<MatchCommand> home = new ArrayList<>();
        for (MatchCommand c : live.commands()) {
            if (c.side() == Team.HOME) {
                home.add(c);
            }
        }
        assertTrue(home.stream().anyMatch(c -> c.kind() == MatchCommand.Kind.INSTRUCTION
                && c.arg() == TeamInstruction.PRESS.ordinal()), "a heavy ground: go to the man " + home);
        MatchCommand switched = home.stream().filter(c -> c.kind() == MatchCommand.Kind.TACTIC).findFirst()
                .orElseThrow(() -> new AssertionError("no plan switch " + home));
        assertEquals(CaptainBook.CHASING, switched.arg());
        assertTrue(switched.tick() >= halfTicks && switched.tick() <= halfTicks + 2,
                "ordered at the break: " + switched.tick() + " / " + halfTicks);
        assertTrue(home.stream().anyMatch(c -> c.kind() == MatchCommand.Kind.SHAPE
                && c.arg() == Shape.ONE_TWO_SEVEN.ordinal()), "with the plan's shape");
        TeamTacticsComponent tc = tactics(live, Team.HOME);
        assertEquals(CaptainBook.CHASING, tc.bookSlot(), "the plan took hold at the break");
        assertEquals(Shape.ONE_TWO_SEVEN, tc.shape);
        assertEquals(TeamStyle.DRIBBLING, tc.style);

        EcsMatchResult r = live.result();
        EcsMatchResult again = new EcsMatchEngine().replay(in, rng(in.matchKey()), live.commands());
        assertEquals(r.finalStateHash(), again.finalStateHash(), "the logged orders replay the same match");
        assertEquals(r.homeGoals(), again.homeGoals());
        assertEquals(r.awayGoals(), again.awayGoals());
        // the log keeps the new order kind
        assertEquals(live.commands(), MatchCommand.decode(MatchCommand.encode(live.commands())));
    }

    @Test
    void theDangerManRuleFiresOnceTheirBestManHasShotTwiceOrScored() {
        CaptainBook danger = new CaptainBook(9,
                List.of(new CaptainBook.Rule(CaptainBook.When.DANGER_MAN_UNMARKED, 0, CaptainBook.Then.ORDER,
                        TeamInstruction.PRESS)),
                null, null, false, false);
        EcsMatchInput.Side home = new EcsMatchInput.Side(sheet(13), TeamStyle.COMBINATION, List.of(), null, danger);
        EcsMatchInput.Side away = new EcsMatchInput.Side(sheet(20), TeamStyle.COMBINATION, List.of(), null);
        EcsMatchInput in = new EcsMatchInput("danger", new UniformPitch(Surface.MUDDY, 0.8), 0.0, 10, home, away,
                false, 0);
        EcsMatchEngine.Live live = played(in);
        int awayShots = 0;
        for (int i = 0; i < live.events().size(); i++) {
            if (live.events().type(i) == com.rndmodgames.futtoboru.match.ecs.events.MatchEventType.SHOT
                    && live.events().get(i).side() == Team.AWAY) {
                awayShots++;
            }
        }
        assertTrue(awayShots >= 2, "the stronger side shot: " + awayShots);
        assertTrue(live.commands().stream().anyMatch(c -> c.side() == Team.HOME
                && c.kind() == MatchCommand.Kind.INSTRUCTION && c.arg() == TeamInstruction.PRESS.ordinal()),
                "the captain went to the man " + live.commands());
        EcsMatchResult r = live.result();
        assertEquals(r.finalStateHash(),
                new EcsMatchEngine().replay(in, rng(in.matchKey()), live.commands()).finalStateHash(), "replays");
    }

    @Test
    void aSideWithNoBookPlaysAsBefore() {
        EcsMatchEngine.Live none = played(input("plain", CaptainBook.NONE));
        EcsMatchInput.Side home = new EcsMatchInput.Side(sheet(20), TeamStyle.COMBINATION, List.of(), null);
        EcsMatchInput.Side away = new EcsMatchInput.Side(sheet(13), TeamStyle.COMBINATION, List.of(), null);
        EcsMatchEngine.Live old = played(new EcsMatchInput("plain", new UniformPitch(Surface.MUDDY, 0.8), 0.0,
                HALF_MINUTES, home, away, false, 0));
        assertEquals(old.commands(), none.commands(), "the captain's own B-17 orders");
        assertEquals(old.result().finalStateHash(), none.result().finalStateHash());
        assertFalse(none.commands().stream().anyMatch(c -> c.kind() == MatchCommand.Kind.TACTIC));
    }

    @Test
    void aPlanTakesHoldOnlyAtTheBreakIn1888() {
        TeamTacticsComponent tc = new TeamTacticsComponent(Team.HOME, Shape.TWO_THREE_FIVE, TeamStyle.COMBINATION,
                new MatchEnds(Team.HOME));
        tc.setBookTactics(CaptainBook.CHASING, neutral().toArray(new TacticKnobs[0]));
        tc.order(MatchCommand.tactic(10, Team.HOME, CaptainBook.CHASING));
        tc.order(MatchCommand.instruction(10, Team.HOME, TeamInstruction.BACKS_UP));
        tc.applyPending(false); // a dead ball in play (1888 bench rule): the order, not the plan
        assertEquals(TeamInstruction.BACKS_UP, tc.instruction);
        assertEquals(CaptainBook.PLAN, tc.bookSlot());
        assertEquals(CaptainBook.CHASING, tc.pendingBookSlot());
        tc.applyPending(true); // the break
        assertEquals(CaptainBook.CHASING, tc.bookSlot());
        assertEquals(-1, tc.pendingBookSlot());
    }

    @Test
    void aBetterCaptainActsSoonerSurerAndMisreadsLess() {
        assertEquals(0, CaptainBook.delayMinutes(1.0), 1e-12);
        assertTrue(CaptainBook.delayMinutes(0.2) > CaptainBook.delayMinutes(0.8));
        assertTrue(CaptainBook.actChance(0.8) > CaptainBook.actChance(0.2));
        assertTrue(CaptainBook.misreadChance(0.2) > CaptainBook.misreadChance(0.8));
        assertEquals(0, CaptainBook.misreadChance(1.0), 1e-12);
        assertTrue(CaptainBook.adherence(0.9, 0.9) > CaptainBook.adherence(0.5, 0.5));
        assertTrue(CaptainBook.adherence(0.5, 0.5) > CaptainBook.adherence(0.1, 0.1));
        assertTrue(CaptainBook.adherence(0.9, 0.1) < CaptainBook.adherence(0.9, 0.9), "football sense counts");
        assertEquals(1.0, CaptainBook.adherence(1, 1), 1e-12);
    }
}

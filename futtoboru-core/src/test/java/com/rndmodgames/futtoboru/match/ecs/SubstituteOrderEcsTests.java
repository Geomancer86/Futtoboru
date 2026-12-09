package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.report.SubstituteWords;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.BenchComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.SubstitutionSystem.Refusal;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.laws.RulesProfile;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * TAC65-08 (START_1965.md 5): the manager's substitute order in the ECS match is a logged command: held until the next
 * dead ball, checked there against the day's rule, the bench and the limit, made or refused with a SUB_REFUSED event
 * (its report line); the same seed and orders replay bit for bit.
 */
class SubstituteOrderEcsTests {

    private static final EraProfile ERA = EraProfile.loadDefault();
    private static final int HURT_SLOT = 4;
    private static final int FIT_SLOT = 7;
    private static final long ORDER_AT = 100;

    private static RulesProfile rules(LocalDate day, String country, String competition) {
        int season = day.getMonthValue() >= 7 ? day.getYear() : day.getYear() - 1;
        return RulesProfile.fromEra(ERA.scoped(day, country, competition, null), season);
    }

    private static RulesProfile league(LocalDate day) {
        return rules(day, "england", "football-league");
    }

    private static EcsMatchEngine engine(RulesProfile rules) {
        PhysicsParams p = new PhysicsParams();
        p.rules = rules;
        return new EcsMatchEngine(p);
    }

    private static EcsMatchInput input(List<AthleteInputs> homeBench) {
        return new EcsMatchInput("tac6508", new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, 1,
                new EcsMatchInput.Side(TeamSheet.stub(Shape.TWO_THREE_FIVE).withBench(homeBench), TeamStyle.DRIBBLING),
                new EcsMatchInput.Side(TeamSheet.stub(Shape.TWO_THREE_FIVE), TeamStyle.DRIBBLING));
    }

    private static RandomSource rng() {
        return RandomSource.seeded(1965L).fork("match:tac6508");
    }

    private static List<AthleteInputs> twoMen() {
        return List.of(AthleteInputs.stub(Position.HALF_BACK), AthleteInputs.stub(Position.CENTRE_FORWARD));
    }

    private static Entity body(MatchWorld world, Team team, int slot) {
        for (Entity e : world.engine().getEntities()) {
            BodyComponent b = e.getComponent(BodyComponent.class);
            if (b != null && b.team == team && b.slot == slot) {
                return e;
            }
        }
        throw new AssertionError("no body " + team + " " + slot);
    }

    private static List<BenchComponent> benchOf(MatchWorld world) {
        List<BenchComponent> out = new ArrayList<>();
        for (Entity e : world.engine().getEntities()) {
            BenchComponent b = e.getComponent(BenchComponent.class);
            if (b != null) {
                out.add(b);
            }
        }
        return out;
    }

    private static PlayStateComponent play(MatchWorld world) {
        for (Entity e : world.engine().getEntities()) {
            PlayStateComponent p = e.getComponent(PlayStateComponent.class);
            if (p != null) {
                return p;
            }
        }
        throw new AssertionError("no laws");
    }

    private static List<MatchEvent> of(MatchEventLog log, MatchEventType type) {
        List<MatchEvent> out = new ArrayList<>();
        for (int i = 0; i < log.size(); i++) {
            if (log.type(i) == type) {
                out.add(log.get(i));
            }
        }
        return out;
    }

    /** One run: the live match, the tick the bench man came on (-1 none) and whether play was dead then. */
    private record Run(EcsMatchEngine.Live live, long onTick, boolean deadThen) {
    }

    /**
     * Plays the match; at tick {@link #ORDER_AT}, once the ball is in play, carries off home's {@code hurt} slot (-1
     * nobody) and orders bench place {@code place} on for {@code slot}.
     */
    private static Run play(RulesProfile rules, List<AthleteInputs> bench, int hurt, int slot, int place) {
        EcsMatchEngine.Live live = engine(rules).start(input(bench), rng());
        MatchWorld world = live.world();
        PlayStateComponent play = play(world);
        boolean ordered = false;
        long onTick = -1;
        boolean dead = false;
        while (!live.finished()) {
            if (!ordered && live.ticksDone() >= ORDER_AT && play.inPlay()) {
                if (hurt >= 0) {
                    body(world, Team.HOME, hurt).getComponent(InjuryComponent.class).injure(InjuryComponent.OFF, 0, 1);
                }
                live.command(MatchCommand.substitute(live.ticksDone(), Team.HOME, slot, place));
                ordered = true;
            }
            boolean before = benchOf(world).stream().anyMatch(b -> b.active);
            live.tick();
            if (!before && benchOf(world).stream().anyMatch(b -> b.active)) {
                onTick = world.tickCount();
                dead = play.stopped();
            }
        }
        return new Run(live, onTick, dead);
    }

    @Test
    void theOrderPacksSlotAndBenchPlaceAndRoundTrips() {
        MatchCommand c = MatchCommand.substitute(321, Team.AWAY, 9, 2);
        assertEquals(9, c.subSlot());
        assertEquals(2, c.subBench());
        assertEquals(List.of(c), MatchCommand.decode(MatchCommand.encode(List.of(c))));
    }

    @Test
    void aLegalInjuryOrderIsMadeAtTheNextDeadBallWithTheManChosen() {
        RulesProfile rules = league(LocalDate.of(1965, 9, 4));
        assertEquals(SubstituteReason.INJURY, rules.substituteReason());
        Run run = play(rules, twoMen(), HURT_SLOT, HURT_SLOT, 1);
        assertTrue(run.onTick() > ORDER_AT);
        assertTrue(run.deadThen(), "only at a dead ball");
        List<BenchComponent> bench = benchOf(run.live().world());
        assertFalse(bench.get(0).active, "the trainer's own pick stays on the bench");
        assertTrue(bench.get(1).active, "the manager's man came on");
        assertEquals(HURT_SLOT, bench.get(1).slot);
        assertEquals(Substitution.Reason.INJURY.ordinal(), bench.get(1).reason);
        assertTrue(of(run.live().events(), MatchEventType.SUB_REFUSED).isEmpty());
        assertEquals(1, of(run.live().events(), MatchEventType.SUBSTITUTION).size());
    }

    @Test
    void anOrderForAFitManIn1965IsRefusedWithALine() {
        Run run = play(league(LocalDate.of(1965, 9, 4)), twoMen(), -1, FIT_SLOT, 0);
        assertEquals(-1, run.onTick());
        List<MatchEvent> refused = of(run.live().events(), MatchEventType.SUB_REFUSED);
        assertEquals(1, refused.size());
        MatchEvent e = refused.get(0);
        assertEquals(Team.HOME, e.side());
        assertEquals(MatchEvent.ref(Team.HOME.ordinal(), FIT_SLOT), e.actor());
        assertEquals(0, e.data() & 0xFF);
        assertEquals(Refusal.NOT_INJURED.ordinal(), e.data() >> 8);

        Match match = new Match();
        match.setEventLog(run.live().events().encode());
        List<String> lines = SubstituteWords.refusedOrderLines(null, match, key -> key + " {0}|{1}|{2}");
        assertEquals(List.of(Refusal.NOT_INJURED.key() + " ?|?|?"), lines);
    }

    @Test
    void fromAugust1967AFitManMayBeTakenOff() {
        RulesProfile rules = league(LocalDate.of(1967, 9, 2));
        assertEquals(SubstituteReason.ANY, rules.substituteReason());
        Run run = play(rules, twoMen(), -1, FIT_SLOT, 1);
        assertTrue(run.deadThen());
        BenchComponent on = benchOf(run.live().world()).get(1);
        assertTrue(on.active);
        assertEquals(FIT_SLOT, on.slot);
        assertEquals(Substitution.Reason.TACTICAL.ordinal(), on.reason);
    }

    @Test
    void scotlandHasNoSubstituteBeforeThe13thOfAugust1966() {
        assertFalse(rules(LocalDate.of(1966, 8, 12), "scotland", "scottish-league").substitutesAllowed());
        assertTrue(rules(LocalDate.of(1966, 8, 13), "scotland", "scottish-league").substitutesAllowed());
        Run run = play(rules(LocalDate.of(1966, 8, 12), "scotland", "scottish-league"), twoMen(), HURT_SLOT,
                HURT_SLOT, 0);
        assertEquals(-1, run.onTick());
        List<MatchEvent> refused = of(run.live().events(), MatchEventType.SUB_REFUSED);
        assertEquals(1, refused.size());
        assertEquals(Refusal.NO_SUBSTITUTES.ordinal(), refused.get(0).data() >> 8);
    }

    @Test
    void anEmptyBenchPlaceAndASecondChangeAreRefused() {
        RulesProfile rules = league(LocalDate.of(1965, 9, 4));
        Run noMan = play(rules, twoMen(), HURT_SLOT, HURT_SLOT, 5);
        assertEquals(Refusal.NO_MAN.ordinal(),
                of(noMan.live().events(), MatchEventType.SUB_REFUSED).get(0).data() >> 8);

        EcsMatchEngine.Live live = engine(rules).start(input(twoMen()), rng());
        MatchWorld world = live.world();
        PlayStateComponent play = play(world);
        boolean ordered = false;
        while (!live.finished()) {
            if (!ordered && live.ticksDone() >= ORDER_AT && play.inPlay()) {
                body(world, Team.HOME, HURT_SLOT).getComponent(InjuryComponent.class).injure(InjuryComponent.OFF, 0, 1);
                body(world, Team.HOME, 2).getComponent(InjuryComponent.class).injure(InjuryComponent.OFF, 0, 1);
                live.command(MatchCommand.substitute(live.ticksDone(), Team.HOME, HURT_SLOT, 0));
                live.command(MatchCommand.substitute(live.ticksDone(), Team.HOME, 2, 1));
                ordered = true;
            }
            live.tick();
        }
        assertEquals(1, of(live.events(), MatchEventType.SUBSTITUTION).size(), "1965: one substitute a match");
        List<MatchEvent> refused = of(live.events(), MatchEventType.SUB_REFUSED);
        assertEquals(1, refused.size());
        assertEquals(Refusal.LIMIT.ordinal(), refused.get(0).data() >> 8);
    }

    @Test
    void aMatchWithAnOrderReplaysBitForBit() {
        RulesProfile rules = league(LocalDate.of(1965, 9, 4));
        Run watched = play(rules, twoMen(), HURT_SLOT, HURT_SLOT, 1);
        EcsMatchResult first = watched.live().result();
        List<MatchCommand> orders = List.copyOf(watched.live().commands());
        assertEquals(1, orders.size());
        // the replay: the same seed and the logged orders, without the test's hand on the injury: so carry him off
        // at the same tick through the live match, exactly as the watched run did
        EcsMatchEngine.Live live = engine(rules).start(input(twoMen()), rng());
        for (MatchCommand c : MatchCommand.decode(MatchCommand.encode(orders))) {
            live.command(c);
        }
        while (!live.finished()) {
            if (live.ticksDone() == orders.get(0).tick()) {
                body(live.world(), Team.HOME, HURT_SLOT).getComponent(InjuryComponent.class)
                        .injure(InjuryComponent.OFF, 0, 1);
            }
            live.tick();
        }
        EcsMatchResult again = live.result();
        assertEquals(first.finalStateHash(), again.finalStateHash());
        assertEquals(first.events().encode(), again.events().encode());
        assertEquals(first, again);
    }

    @Test
    void aRefusedOrderReplaysThroughTheEngineReplay() {
        RulesProfile rules = league(LocalDate.of(1965, 9, 4));
        Run watched = play(rules, twoMen(), -1, FIT_SLOT, 0);
        EcsMatchResult first = watched.live().result();
        EcsMatchResult again = engine(rules).replay(input(twoMen()), rng(), watched.live().commands());
        assertEquals(first.finalStateHash(), again.finalStateHash());
        assertEquals(first.events().encode(), again.events().encode());
    }

    @Test
    void anOrderThatChangesNothingLeavesTheHashAsWithoutIt() {
        // a refused order moves no simulated bit: the state hash equals the match without any order
        RulesProfile rules = league(LocalDate.of(1965, 9, 4));
        EcsMatchResult refused = play(rules, twoMen(), -1, FIT_SLOT, 0).live().result();
        EcsMatchResult none = engine(rules).play(input(twoMen()), rng());
        assertEquals(none.finalStateHash(), refused.finalStateHash());
    }
}

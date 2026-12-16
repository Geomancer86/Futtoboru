package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteWindow;
import com.rndmodgames.futtoboru.match.ecs.body.SubstitutionSystem;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.BenchComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.laws.RulesProfile;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * SUB-05b (D73, ERA_RULES_1946_1966.md 6.2-6.4): the ECS {@code SubstitutionSystem} brings a named man on at the next
 * dead ball when the season's rule allows it (INJURY 1965, ANY 1967, none before), within the limit, taking over the
 * departing man's slot; the same seed gives the same hash.
 */
@Tag("slow") // D111: 2.8 s, over the 2 s of a per-merge test
class SubstitutionSystemTests {

    private static final EraProfile ERA = EraProfile.loadDefault();
    /** Home's original slot hurt in these tests (a half-back in 2-3-5). */
    private static final int HURT_SLOT = 4;

    private static RulesProfile league(LocalDate day) {
        int season = day.getMonthValue() >= 7 ? day.getYear() : day.getYear() - 1;
        return RulesProfile.fromEra(ERA.scoped(day, "england", "football-league", null), season);
    }

    /** {@code r} with another substitutes rule (the keeper-only rule has no English date). */
    private static RulesProfile withSubs(RulesProfile r, int max, SubstituteReason reason) {
        return new RulesProfile(r.seasonStartYear(), r.offsideOpponents(), r.offsideOwnHalfExempt(),
                r.refereeOnField(), r.penalties(), r.keeperChargeProtected(), r.keeperHandling(), r.restartLaws(),
                r.refereeFullControl(), r.restartDistanceYd(), r.refereeFreeKickWithoutAppeal(),
                r.refereeActsWithoutAppeal(), r.penaltyKickerSecondTouch(), r.dangerousPlay(), r.penaltyForPushing(),
                r.addedTime(), r.advantage(), r.handballIntentOnly(), max, max, reason);
    }

    private static EcsMatchEngine engine(RulesProfile rules) {
        PhysicsParams p = new PhysicsParams();
        p.rules = rules;
        return new EcsMatchEngine(p);
    }

    private static EcsMatchInput input(List<AthleteInputs> homeBench) {
        return input(homeBench, 1);
    }

    private static EcsMatchInput input(List<AthleteInputs> homeBench, int halfMinutes) {
        return new EcsMatchInput("sub05b", new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, halfMinutes,
                new EcsMatchInput.Side(TeamSheet.stub(Shape.TWO_THREE_FIVE).withBench(homeBench), TeamStyle.DRIBBLING),
                new EcsMatchInput.Side(TeamSheet.stub(Shape.TWO_THREE_FIVE), TeamStyle.DRIBBLING));
    }

    private static RandomSource rng() {
        return RandomSource.seeded(1965L).fork("match:sub05b");
    }

    private static List<AthleteInputs> bench(Position... positions) {
        List<AthleteInputs> out = new ArrayList<>();
        for (Position p : positions) {
            out.add(AthleteInputs.stub(p));
        }
        return out;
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

    private static List<MatchEvent> subs(MatchEventLog log) {
        List<MatchEvent> out = new ArrayList<>();
        for (int i = 0; i < log.size(); i++) {
            if (log.type(i) == MatchEventType.SUBSTITUTION) {
                out.add(log.get(i));
            }
        }
        return out;
    }

    /** What one run saw: the tick and phase each substitute came on, and the finished match. */
    private record Run(EcsMatchEngine.Live live, List<Long> onTicks, boolean allOnAtDeadBall, long hurtTick) {
    }

    /**
     * Plays the match, carrying off home's {@code hurt} slots (in order) once the ball is in play after
     * {@code fromTick}; notes each substitute's tick and whether play was dead then.
     */
    private static Run play(RulesProfile rules, List<AthleteInputs> homeBench, int severity, int... hurt) {
        EcsMatchEngine.Live live = engine(rules).start(input(homeBench), rng());
        MatchWorld world = live.world();
        PlayStateComponent play = play(world);
        List<Long> on = new ArrayList<>();
        boolean dead = true;
        long hurtTick = -1;
        while (!live.finished()) {
            if (hurtTick < 0 && live.ticksDone() >= 100 && play.inPlay()) {
                for (int slot : hurt) {
                    body(world, Team.HOME, slot).getComponent(InjuryComponent.class).injure(severity, 0, 1);
                }
                hurtTick = world.tickCount();
            }
            int before = (int) benchOf(world).stream().filter(b -> b.active).count();
            live.tick();
            int after = (int) benchOf(world).stream().filter(b -> b.active).count();
            if (after > before) {
                on.add(world.tickCount());
                dead &= play.stopped();
            }
        }
        return new Run(live, on, dead, hurtTick);
    }

    @Test
    void anInjuredManIsReplacedAtTheNextDeadBallIn1965() {
        RulesProfile rules = league(LocalDate.of(1965, 9, 4));
        assertEquals(SubstituteReason.INJURY, rules.substituteReason());
        Run run = play(rules, bench(Position.HALF_BACK), InjuryComponent.OFF, HURT_SLOT);
        assertTrue(run.hurtTick() > 0);
        assertEquals(1, run.onTicks().size(), "one substitute came on");
        assertTrue(run.allOnAtDeadBall(), "only at a dead ball");
        assertTrue(run.onTicks().get(0) > run.hurtTick());
        MatchWorld world = run.live().world();
        BenchComponent sub = benchOf(world).get(0);
        assertTrue(sub.active);
        assertEquals(HURT_SLOT, sub.slot);
        assertEquals(Substitution.Reason.INJURY.ordinal(), sub.reason);
        // the slot plays on with the new man: unhurt, on the field, his own position
        Entity slot = body(world, Team.HOME, HURT_SLOT);
        InjuryComponent inj = slot.getComponent(InjuryComponent.class);
        assertFalse(inj.isOff());
        assertFalse(inj.carriedOff);
        assertEquals(Position.HALF_BACK, slot.getComponent(AthleteComponent.class).position);
        List<MatchEvent> events = subs(run.live().events());
        assertEquals(1, events.size());
        MatchEvent e = events.get(0);
        assertEquals(Team.HOME, e.side());
        assertEquals(MatchEvent.ref(Team.HOME.ordinal(), HURT_SLOT), e.actor());
        assertEquals(0, e.data() & 0xFF);
        assertEquals(Substitution.Reason.INJURY.ordinal(), e.data() >> 8);
        assertEquals("voice_sub_on", com.rndmodgames.futtoboru.match.ecs.body.SubstitutionSystem.VOICE_KEY);
        assertNotNull(run.live().result());
    }

    @Test
    void aKnockIsNoReasonToReplaceAMan() {
        Run run = play(league(LocalDate.of(1965, 9, 4)), bench(Position.HALF_BACK), InjuryComponent.KNOCK, HURT_SLOT);
        assertTrue(run.onTicks().isEmpty());
    }

    @Test
    void anyReasonIn1967ReplacesTheInjuredManToo() {
        RulesProfile rules = league(LocalDate.of(1967, 9, 2));
        assertEquals(SubstituteReason.ANY, rules.substituteReason());
        Run run = play(rules, bench(Position.HALF_BACK), InjuryComponent.PASSENGER, HURT_SLOT);
        assertEquals(1, run.onTicks().size());
        assertTrue(run.allOnAtDeadBall());
        assertEquals(HURT_SLOT, benchOf(run.live().world()).get(0).slot);
    }

    @Test
    void underAnyTheTrainerTakesOffATiredManInTheSecondHalf() {
        RulesProfile rules = league(LocalDate.of(1967, 9, 2));
        EcsMatchEngine.Live live = engine(rules).start(input(bench(Position.CENTRE_FORWARD), 2), rng());
        MatchWorld world = live.world();
        AthleteComponent tired = body(world, Team.HOME, 7).getComponent(AthleteComponent.class);
        while (!live.finished()) {
            tired.reserve = Math.min(tired.reserve, 0.2); // spent before the change of ends
            live.tick();
            if (benchOf(world).get(0).active) {
                break;
            }
        }
        BenchComponent sub = benchOf(world).get(0);
        assertTrue(sub.active, "the trainer's change was made");
        assertEquals(Substitution.Reason.TACTICAL.ordinal(), sub.reason);
        assertEquals(7, sub.slot);
        assertTrue(play(world).half == 2);
        assertTrue(play(world).stopped());
    }

    @Test
    void noSubstituteBefore1965() {
        RulesProfile rules = league(LocalDate.of(1964, 12, 26));
        assertFalse(rules.substitutesAllowed());
        Run run = play(rules, bench(Position.HALF_BACK), InjuryComponent.OFF, HURT_SLOT);
        assertTrue(run.onTicks().isEmpty());
        assertFalse(benchOf(run.live().world()).get(0).active);
        assertTrue(subs(run.live().events()).isEmpty());
        assertTrue(body(run.live().world(), Team.HOME, HURT_SLOT).getComponent(InjuryComponent.class).isOff());
    }

    @Test
    void theLimitIsRespected() {
        Run run = play(league(LocalDate.of(1965, 9, 4)), bench(Position.HALF_BACK, Position.FULL_BACK),
                InjuryComponent.OFF, HURT_SLOT, 2);
        assertEquals(1, run.onTicks().size(), "1965: one substitute a match");
        assertEquals(1, benchOf(run.live().world()).stream().filter(b -> b.active).count());
    }

    @Test
    void theKeeperOnlyRuleReplacesOnlyTheKeeperWithTheReserveKeeper() {
        RulesProfile keeperOnly = withSubs(league(LocalDate.of(1965, 9, 4)), 1, SubstituteReason.GOALKEEPER_INJURY);
        Run outfield = play(keeperOnly, bench(Position.HALF_BACK, Position.GOALKEEPER), InjuryComponent.OFF,
                HURT_SLOT);
        assertTrue(outfield.onTicks().isEmpty());
        Run keeper = play(keeperOnly, bench(Position.HALF_BACK, Position.GOALKEEPER), InjuryComponent.OFF, 0);
        assertEquals(1, keeper.onTicks().size());
        BenchComponent on = benchOf(keeper.live().world()).stream().filter(b -> b.active).findFirst().orElseThrow();
        assertEquals(1, on.benchIndex, "the reserve keeper");
        assertEquals(0, on.slot);
        assertEquals(Substitution.Reason.KEEPER.ordinal(), on.reason);
        AthleteComponent inGoal = body(keeper.live().world(), Team.HOME, 0).getComponent(AthleteComponent.class);
        assertTrue(inGoal.isKeeper());
    }

    @Test
    void sameSeedSameHash() {
        RulesProfile rules = league(LocalDate.of(1965, 9, 4));
        EcsMatchResult a = play(rules, bench(Position.HALF_BACK), InjuryComponent.OFF, HURT_SLOT).live().result();
        EcsMatchResult b = play(rules, bench(Position.HALF_BACK), InjuryComponent.OFF, HURT_SLOT).live().result();
        assertEquals(a, b);
        assertEquals(a.finalStateHash(), b.finalStateHash());
        EcsMatchResult none = play(league(LocalDate.of(1964, 12, 26)), bench(Position.HALF_BACK),
                InjuryComponent.OFF, HURT_SLOT).live().result();
        assertNotEquals(a.finalStateHash(), none.finalStateHash());
    }

    @Test
    void theInstantPickAndCheckAreShared() {
        assertEquals(1, InstantSubstitutes.pickIndex(List.of(Position.HALF_BACK, Position.GOALKEEPER), true, false));
        assertEquals(0, InstantSubstitutes.pickIndex(List.of(Position.HALF_BACK, Position.GOALKEEPER), false, false));
        assertEquals(-1, InstantSubstitutes.pickIndex(List.of(), false, false));
        assertTrue(InstantSubstitutes.replaceable(true, false, 85));
        assertTrue(InstantSubstitutes.replaceable(false, true, 69));
        assertFalse(InstantSubstitutes.replaceable(false, true, 70));
        assertFalse(InstantSubstitutes.replaceable(false, false, 10));
    }

    /** ERA-SUBWIN: {@code r} with the substitute window of {@code window}. */
    private static RulesProfile withWindow(RulesProfile r, SubstituteWindow window) {
        return new RulesProfile(r.seasonStartYear(), r.offsideOpponents(), r.offsideOwnHalfExempt(),
                r.refereeOnField(), r.penalties(), r.keeperChargeProtected(), r.keeperHandling(), r.restartLaws(),
                r.refereeFullControl(), r.restartDistanceYd(), r.refereeFreeKickWithoutAppeal(),
                r.refereeActsWithoutAppeal(), r.penaltyKickerSecondTouch(), r.dangerousPlay(), r.penaltyForPushing(),
                r.addedTime(), r.advantage(), r.handballIntentOnly(), r.maxSubstitutes(), r.substitutesNamed(),
                r.substituteReason(), window);
    }

    /** Substitutes that came on when home's {@code HURT_SLOT} man is carried off in the second half. */
    private static long secondHalfSubs(RulesProfile rules) {
        EcsMatchEngine.Live live = engine(rules).start(input(bench(Position.HALF_BACK), 3), rng());
        MatchWorld world = live.world();
        PlayStateComponent play = play(world);
        boolean hurt = false;
        while (!live.finished()) {
            if (!hurt && play.half == 2 && world.tickCount() > play.secondHalfFrom() + 20 && play.inPlay()) {
                body(world, Team.HOME, HURT_SLOT).getComponent(InjuryComponent.class).injure(InjuryComponent.OFF, 0, 1);
                hurt = true;
            }
            live.tick();
        }
        assertTrue(hurt, "the second half was played");
        return benchOf(world).stream().filter(b -> b.active).count();
    }

    @Test
    void underIntervalNoManComesOnInTheSecondHalfAndAnOrderIsRefused() {
        RulesProfile any = league(LocalDate.of(1965, 9, 4));
        assertEquals(SubstituteWindow.ANY, any.substituteWindow());
        assertEquals(1, secondHalfSubs(any), "ANY: the second half's injury is replaced");
        RulesProfile interval = withWindow(any, SubstituteWindow.INTERVAL);
        assertEquals(0, secondHalfSubs(interval), "INTERVAL: no change after the interval");
        assertEquals(SubstitutionSystem.Refusal.AFTER_INTERVAL,
                SubstitutionSystem.check(interval, true, true, 0, true, false, false));
        assertNull(SubstitutionSystem.check(interval, true, true, 0, true, false, true));
        assertNull(SubstitutionSystem.check(any, true, true, 0, true, false));
    }

    @Test
    void underIntervalAFirstHalfInjuryIsStillReplaced() {
        RulesProfile interval = withWindow(league(LocalDate.of(1965, 9, 4)), SubstituteWindow.INTERVAL);
        Run run = play(interval, bench(Position.HALF_BACK), InjuryComponent.OFF, HURT_SLOT);
        assertEquals(1, run.onTicks().size());
    }
}

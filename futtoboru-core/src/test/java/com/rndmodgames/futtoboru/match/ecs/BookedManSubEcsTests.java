package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes;
import com.rndmodgames.futtoboru.match.ecs.ai.Captain;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.laws.RulesProfile;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * TAC65-10 (START_1965.md, ERA_RULES_1946_1966 6.4 ANY): from the any-reason rule the AI takes off a man whose name the
 * referee took, at a dead ball after 60', through the logged substitute order the manager uses (so the match replays
 * bit for bit from its orders); in 1965-66 (injury only) it never does and the match is the same as without the AI.
 */
class BookedManSubEcsTests {

    private static final EraProfile ERA = EraProfile.loadDefault();
    /** A seed whose short match sees a man with his name taken in the last half hour (found once, pinned). */
    private static final long SEED = 27;

    private static RulesProfile league(LocalDate day) {
        int season = day.getMonthValue() >= 7 ? day.getYear() : day.getYear() - 1;
        return RulesProfile.fromEra(ERA.scoped(day, "england", "football-league", null), season);
    }

    private static EcsMatchEngine engine(RulesProfile rules) {
        PhysicsParams p = new PhysicsParams();
        p.rules = rules;
        return new EcsMatchEngine(p);
    }

    private static EcsMatchInput input() {
        return new EcsMatchInput("tac6510", new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, 1,
                new EcsMatchInput.Side(TeamSheet.stub(Shape.TWO_THREE_FIVE).withBench(List.of(
                        AthleteInputs.stub(Position.HALF_BACK), AthleteInputs.stub(Position.CENTRE_FORWARD))),
                        TeamStyle.DRIBBLING),
                new EcsMatchInput.Side(TeamSheet.stub(Shape.TWO_THREE_FIVE).withBench(List.of(
                        AthleteInputs.stub(Position.HALF_BACK))), TeamStyle.DRIBBLING));
    }

    private static RandomSource rng() {
        return RandomSource.seeded(SEED).fork("match:tac6510");
    }

    /** An AI order seen as it was given: the order, the fouls given against the man then, the minute. */
    private record Seen(MatchCommand order, int fouls, double minute) {
    }

    private record Run(EcsMatchEngine.Live live, List<Seen> orders) {
    }

    private static Run play(RulesProfile rules, boolean ai) {
        EcsMatchEngine.Live live = engine(rules).start(input(), rng());
        if (ai) {
            live.autoSubs(Team.HOME, Team.AWAY);
        }
        long halfTicks = (long) input().halfMinutes() * 60L * new PhysicsParams().tickHz;
        List<Seen> seen = new ArrayList<>();
        while (!live.finished()) {
            int before = live.commands().size();
            live.tick();
            for (int k = before; k < live.commands().size(); k++) {
                MatchCommand c = live.commands().get(k);
                if (c.kind() == MatchCommand.Kind.SUBSTITUTE) {
                    seen.add(new Seen(c, live.foulsGiven(c.side(), c.subSlot()),
                            Captain.minute(live.ticksDone(), halfTicks)));
                }
            }
        }
        return new Run(live, seen);
    }

    @Test
    void from1967TheAiTakesOffAManWhoseNameWasTaken() {
        RulesProfile rules = league(LocalDate.of(1968, 9, 7));
        assertEquals(SubstituteReason.ANY, rules.substituteReason(), "any reason in 1968-69");
        Run run = play(rules, true);
        assertEquals(1, run.orders().size(), "one booked man taken off: " + run.orders());
        Seen s = run.orders().get(0);
        assertTrue(s.fouls() >= InstantSubstitutes.NAME_TAKEN_FOULS, "his name was taken: " + s.fouls());
        assertTrue(s.minute() >= InstantSubstitutes.BOOKED_FROM, "after 60': " + s.minute());
        EcsMatchResult r = run.live().result();
        int ref = MatchEvent.ref(s.order().side().ordinal(), s.order().subSlot());
        boolean changed = false;
        for (MatchEvent e : r.events().of(MatchEventType.SUBSTITUTION)) {
            if (e.actor() == ref && e.data() >> 8 == Substitution.Reason.TACTICAL.ordinal()) {
                changed = true;
            }
        }
        assertTrue(changed, "the referee let the change be made, a tactical one");
        assertTrue(r.events().of(MatchEventType.SUB_REFUSED).isEmpty(), "never refused");

        // the replay: the same seed and the logged orders, no AI: bit for bit
        EcsMatchResult again = engine(rules).replay(input(), rng(), run.live().commands());
        assertEquals(r.finalStateHash(), again.finalStateHash(), "bit-identical replay");
        assertEquals(r.events().encode(), again.events().encode(), "the same events");
    }

    @Test
    void in1965TheAiNeverTakesOffABookedMan() {
        RulesProfile rules = league(LocalDate.of(1965, 9, 4));
        assertEquals(SubstituteReason.INJURY, rules.substituteReason(), "injury only in 1965-66");
        Run withAi = play(rules, true);
        Run without = play(rules, false);
        assertTrue(withAi.orders().isEmpty(), "no booked-man order: " + withAi.orders());
        assertEquals(without.live().result().finalStateHash(), withAi.live().result().finalStateHash(),
                "the match is the same as before");
        assertEquals(without.live().result().events().encode(), withAi.live().result().events().encode());
    }
}

package com.rndmodgames.futtoboru.match.ecs.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.MurkOrder;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.Sight;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.pitch.MatchEnds;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * ORD-FOG: the secretary's order for a murky day sets how far a side adapts. Left to the captain it plays as
 * ENG-SIGHT-c did (an order or a place note for the long ball holds part back); "keep it on the ground" takes the
 * whole shift whatever the orders and notes; "play our usual game" holds every part of it back by
 * {@link AiParams#sightUsualHold}. A clear day changes nothing under any order; the report keeps the order.
 */
class MurkOrderShiftTest {

    private static final AiParams P = new AiParams();
    private static final SightAdaptation FOG = new SightAdaptation(new Sight(80, List.of()), P, 50, 32);
    private static final TacticKnobs LONG_BALL = TacticKnobs.of(Map.of("loftUtility", 0.5), null, null, null);
    private static final TacticKnobs.Knob[] SHIFTED = { TacticKnobs.Knob.LOFT_UTILITY, TacticKnobs.Knob.PASS_FACTOR,
            TacticKnobs.Knob.SHORT_PASS_BIAS_M, TacticKnobs.Knob.BACK_LINE_M, TacticKnobs.Knob.KEEPER_HOME,
            TacticKnobs.Knob.WINGER_WIDTH };

    private static TacticKnobs adapt(TacticKnobs base, TeamInstruction order, MurkOrder murk) {
        return FOG.adapt(base, TeamStyle.DRIBBLING, order, murk, P.sightSteps);
    }

    @Test
    void leftToTheCaptainItPlaysAsBefore() {
        for (TeamInstruction order : TeamInstruction.values()) {
            TacticKnobs before = FOG.adapt(LONG_BALL, TeamStyle.DRIBBLING, order, P.sightSteps);
            TacticKnobs captain = adapt(LONG_BALL, order, MurkOrder.CAPTAIN);
            TacticKnobs unset = adapt(LONG_BALL, order, null);
            for (TacticKnobs.Knob k : TacticKnobs.Knob.values()) {
                assertEquals(before.value(k), captain.value(k), 1e-12, order + " " + k);
                assertEquals(before.value(k), unset.value(k), 1e-12, order + " " + k + " (null)");
            }
        }
    }

    @Test
    void keepItOnTheGroundTakesTheWholeShiftWhateverTheOrders() {
        TacticKnobs free = adapt(LONG_BALL, TeamInstruction.NONE, MurkOrder.CAPTAIN);
        for (TeamInstruction order : new TeamInstruction[] { TeamInstruction.LONG_KICKS, TeamInstruction.BACKS_UP,
                TeamInstruction.WINGS }) {
            TacticKnobs ground = adapt(LONG_BALL, order, MurkOrder.GROUND);
            TacticKnobs captain = adapt(LONG_BALL, order, MurkOrder.CAPTAIN);
            for (TacticKnobs.Knob k : SHIFTED) {
                assertEquals(free.value(k), ground.value(k), 1e-12, order + " " + k + ": nothing held back");
            }
            boolean someHeld = false;
            for (TacticKnobs.Knob k : SHIFTED) {
                someHeld |= Math.abs(captain.value(k) - free.value(k)) > 1e-9;
            }
            assertTrue(someHeld, order + ": left to the captain the order holds part of it back");
        }
        // a man's place note for the long ball: under "on the ground" he comes down with the rest
        TacticKnobs noted = TacticKnobs.of(Map.of(), Map.of(Position.CENTRE_HALF, Map.of("loftUtility", 0.4)), null,
                null);
        TacticKnobs ground = FOG.adapt(noted, TeamStyle.COMBINATION, TeamInstruction.NONE, MurkOrder.GROUND,
                P.sightSteps);
        TacticKnobs captain = FOG.adapt(noted, TeamStyle.COMBINATION, TeamInstruction.NONE, MurkOrder.CAPTAIN,
                P.sightSteps);
        double side = ground.of(TacticKnobs.Knob.LOFT_UTILITY, Position.FULL_BACK);
        assertEquals(side, ground.of(TacticKnobs.Knob.LOFT_UTILITY, Position.CENTRE_HALF) - 0.4, 1e-12);
        assertTrue(captain.of(TacticKnobs.Knob.LOFT_UTILITY, Position.CENTRE_HALF) - 0.4 > side,
                "left to the captain the noted man keeps kicking long");
    }

    @Test
    void ourUsualGameHoldsEveryPartBack() {
        double keep = 1 - P.sightUsualHold;
        TacticKnobs free = adapt(LONG_BALL, TeamInstruction.NONE, MurkOrder.GROUND);
        TacticKnobs usual = adapt(LONG_BALL, TeamInstruction.NONE, MurkOrder.USUAL);
        for (TacticKnobs.Knob k : SHIFTED) {
            double base = LONG_BALL.value(k);
            assertEquals((free.value(k) - base) * keep, usual.value(k) - base, 1e-12, k.name());
        }
        // an order on top does not hold it back twice
        TacticKnobs usualKicks = adapt(LONG_BALL, TeamInstruction.LONG_KICKS, MurkOrder.USUAL);
        assertEquals(usual.value(TacticKnobs.Knob.LOFT_UTILITY), usualKicks.value(TacticKnobs.Knob.LOFT_UTILITY),
                1e-12);
        assertTrue(usual.value(TacticKnobs.Knob.LOFT_UTILITY) > free.value(TacticKnobs.Knob.LOFT_UTILITY),
                "the usual game keeps more of the long ball");
    }

    @Test
    void aClearDayChangesNothingUnderAnyOrder() {
        for (MurkOrder murk : MurkOrder.values()) {
            assertSame(LONG_BALL, FOG.adapt(LONG_BALL, TeamStyle.DRIBBLING, TeamInstruction.NONE, murk, 0), murk.name());
        }
    }

    @Test
    void theLowerGameIsHeldByTheOrderInForce() {
        assertTrue(SightAdaptation.holdsLoft(TeamInstruction.LONG_KICKS, MurkOrder.CAPTAIN));
        assertFalse(SightAdaptation.holdsLoft(TeamInstruction.NONE, MurkOrder.CAPTAIN));
        assertFalse(SightAdaptation.holdsLoft(TeamInstruction.LONG_KICKS, MurkOrder.GROUND));
        assertTrue(SightAdaptation.holdsLoft(TeamInstruction.NONE, MurkOrder.USUAL));
    }

    @Test
    void theSideKeepsItsOrderForTheReport() {
        TeamTacticsComponent ground = side(Team.HOME, MurkOrder.GROUND);
        TeamTacticsComponent usual = side(Team.AWAY, MurkOrder.USUAL);
        for (TeamTacticsComponent tc : new TeamTacticsComponent[] { ground, usual }) {
            tc.sightAt(1);
            tc.knobs();
        }
        assertEquals(MurkOrder.GROUND, ground.sightPeakOrder());
        assertFalse(ground.sightPeakHeld());
        assertTrue(usual.sightPeakHeld());
        String saved = SightAdaptation.encode(ground, usual);
        assertEquals(new SightAdaptation.Shift(SightAdaptation.Cause.FOG, 1000, false, MurkOrder.GROUND),
                SightAdaptation.decode(saved, true), saved);
        assertEquals(new SightAdaptation.Shift(SightAdaptation.Cause.FOG, 1000, true, MurkOrder.USUAL),
                SightAdaptation.decode(saved, false), saved);
        // the old form (ENG-SIGHT-c) still reads, left to the captain
        assertEquals(new SightAdaptation.Shift(SightAdaptation.Cause.FOG, 1800, true), SightAdaptation.decode(
                "f1000|f1800h", false));
        assertEquals(MurkOrder.CAPTAIN, SightAdaptation.decode("f1000|f1800h", false).order());
        assertNull(SightAdaptation.decode("|fG", true));
    }

    private static TeamTacticsComponent side(Team team, MurkOrder murk) {
        TeamTacticsComponent tc = new TeamTacticsComponent(team, Shape.TWO_THREE_FIVE, TeamStyle.COMBINATION,
                new MatchEnds(Team.HOME));
        tc.setSight(FOG);
        tc.setMurkOrder(murk);
        return tc;
    }
}

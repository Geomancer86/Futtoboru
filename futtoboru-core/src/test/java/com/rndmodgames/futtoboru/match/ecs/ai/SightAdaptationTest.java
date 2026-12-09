package com.rndmodgames.futtoboru.match.ecs.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.Sight;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.pitch.MatchEnds;
import com.rndmodgames.futtoboru.match.ecs.pitch.Rect;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * ENG-SIGHT-c: the sides adapt to what they cannot see. The shift grows with the murk (fog under 160 m of visibility,
 * unlit patches, dusk), is larger for a long-ball side, and an order or a place note for the long ball holds part of it
 * back; a clear day changes nothing (the tactic itself).
 */
class SightAdaptationTest {

    private static final double HL = 50;
    private static final double HW = 32;
    private static final AiParams P = new AiParams();
    private static final TacticKnobs LONG_BALL = TacticKnobs.of(Map.of("loftUtility", 0.5), null, null, null);

    private static SightAdaptation fog(double visibilityM) {
        return new SightAdaptation(new Sight(visibilityM, List.of()), P, HL, HW);
    }

    private static double v(TacticKnobs t, TacticKnobs.Knob k) {
        return t.value(k);
    }

    @Test
    void theMurkGrowsAsTheFogThickens() {
        assertEquals(0, fog(400).murk(10), "a thin mist changes nothing");
        assertEquals(0, fog(160).murk(10), "a rainy day's mist neither");
        assertEquals(0.5, fog(120).murk(10), 1e-12);
        assertEquals(1, fog(80).murk(10), 1e-12, "the thickest fog the weather makes is full murk");
        assertEquals(SightAdaptation.Cause.FOG, fog(80).cause(10));
        assertNull(fog(400).cause(10));
        assertEquals(P.sightSteps, fog(80).level(10));
        assertEquals(0, fog(400).level(10));
    }

    @Test
    void theShiftGrowsWithTheMurk() {
        TacticKnobs mild = fog(140).adapt(TacticKnobs.NEUTRAL, TeamStyle.COMBINATION, TeamInstruction.NONE,
                fog(140).level(0));
        TacticKnobs thick = fog(80).adapt(TacticKnobs.NEUTRAL, TeamStyle.COMBINATION, TeamInstruction.NONE,
                fog(80).level(0));
        for (TacticKnobs t : new TacticKnobs[] { mild, thick }) {
            assertFalse(t.neutral());
            assertTrue(v(t, TacticKnobs.Knob.LOFT_UTILITY) < 0, "a lower ball: " + t);
            assertTrue(v(t, TacticKnobs.Knob.PASS_FACTOR) > 0, "the ball along the ground: " + t);
            assertTrue(v(t, TacticKnobs.Knob.SHORT_PASS_BIAS_M) < 0, "shorter passing: " + t);
            assertTrue(v(t, TacticKnobs.Knob.BACK_LINE_M) < 0, "the back line deeper: " + t);
            assertTrue(v(t, TacticKnobs.Knob.KEEPER_HOME) > 0, "the keeper nearer his line: " + t);
            assertTrue(v(t, TacticKnobs.Knob.WINGER_WIDTH) < 0, "the wingers infield: " + t);
        }
        for (TacticKnobs.Knob k : new TacticKnobs.Knob[] { TacticKnobs.Knob.LOFT_UTILITY,
                TacticKnobs.Knob.SHORT_PASS_BIAS_M, TacticKnobs.Knob.BACK_LINE_M, TacticKnobs.Knob.WINGER_WIDTH }) {
            assertTrue(v(thick, k) < v(mild, k), k + ": thicker fog, larger shift");
        }
        assertEquals(P.sightLoftShift, v(thick, TacticKnobs.Knob.LOFT_UTILITY), 1e-12);
    }

    @Test
    void aClearDayChangesNothing() {
        assertFalse(SightAdaptation.applies(Sight.CLEAR));
        assertFalse(SightAdaptation.applies(null));
        assertTrue(SightAdaptation.applies(new Sight(80, List.of())));
        assertTrue(SightAdaptation.applies(Sight.CLEAR.withDusk(60, 100)), "dusk alone counts");
        SightAdaptation thin = fog(300);
        assertSame(LONG_BALL, thin.adapt(LONG_BALL, TeamStyle.DRIBBLING, TeamInstruction.NONE, thin.level(30)));
        assertSame(TacticKnobs.NEUTRAL, fog(80).adapt(TacticKnobs.NEUTRAL, TeamStyle.DRIBBLING,
                TeamInstruction.NONE, 0));
        // a side's own knobs pass through the shift unchanged
        TacticKnobs mixed = TacticKnobs.of(Map.of("markWeight", 0.3), null, "combination", null);
        TacticKnobs shifted = fog(80).adapt(mixed, TeamStyle.COMBINATION, TeamInstruction.NONE, P.sightSteps);
        assertEquals(0.3, v(shifted, TacticKnobs.Knob.MARK_WEIGHT), 1e-12);
        assertEquals("combination", shifted.passing());
    }

    @Test
    void aLongBallSideShiftsMore() {
        SightAdaptation a = fog(80);
        double shortGame = a.longGame(TacticKnobs.NEUTRAL, TeamStyle.COMBINATION);
        double dribbling = a.longGame(TacticKnobs.NEUTRAL, TeamStyle.DRIBBLING);
        double longBall = a.longGame(LONG_BALL, TeamStyle.DRIBBLING);
        assertEquals(0, shortGame);
        assertTrue(dribbling > shortGame && longBall > dribbling, shortGame + " " + dribbling + " " + longBall);
        assertEquals(1, longBall, 1e-12);
        assertEquals(1 + P.sightLongGain, a.size(1, longBall), 1e-12);
        TacticKnobs passing = a.adapt(TacticKnobs.NEUTRAL, TeamStyle.COMBINATION, TeamInstruction.NONE, P.sightSteps);
        TacticKnobs kickAndRush = a.adapt(LONG_BALL, TeamStyle.DRIBBLING, TeamInstruction.NONE, P.sightSteps);
        double passingShift = v(passing, TacticKnobs.Knob.LOFT_UTILITY);
        double longShift = v(kickAndRush, TacticKnobs.Knob.LOFT_UTILITY) - 0.5;
        assertTrue(longShift < passingShift, "the long-ball side gives up more of its game: " + longShift + " vs "
                + passingShift);
        assertTrue(v(kickAndRush, TacticKnobs.Knob.BACK_LINE_M) < v(passing, TacticKnobs.Knob.BACK_LINE_M));
    }

    @Test
    void anOrderForTheLongBallHoldsTheShiftBack() {
        SightAdaptation a = fog(80);
        TacticKnobs free = a.adapt(TacticKnobs.NEUTRAL, TeamStyle.COMBINATION, TeamInstruction.NONE, P.sightSteps);
        TacticKnobs ordered = a.adapt(TacticKnobs.NEUTRAL, TeamStyle.COMBINATION, TeamInstruction.LONG_KICKS,
                P.sightSteps);
        double keep = 1 - P.sightOrderHold;
        assertEquals(v(free, TacticKnobs.Knob.LOFT_UTILITY) * keep, v(ordered, TacticKnobs.Knob.LOFT_UTILITY), 1e-12);
        assertEquals(v(free, TacticKnobs.Knob.BACK_LINE_M), v(ordered, TacticKnobs.Knob.BACK_LINE_M), 1e-12,
                "the long-kick order does not keep the line up");
        TacticKnobs up = a.adapt(TacticKnobs.NEUTRAL, TeamStyle.COMBINATION, TeamInstruction.BACKS_UP, P.sightSteps);
        assertEquals(v(free, TacticKnobs.Knob.BACK_LINE_M) * keep, v(up, TacticKnobs.Knob.BACK_LINE_M), 1e-12);
        TacticKnobs wide = a.adapt(TacticKnobs.NEUTRAL, TeamStyle.COMBINATION, TeamInstruction.WINGS, P.sightSteps);
        assertEquals(v(free, TacticKnobs.Knob.WINGER_WIDTH) * keep, v(wide, TacticKnobs.Knob.WINGER_WIDTH), 1e-12);
        assertTrue(SightAdaptation.holdsLoft(TeamInstruction.LONG_KICKS));
        assertFalse(SightAdaptation.holdsLoft(TeamInstruction.NONE));

        // a man's place note for the long ball: he alone keeps kicking long
        TacticKnobs noted = TacticKnobs.of(Map.of(),
                Map.of(Position.CENTRE_HALF, Map.of("loftUtility", 0.4)), null, null);
        TacticKnobs played = a.adapt(noted, TeamStyle.COMBINATION, TeamInstruction.NONE, P.sightSteps);
        double side = played.of(TacticKnobs.Knob.LOFT_UTILITY, Position.FULL_BACK);
        double him = played.of(TacticKnobs.Knob.LOFT_UTILITY, Position.CENTRE_HALF) - 0.4;
        assertEquals(P.sightLoftShift, side, 1e-12);
        assertEquals(P.sightLoftShift * keep, him, 1e-12);
    }

    @Test
    void unlitPatchesAndDuskMakeMurkFromTheirMinute() {
        Sight lamps = new Sight(Double.POSITIVE_INFINITY, List.of(
                new Sight.DarkZone(new Rect(-50, 0, -32, 32), 0), new Sight.DarkZone(new Rect(0, 50, -32, 32), 60)));
        SightAdaptation night = new SightAdaptation(lamps, P, HL, HW);
        assertEquals(1, night.murk(10), 1e-12, "half the ground unlit is full murk");
        assertEquals(SightAdaptation.Cause.DARK, night.cause(10));
        assertEquals(1, lamps.darkShare(70, HL, HW), 1e-12);
        SightAdaptation dusk = new SightAdaptation(Sight.CLEAR.withDusk(60, 100), P, HL, HW);
        assertEquals(0, dusk.murk(50));
        assertEquals(0.5, dusk.murk(80), 1e-12);
        assertEquals(SightAdaptation.Cause.DUSK, dusk.cause(80));
        assertTrue(dusk.level(85) > dusk.level(70), "the side drops deeper as the light goes");
    }

    @Test
    void theSideRemembersItsLargestShiftForTheReport() {
        TeamTacticsComponent passing = side(Team.HOME, TeamStyle.COMBINATION);
        TeamTacticsComponent kickAndRush = side(Team.AWAY, TeamStyle.DRIBBLING);
        kickAndRush.setTactics(new TacticKnobs[] { LONG_BALL });
        SightAdaptation a = fog(80);
        passing.setSight(a);
        kickAndRush.setSight(a);
        assertSame(TacticKnobs.NEUTRAL, passing.knobs(), "before the first minute is read");
        passing.sightAt(1);
        kickAndRush.instruction = TeamInstruction.LONG_KICKS;
        kickAndRush.sightAt(1);
        TacticKnobs first = passing.knobs();
        assertSame(first, passing.knobs(), "rebuilt only when something changes");
        kickAndRush.knobs();
        String saved = SightAdaptation.encode(passing, kickAndRush);
        SightAdaptation.Shift h = SightAdaptation.decode(saved, true);
        SightAdaptation.Shift w = SightAdaptation.decode(saved, false);
        assertEquals(new SightAdaptation.Shift(SightAdaptation.Cause.FOG, 1000, false), h, saved);
        assertEquals(new SightAdaptation.Shift(SightAdaptation.Cause.FOG, 1800, true), w, saved);
        assertNull(SightAdaptation.encode(side(Team.HOME, TeamStyle.COMBINATION), null));
        assertNull(SightAdaptation.decode(null, true));
        assertNull(SightAdaptation.decode("|f500", true));
        assertNull(SightAdaptation.decode("x12|", true));
    }

    private static TeamTacticsComponent side(Team team, TeamStyle style) {
        return new TeamTacticsComponent(team, Shape.TWO_THREE_FIVE, style, new MatchEnds(Team.HOME));
    }
}

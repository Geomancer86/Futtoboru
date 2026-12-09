package com.rndmodgames.futtoboru.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.tactics.TacticEra;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;

/** TAC65-02 (START_1965.md §5): Shapes v2 in data and ECS, slot parity, labels, old shapes untouched, not offered. */
class TeamShapeTests {

    private static final List<TeamShape> MODERN = List.of(TeamShape.FOUR_TWO_FOUR, TeamShape.FOUR_THREE_THREE,
            TeamShape.FOUR_FOUR_TWO, TeamShape.CATENACCIO, TeamShape.ONE_THREE_THREE_THREE);

    @Test
    void everyDataShapeHasTheEcsShapeOfTheSameNameLabelAndSlots() {
        assertEquals(TeamShape.values().length, Shape.values().length);
        for (TeamShape shape : TeamShape.values()) {
            Shape ecs = Shape.valueOf(shape.name());
            assertEquals(shape.ordinal(), ecs.ordinal(), shape.name());
            assertEquals(shape.label(), ecs.label(), shape.name());
            for (int i = 0; i < TeamShape.SLOTS; i++) {
                assertEquals(shape.slot(i), ecs.slot(i).position(), shape.label() + " slot " + i);
            }
            assertEquals(shape.modern(), ecs.modern(), shape.name());
        }
    }

    @Test
    void fromLabelRoundTripsAndNamesRoundTripForSaves() {
        for (TeamShape shape : TeamShape.values()) {
            assertEquals(shape, TeamShape.fromLabel(shape.label()));
            assertEquals(shape, TeamShape.valueOf(shape.name()), "saves store the enum name");
        }
        assertEquals(TeamShape.CATENACCIO, TeamShape.fromLabel("1-4-3-2"));
        assertEquals(TeamShape.FOUR_TWO_FOUR, TeamShape.fromLabel("4-2-4"));
        assertEquals(TeamShape.FOUR_THREE_THREE, TeamShape.fromLabel("4-3-3"));
        assertEquals(TeamShape.FOUR_FOUR_TWO, TeamShape.fromLabel("4-4-2"));
        assertNull(TeamShape.fromLabel("3-5-2"));
    }

    @Test
    void theModernShapesHoldTheirLinesAndUseThePositionsV2() {
        assertEquals(List.of(Position.GOALKEEPER, Position.FULL_BACK, Position.CENTRE_HALF, Position.CENTRE_HALF,
                Position.FULL_BACK, Position.WING_HALF, Position.WING_HALF, Position.RIGHT_WING, Position.STRIKER,
                Position.STRIKER, Position.LEFT_WING), TeamShape.FOUR_TWO_FOUR.slots());
        assertLines(TeamShape.FOUR_TWO_FOUR, 4, 2, 4);
        assertLines(TeamShape.FOUR_THREE_THREE, 4, 3, 3);
        assertLines(TeamShape.FOUR_FOUR_TWO, 4, 4, 2);
        assertLines(TeamShape.CATENACCIO, 5, 3, 2);
        assertLines(TeamShape.ONE_THREE_THREE_THREE, 4, 3, 3);
        assertEquals(Position.SWEEPER, TeamShape.CATENACCIO.slot(1), "the sweeper behind four");
        assertEquals(4, TeamShape.CATENACCIO.slots().subList(2, 6).stream()
                .filter(p -> p.getLine() == Position.Line.BACK).count());
        for (TeamShape shape : MODERN) {
            assertTrue(shape.modern());
            Shape ecs = Shape.valueOf(shape.name());
            Shape.Slot kicker = ecs.slot(ecs.kickerSlot());
            assertEquals(Position.Line.FORWARD, kicker.position().getLine(), shape.label() + " kicks off with a forward");
            assertEquals(1.0, kicker.depth(), 0, shape.label() + " kicker on the front line");
        }
    }

    @Test
    void theModernShapesAreNoCommitteePickNorInMatchOrderAndWaitForTheirSeason() {
        for (TeamShape shape : MODERN) {
            assertFalse(shape.usualPick(), shape.label()); // TAC65-04/07
            // TAC65-05/06: an in-match order once anchored (catenaccio too since TAC65-06)
            assertTrue(Shape.valueOf(shape.name()).inMatchOrder(), shape.label());
            assertEquals(TeamShape.TWO_THREE_FIVE, TacticEra.shapePlayed(shape, 1957, false), shape.label());
        }
        for (int season : new int[] {1888, 1930, 1957}) {
            List<TeamShape> offered = Arrays.asList(TacticEra.shapesOffered(season, false, TeamShape.TWO_THREE_FIVE));
            for (TeamShape shape : MODERN) {
                assertFalse(offered.contains(shape), shape.label() + " in " + season);
            }
        }
        assertTrue(Arrays.asList(TacticEra.shapesOffered(1966, false, TeamShape.CATENACCIO))
                .contains(TeamShape.CATENACCIO), "a sheet never loses the shape it has");
    }

    @Test
    void theOldShapesAreByteIdentical() {
        assertEquals(List.of("TWO_THREE_FIVE 2-3-5", "TWO_TWO_SIX 2-2-6", "ONE_TWO_SEVEN 1-2-7", "ONE_THREE_SIX 1-3-6",
                "W_M 3-2-2-3"), Arrays.stream(TeamShape.values()).filter(s -> !s.modern())
                        .map(s -> s.name() + " " + s.label()).collect(Collectors.toList()));
        String old = Arrays.stream(Shape.values()).filter(s -> !s.modern()).map(TeamShapeTests::describe)
                .collect(Collectors.joining("\n"));
        assertEquals(String.join("\n",
                "TWO_THREE_FIVE 2-3-5 k8 GOALKEEPER@0.02/0.0 FULL_BACK@0.3/-0.25 FULL_BACK@0.3/0.25 HALF_BACK@0.55/-0.55"
                        + " HALF_BACK@0.55/0.0 HALF_BACK@0.55/0.55 RIGHT_WING@1.0/-0.8 INSIDE_RIGHT@1.0/-0.3"
                        + " CENTRE_FORWARD@1.0/0.0 INSIDE_LEFT@1.0/0.3 LEFT_WING@1.0/0.8",
                "TWO_TWO_SIX 2-2-6 k7 GOALKEEPER@0.02/0.0 FULL_BACK@0.3/-0.25 FULL_BACK@0.3/0.25 HALF_BACK@0.55/-0.35"
                        + " HALF_BACK@0.55/0.35 RIGHT_WING@1.0/-0.8 INSIDE_RIGHT@1.0/-0.4 CENTRE_FORWARD@1.0/-0.12"
                        + " CENTRE_FORWARD@1.0/0.12 INSIDE_LEFT@1.0/0.4 LEFT_WING@1.0/0.8",
                "ONE_TWO_SEVEN 1-2-7 k7 GOALKEEPER@0.02/0.0 FULL_BACK@0.35/0.0 HALF_BACK@0.6/-0.35 HALF_BACK@0.6/0.35"
                        + " RIGHT_WING@1.0/-0.85 INSIDE_RIGHT@1.0/-0.5 CENTRE_FORWARD@1.0/-0.2 CENTRE_FORWARD@1.0/0.0"
                        + " CENTRE_FORWARD@1.0/0.2 INSIDE_LEFT@1.0/0.5 LEFT_WING@1.0/0.85",
                "ONE_THREE_SIX 1-3-6 k7 GOALKEEPER@0.02/0.0 FULL_BACK@0.38/0.0 HALF_BACK@0.58/-0.5 HALF_BACK@0.58/0.0"
                        + " HALF_BACK@0.58/0.5 RIGHT_WING@1.0/-0.8 INSIDE_RIGHT@1.0/-0.4 CENTRE_FORWARD@1.0/-0.12"
                        + " CENTRE_FORWARD@1.0/0.12 INSIDE_LEFT@1.0/0.4 LEFT_WING@1.0/0.8",
                "W_M 3-2-2-3 k8 GOALKEEPER@0.02/0.0 FULL_BACK@0.3/-0.25 FULL_BACK@0.3/0.25 HALF_BACK@0.5/-0.35"
                        + " HALF_BACK@0.3/0.0 HALF_BACK@0.5/0.35 RIGHT_WING@1.0/-0.8 INSIDE_RIGHT@0.75/-0.3"
                        + " CENTRE_FORWARD@1.0/0.0 INSIDE_LEFT@0.75/0.3 LEFT_WING@1.0/0.8"), old);
        assertEquals(TeamShape.W_M.ordinal() + 1, TeamShape.FOUR_TWO_FOUR.ordinal(), "new shapes appended");
    }

    private static void assertLines(TeamShape shape, int backs, int halves, int forwards) {
        assertEquals(1, shape.count(Position.Line.GOAL), shape.label());
        assertEquals(backs, shape.count(Position.Line.BACK), shape.label());
        assertEquals(halves, shape.count(Position.Line.HALF), shape.label());
        assertEquals(forwards, shape.count(Position.Line.FORWARD), shape.label());
    }

    private static String describe(Shape s) {
        return s.name() + " " + s.label() + " k" + s.kickerSlot() + " " + s.slots().stream()
                .map(x -> x.position().name() + "@" + x.depth() + "/" + x.lateral()).collect(Collectors.joining(" "));
    }
}

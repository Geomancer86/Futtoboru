package com.rndmodgames.futtoboru.match.ecs.body;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainProfiles;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.MarkingDuties;
import com.rndmodgames.futtoboru.match.ecs.body.Shape.Duty;
import com.rndmodgames.futtoboru.match.ecs.body.Shape.Phase;
import com.rndmodgames.futtoboru.match.watch.OrderMenu;

/**
 * TAC65-05: the ECS anchors of 4-2-4, 4-3-3 and 4-4-2 (a duty per slot, a spot per phase), the brains.json marking for
 * them, and the in-match order gate by season. The 1888-1957 shapes have no anchors. TAC65-06: catenaccio's anchors
 * (the libero sweeps, the stoppers mark tight), brains.json {@code markingSweeper}, its order gate by country.
 */
class ShapeAnchorsTest {

    private static final List<Shape> ANCHORED = List.of(Shape.FOUR_TWO_FOUR, Shape.FOUR_THREE_THREE,
            Shape.FOUR_FOUR_TWO);

    @Test
    void onlyTheModernShapesAreAnchoredAndOrders() {
        for (Shape s : Shape.values()) {
            assertEquals(ANCHORED.contains(s) || s == Shape.CATENACCIO || s == Shape.ONE_THREE_THREE_THREE, s.anchors() != null, s.label());
        }
        for (Shape s : ANCHORED) {
            assertTrue(s.inMatchOrder(), s.label());
            assertFalse(s.anchors().hasSweeper(), s.label());
        }
        assertTrue(Shape.CATENACCIO.inMatchOrder(), "TAC65-06: catenaccio is an order");
        assertFalse(Shape.W_M.inMatchOrder());
        assertTrue(Shape.TWO_THREE_FIVE.inMatchOrder());
    }

    @Test
    void dutiesFollowThePositions() {
        for (Shape s : ANCHORED) {
            Shape.Anchors a = s.anchors();
            assertNull(a.duty(0), "the keeper has no duty");
            for (int k = 1; k < 11; k++) {
                Position p = s.slot(k).position();
                Duty d = a.duty(k);
                assertNotNull(d, s.label() + " slot " + k);
                switch (p) {
                    case CENTRE_HALF -> assertEquals(Duty.HOLD, d, s.label());
                    case WING_HALF -> assertEquals(Duty.LINK, d, s.label());
                    case STRIKER -> assertEquals(Duty.LEAD, d, s.label());
                    case RIGHT_WING, LEFT_WING -> assertEquals(Duty.WIDE, d, s.label());
                    case FULL_BACK -> assertTrue(d == Duty.STAY || d == Duty.PUSH || d == Duty.OVERLAP, s.label());
                    default -> throw new AssertionError(s.label() + ": unexpected " + p);
                }
            }
        }
        // full backs by the shape's era: home in the 1958 4-2-4, up a little in 4-3-3, overlapping in the 1966 4-4-2
        assertEquals(Duty.STAY, Shape.FOUR_TWO_FOUR.anchors().duty(1));
        assertEquals(Duty.PUSH, Shape.FOUR_THREE_THREE.anchors().duty(1));
        assertEquals(Duty.OVERLAP, Shape.FOUR_FOUR_TWO.anchors().duty(4));
        assertTrue(Duty.OVERLAP.overlaps() && !Duty.STAY.overlaps());
    }

    @Test
    void spotsDifferByPhase() {
        Shape s = Shape.FOUR_FOUR_TWO;
        Shape.Anchors a = s.anchors();
        int wingHalf = 6;
        int striker = 9;
        int fullBack = 1;
        int centreHalf = 2;
        Shape.Slot wh = s.slot(wingHalf);
        assertTrue(a.depth(wingHalf, wh, Phase.ATTACK) > wh.depth(), "the wing half links up in attack");
        assertTrue(a.depth(wingHalf, wh, Phase.DEFEND) < wh.depth(), "and drops in front of the backs in defence");
        Shape.Slot st = s.slot(striker);
        assertTrue(a.depth(striker, st, Phase.TRANSITION) >= a.depth(striker, st, Phase.DEFEND),
                "the striker stays up as the outlet when the ball is lost");
        Shape.Slot fb = s.slot(fullBack);
        assertTrue(a.depth(fullBack, fb, Phase.ATTACK) - fb.depth() > Shape.FOUR_TWO_FOUR.anchors().depth(1,
                Shape.FOUR_TWO_FOUR.slot(1), Phase.ATTACK) - Shape.FOUR_TWO_FOUR.slot(1).depth(),
                "a 4-4-2 full back goes further up than a 4-2-4 one");
        Shape.Slot ch = s.slot(centreHalf);
        assertTrue(a.depth(centreHalf, ch, Phase.ATTACK) - ch.depth() < 0.1, "the centre half holds");
        assertTrue(Math.abs(a.lateral(fullBack, fb, Phase.ATTACK)) > Math.abs(fb.lateral()), "wider in attack");
        Shape.Slot keeper = s.slot(0);
        assertEquals(keeper.depth(), a.depth(0, keeper, Phase.ATTACK), 0);
        for (Shape sh : ANCHORED) {
            for (int k = 0; k < 11; k++) {
                for (Phase ph : Phase.values()) {
                    double d = sh.anchors().depth(k, sh.slot(k), ph);
                    assertTrue(d >= 0.02 && d <= 1, sh.label() + " " + k + " " + ph + " " + d);
                }
            }
        }
    }

    @Test
    void brainsMarkTheModernShapes() {
        BrainProfiles b = BrainProfiles.loadDefault();
        MarkingDuties m = b.markingModern();
        assertTrue(m.size() >= 3, m.toString());
        assertEquals(Position.CENTRE_HALF.ordinal(), m.position(0), "centre halves first");
        assertEquals(Position.STRIKER.ordinal(), m.takes(0, 0), "on the strikers");
        int fb = -1;
        for (int k = 0; k < m.size(); k++) {
            if (m.position(k) == Position.FULL_BACK.ordinal()) {
                fb = k;
            }
        }
        assertTrue(fb > 0);
        assertEquals(Position.RIGHT_WING.ordinal(), m.takes(fb, 0), "full backs on the wingers");
        assertTrue(b.marking().size() > 0, "the 2-3-5 table stays");
    }

    @Test
    void theWatchOffersEachShapeFromItsSeason() {
        assertTrue(OrderMenu.shapeOffered(Shape.TWO_THREE_FIVE, 1888, false));
        assertFalse(OrderMenu.shapeOffered(Shape.FOUR_TWO_FOUR, 1888, false));
        assertFalse(OrderMenu.shapeOffered(Shape.FOUR_TWO_FOUR, 1957, false));
        assertTrue(OrderMenu.shapeOffered(Shape.FOUR_TWO_FOUR, 1958, false));
        assertTrue(OrderMenu.shapeOffered(Shape.FOUR_THREE_THREE, 1958, false));
        assertFalse(OrderMenu.shapeOffered(Shape.FOUR_FOUR_TWO, 1965, false));
        assertTrue(OrderMenu.shapeOffered(Shape.FOUR_FOUR_TWO, 1966, false));
        assertTrue(OrderMenu.shapeOffered(Shape.FOUR_FOUR_TWO, 1888, true), "the anachronism option");
        // TAC65-06: catenaccio from its era gate (TAC65-03): Italy 1960, elsewhere (and unknown) 1967
        assertFalse(OrderMenu.shapeOffered(Shape.CATENACCIO, 1966, false));
        assertTrue(OrderMenu.shapeOffered(Shape.CATENACCIO, 1967, false));
        assertFalse(OrderMenu.shapeOffered(Shape.CATENACCIO, 1959, "italy", false));
        assertTrue(OrderMenu.shapeOffered(Shape.CATENACCIO, 1960, "italy", false));
        assertFalse(OrderMenu.shapeOffered(Shape.CATENACCIO, 1965, "england", false));
        assertTrue(OrderMenu.shapeOffered(Shape.CATENACCIO, 1967, "england", false));
        assertTrue(OrderMenu.shapeOffered(Shape.CATENACCIO, 1888, true), "the anachronism option");
        assertFalse(OrderMenu.shapeOffered(Shape.W_M, 1930, false));
        int in1888 = OrderMenu.open(false, true, 1888, false).size();
        int in1966 = OrderMenu.open(false, true, 1966, false).size();
        assertEquals(in1888 + 3, in1966, "4-2-4, 4-3-3 and 4-4-2 join the break's orders");
        int in1967 = OrderMenu.open(false, true, 1967, false).size();
        assertEquals(in1966 + 2, in1967, "catenaccio and the libero line join them in 1967-68");
        // Italy 1962: catenaccio and the libero line already, 4-4-2 not yet (1966-67)
        assertEquals(in1966 + 1, OrderMenu.open(false, true, 1962, "italy", false).size(), "earlier in Italy");
        assertEquals(OrderMenu.open(false, true).size(), in1967);
    }

    @Test
    void catenaccioHasALiberoAndFourMarkers() {
        Shape s = Shape.CATENACCIO;
        Shape.Anchors a = s.anchors();
        assertTrue(a.hasSweeper());
        assertNull(a.duty(0));
        int sweepers = 0;
        int stoppers = 0;
        for (int k = 1; k < 11; k++) {
            Position p = s.slot(k).position();
            Duty d = a.duty(k);
            switch (p) {
                case SWEEPER -> {
                    assertEquals(Duty.SWEEP, d);
                    sweepers++;
                }
                case CENTRE_HALF -> {
                    assertEquals(Duty.MARK, d);
                    stoppers++;
                }
                case FULL_BACK -> {
                    assertEquals(Duty.MARK, d, "the full backs mark the wide men man for man");
                    stoppers++;
                }
                case WING_HALF -> assertEquals(Duty.SCREEN, d);
                case STRIKER -> assertEquals(Duty.LEAD, d);
                default -> throw new AssertionError("unexpected " + p);
            }
        }
        assertEquals(1, sweepers);
        assertEquals(4, stoppers, "four markers in front of the libero");
        assertTrue(Duty.SWEEP.sweeps() && !Duty.MARK.sweeps() && !Duty.HOLD.sweeps());
        assertTrue(Duty.MARK.marksTight() && !Duty.HOLD.marksTight());
        // the libero is the deepest outfielder in every phase, behind the stoppers
        for (Phase ph : Phase.values()) {
            double libero = a.depth(1, s.slot(1), ph);
            for (int k = 2; k < 11; k++) {
                assertTrue(libero < a.depth(k, s.slot(k), ph), ph + " slot " + k);
            }
            assertEquals(0, a.lateral(1, s.slot(1), ph), 0, "central");
            assertTrue(libero >= 0.02 && libero <= 1);
        }
        assertTrue(a.depth(3, s.slot(3), Phase.ATTACK) - s.slot(3).depth() < 0.05, "a stopper stays home");
        assertTrue(a.depth(6, s.slot(6), Phase.ATTACK) < Shape.FOUR_THREE_THREE.anchors().depth(5,
                Shape.FOUR_THREE_THREE.slot(5), Phase.ATTACK), "a screening half goes up less than a linking one");
    }

    @Test
    void brainsMarkTheSweeperSystem() {
        BrainProfiles b = BrainProfiles.loadDefault();
        MarkingDuties m = b.markingSweeper();
        assertTrue(m.size() >= 3, m.toString());
        assertEquals(Position.CENTRE_HALF.ordinal(), m.position(0), "the stoppers first");
        assertEquals(Position.STRIKER.ordinal(), m.takes(0, 0), "on the strikers");
        for (int k = 0; k < m.size(); k++) {
            assertTrue(m.position(k) != Position.SWEEPER.ordinal(), "the libero takes no man");
        }
        var knobs = b.sweeper();
        assertTrue(knobs.behindM() > 0 && knobs.ballPull() > 0 && knobs.ballPull() < 1);
        assertTrue(knobs.stopperRadiusGain() > 1, "a stopper follows his man further");
        assertTrue(knobs.stopperWeight() > 0.6, "and tighter than the usual duty weight");
        assertTrue(knobs.stopperGoalSideM() > 2, "a step deeper than the usual marker");
        assertTrue(knobs.blockDropM() > 0, "the bolt sits deep");
    }
}

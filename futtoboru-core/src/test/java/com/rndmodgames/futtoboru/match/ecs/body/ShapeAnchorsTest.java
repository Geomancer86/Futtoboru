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
 * them, and the in-match order gate by season. Catenaccio and the 1888-1957 shapes have no anchors.
 */
class ShapeAnchorsTest {

    private static final List<Shape> ANCHORED = List.of(Shape.FOUR_TWO_FOUR, Shape.FOUR_THREE_THREE,
            Shape.FOUR_FOUR_TWO);

    @Test
    void onlyTheThreeShapesAreAnchoredAndOrders() {
        for (Shape s : Shape.values()) {
            assertEquals(ANCHORED.contains(s), s.anchors() != null, s.label());
        }
        for (Shape s : ANCHORED) {
            assertTrue(s.inMatchOrder(), s.label());
        }
        assertFalse(Shape.CATENACCIO.inMatchOrder(), "catenaccio waits for TAC65-06");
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
        assertFalse(OrderMenu.shapeOffered(Shape.CATENACCIO, 1970, false), "not an order yet");
        assertFalse(OrderMenu.shapeOffered(Shape.W_M, 1930, false));
        int in1888 = OrderMenu.open(false, true, 1888, false).size();
        int in1966 = OrderMenu.open(false, true, 1966, false).size();
        assertEquals(in1888 + 3, in1966, "4-2-4, 4-3-3 and 4-4-2 join the break's orders");
        assertEquals(OrderMenu.open(false, true).size(), in1966);
    }
}

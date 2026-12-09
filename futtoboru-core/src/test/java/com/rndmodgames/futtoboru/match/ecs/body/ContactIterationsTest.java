package com.rndmodgames.futtoboru.match.ecs.body;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;

/** FUT-03 A-11 (producer option B): contact relaxation passes and the scrimmage counters. */
class ContactIterationsTest {

    /** Seven men packed into a pile at half spacing (a scrimmage behind the dribbler), one tick of contacts. */
    private static ContactSystem pile(int iterations, Entity[] out) {
        PhysicsParams params = new PhysicsParams();
        params.body.contactIterations = iterations;
        MatchWorld w = Bodies.contactWorld(params, 1888);
        double[][] at = { { 0, 0 }, { 0.4, 0 }, { -0.4, 0 }, { 0.2, 0.35 }, { -0.2, 0.35 }, { 0.2, -0.35 },
            { -0.2, -0.35 } };
        for (int k = 0; k < at.length; k++) {
            Entity e = Bodies.add(w, at[k][0], at[k][1]);
            if (out != null) {
                out[k] = e;
            }
        }
        w.engine().getSystem(ContactSystem.class).countOverlaps(true); // PERF-1: the counters are opt-in
        w.tick();
        return w.engine().getSystem(ContactSystem.class);
    }

    @Test
    void theCountersAreOffByDefaultAndChangeNoBit() {
        Entity[] a = new Entity[7];
        pile(2, a);
        PhysicsParams params = new PhysicsParams();
        params.body.contactIterations = 2;
        MatchWorld w = Bodies.contactWorld(params, 1888);
        double[][] at = { { 0, 0 }, { 0.4, 0 }, { -0.4, 0 }, { 0.2, 0.35 }, { -0.2, 0.35 }, { 0.2, -0.35 },
            { -0.2, -0.35 } };
        Entity[] b = new Entity[7];
        for (int k = 0; k < at.length; k++) {
            b[k] = Bodies.add(w, at[k][0], at[k][1]);
        }
        w.tick();
        ContactSystem cs = w.engine().getSystem(ContactSystem.class);
        assertEquals(0, cs.largestPile());
        assertEquals(0, cs.maxResidualOverlapM(), 0);
        for (int k = 0; k < a.length; k++) {
            assertEquals(Bodies.body(a[k]).x, Bodies.body(b[k]).x, 0);
            assertEquals(Bodies.body(a[k]).y, Bodies.body(b[k]).y, 0);
        }
    }

    @Test
    void relaxationPassesTakeOutTheOverlapAPileLeavesAndTheCountersSeeIt() {
        ContactSystem one = pile(0, null);
        ContactSystem three = pile(2, null);
        assertTrue(one.maxResidualOverlapM() > 0.05, "one pass leaves the pile overlapped: " + one.maxResidualOverlapM());
        assertTrue(three.maxResidualOverlapM() < 0.7 * one.maxResidualOverlapM(),
                three.maxResidualOverlapM() + " vs " + one.maxResidualOverlapM());
        assertEquals(7, one.largestPile());
        assertEquals(7, three.largestPile());
        assertEquals(1, one.residualOverlapTicks());
        assertEquals(0, one.droppedContacts());
        assertTrue(one.residualOverlapSumM() >= one.maxResidualOverlapM() - 1e-12);
        assertTrue(one.broadPhaseFallbacks() >= 0);
    }

    @Test
    void theSamePileTheSameBits() {
        Entity[] a = new Entity[7];
        Entity[] b = new Entity[7];
        pile(2, a);
        pile(2, b);
        for (int k = 0; k < a.length; k++) {
            assertEquals(Bodies.body(a[k]).x, Bodies.body(b[k]).x, 0);
            assertEquals(Bodies.body(a[k]).y, Bodies.body(b[k]).y, 0);
        }
    }

    @Test
    void menApartAreLeftAlone() {
        PhysicsParams params = new PhysicsParams();
        MatchWorld w = Bodies.contactWorld(params, 1);
        Entity e1 = Bodies.add(w, 0, 0);
        Entity e2 = Bodies.add(w, 3, 0);
        w.engine().getSystem(ContactSystem.class).countOverlaps(true);
        w.tick();
        assertEquals(0, Bodies.body(e1).x, 0);
        assertEquals(3, Bodies.body(e2).x, 0);
        ContactSystem cs = w.engine().getSystem(ContactSystem.class);
        assertEquals(0, cs.maxResidualOverlapM(), 0);
        assertEquals(1, cs.largestPile());
    }
}

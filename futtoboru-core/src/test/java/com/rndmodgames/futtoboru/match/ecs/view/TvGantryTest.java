package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;

/**
 * VIEW-GANTRY: no camera platform before the television era, one on big grounds and big ties after it, the camera pans
 * with the ball, and the whole thing is a pure function of (seed, clock). Placeholder rule (D30).
 */
@Tag("slow") // D111: 5 s, over the 2 s of a per-merge test
class TvGantryTest {

    private static final AtmosphereEra ERA = GameData.loadDefault().atmosphere();
    private static final LocalTime KO = LocalTime.of(15, 0);
    private static final PitchGeometry PITCH = new PitchGeometry(com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams.defaults1888());

    private static AtmosphereContext on(int year, String... kinds) {
        return AtmosphereContext.plain(LocalDate.of(year, 11, 6), KO, "england", kinds);
    }

    private static int hits(AtmosphereContext ctx, int capacity) {
        int n = 0;
        for (long seed = 0; seed < 1000; seed++) {
            if (TvGantry.plan(ctx, ERA, capacity, seed, null, PITCH).any()) {
                n++;
            }
        }
        return n;
    }

    /** A ground whose far touchline has a covered main stand, and one that has none. */
    private static String groundWith(boolean covered) {
        GroundStands gs = GroundStands.shared();
        for (String id : gs.groundIds()) {
            if ((TvGantry.mainStand(gs.layout(id)) != null) == covered) {
                return id;
            }
        }
        return null;
    }

    @Test
    void noGantryBeforeTheTelevisionEraWhateverTheGround() {
        for (int year : new int[] { 1888, 1900, 1930, 1950, 1963 }) {
            assertEquals(0, hits(on(year, "league"), 80000), "year " + year);
            assertEquals(0, hits(on(year, "cup", "cup-tie-big"), 80000), "year " + year + " big tie");
        }
        assertEquals(0, TvGantry.chance(null, ERA, 80000), "no context, no gantry");
        assertEquals(0, TvGantry.chance(AtmosphereContext.plain(null, KO, "england", "league"), ERA, 80000));
        assertEquals(0, hits(AtmosphereContext.plain(LocalDate.of(1965, 11, 6), KO, "scotland", "league"), 80000),
                "the row is England's: placeholder region");
    }

    @Test
    void in1965ABigGroundAlwaysHasOneAndASmallOneByTheRule() {
        assertEquals(1000, hits(on(1965, "league"), 60000), "the biggest grounds always");
        assertEquals(1000, hits(on(1965, "cup", "cup-tie-big"), 30000), "a big tie at a big ground");
        double small = TvGantry.chance(on(1965, "league"), ERA, 6000);
        double mid = TvGantry.chance(on(1965, "league"), ERA, 30000);
        double smallTie = TvGantry.chance(on(1965, "cup", "cup-tie-big"), ERA, 6000);
        assertTrue(small > 0 && small < mid && mid < 1, "small " + small + " mid " + mid);
        assertTrue(smallTie > small, "a big tie is likelier than a league match on the same ground");
        int n = hits(on(1965, "league"), 6000);
        assertTrue(n > 0 && n < 1000 * mid, "a small ground: some, fewer than a mid one: " + n);
        assertEquals(small, n / 1000.0, 0.05, "the hash follows the chance");
        assertTrue(TvGantry.chance(on(1975, "league"), ERA, 6000) > small, "the share grows through the years");
        assertEquals(TvGantry.chance(on(1965, "league"), ERA, 0), TvGantry.chance(on(1965, "league"), ERA, 8000),
                "unknown capacity reads as the fallback ground");
    }

    @Test
    void theGantryStandsOnTheMainStandAtHalfwayAndATowerWhereThereIsNone() {
        GroundStands gs = GroundStands.shared();
        String covered = groundWith(true);
        String bare = groundWith(false);
        assertNotNull(covered, "some ground has a covered main stand");
        GroundStands.Section main = TvGantry.mainStand(gs.layout(covered));
        assertEquals(GroundStands.Side.FAR, main.side);
        TvGantry.Plan p = TvGantry.plan(on(1965, "league"), ERA, 60000, 7, gs.layout(covered), PITCH);
        assertEquals(TvGantry.Kind.GANTRY, p.kind());
        assertTrue(p.x() >= main.from(PITCH) && p.x() <= main.to(PITCH), "on the roof, not off its end");
        if (main.from(PITCH) < -2 && main.to(PITCH) > 2) {
            assertEquals(0, p.x(), 1e-9, "halfway");
        }
        assertTrue(p.men() == 1 || p.men() == 2);
        TvGantry.Plan open = TvGantry.plan(on(1965, "league"), ERA, 60000, 7, null, PITCH);
        assertEquals(TvGantry.Kind.TOWER, open.kind(), "no stands of its own: a scaffold tower");
        assertEquals(0, open.x());
        if (bare != null) {
            assertNull(TvGantry.mainStand(gs.layout(bare)));
            assertEquals(TvGantry.Kind.TOWER,
                    TvGantry.plan(on(1965, "league"), ERA, 60000, 7, gs.layout(bare), PITCH).kind());
        }
    }

    @Test
    void theCameraPansWithTheBall() {
        double hl = 52.5;
        assertEquals(0, TvGantry.pan(0, 0, hl), 1e-9, "ball at halfway: straight on");
        assertEquals(0, TvGantry.pan(Double.NaN, 0, hl), "no ball yet: straight on");
        assertTrue(TvGantry.pan(-20, 0, hl) < TvGantry.pan(-5, 0, hl), "monotone");
        assertTrue(TvGantry.pan(-5, 0, hl) < TvGantry.pan(10, 0, hl));
        assertTrue(TvGantry.pan(10, 0, hl) < TvGantry.pan(40, 0, hl));
        assertEquals(1, TvGantry.pan(500, 0, hl), "it never swings past the stops");
        assertEquals(-1, TvGantry.pan(-500, 0, hl));
        assertNotEquals(TvGantry.aim(0.3, 5, 1.0), TvGantry.aim(0.3, 5, 2.0), "the operator's hand moves with the clock");
        assertEquals(TvGantry.aim(0.3, 5, 1.0), TvGantry.aim(0.3, 5, 1.0));
        assertTrue(Math.abs(TvGantry.aim(0.3, 5, 1.0) - 0.3) <= TvGantry.TREMBLE + 1e-9);
    }

    @Test
    void theDrawingFollowsTheBallAndIsTheSameEveryTime() {
        NoGl.install();
        try {
            MatchWorld w = GroundStandsTest.world(Surface.DRY, PitchConditions.DRY);
            MatchViewer v = GroundStandsTest.viewer(w, null, "anfield", 9000, 60000);
            ViewCamera cam = v.view().viewCamera();
            TvGantry.Plan plan = new TvGantry.Plan(TvGantry.Kind.GANTRY, 0, 2, 1);
            long left = draw(cam, plan, -35, 3.0);
            assertEquals(left, draw(cam, plan, -35, 3.0), "same ball, same clock, same picture");
            assertNotEquals(left, draw(cam, plan, 35, 3.0), "the camera swings to the other side");
            assertNotEquals(left, draw(cam, plan, -35, 4.0), "and shakes a little on the clock");
            TvGantry.Plan tower = new TvGantry.Plan(TvGantry.Kind.TOWER, 0, 1, 0);
            GroundStandsTest.HashBatch hb = new GroundStandsTest.HashBatch();
            TvGantry.tower(hb.batch, null, cam, tower, 9, 10, 1.0, 52.5, 70);
            assertTrue(hb.draws > 10, "a tower is more than a box: " + hb.draws);
            v.dispose();
        } finally {
            NoGl.uninstall();
        }
    }

    private static long draw(ViewCamera cam, TvGantry.Plan plan, double ballX, double t) {
        GroundStandsTest.HashBatch hb = new GroundStandsTest.HashBatch();
        assertEquals(1, TvGantry.gantry(hb.batch, null, cam, plan, 9, ballX, t, 52.5, 70, 4.0));
        assertTrue(hb.draws > 5);
        return hb.hash;
    }

    @Test
    void theStandsPassCountsItOnlyInTheTelevisionEra() {
        NoGl.install();
        try {
            assertEquals(0, passPieces("anfield", on(1950, "league")));
            assertEquals(0, passPieces("anfield", null));
            assertEquals(1, passPieces("anfield", on(1965, "league")), "a covered ground: the gantry on the roof");
            assertEquals(1, passPieces(null, on(1965, "league")), "no stands: the tower");
            assertEquals(1, passPieces("anfield", on(1965, "league")), "again: same");
        } finally {
            NoGl.uninstall();
        }
    }

    private static int passPieces(String ground, AtmosphereContext ctx) {
        MatchWorld w = GroundStandsTest.world(Surface.DRY, PitchConditions.DRY);
        MatchViewer v = GroundStandsTest.viewer(w, new GroundStandsTest.HashBatch().batch, ground, 9000, 60000);
        v.view().setSprites(ActorSprites.NONE);
        if (ctx != null) {
            v.setAtmosphere(ctx, ERA);
        }
        v.frame(1.0 / 60);
        v.frame(1.0 / 60);
        int n = w.engine().getSystem(StandsPass.class).tvPieces();
        assertFalse(w.engine().getSystem(StandsPass.Front.class).tvPlan().any(), "only the back slot draws it");
        v.dispose();
        return n;
    }
}

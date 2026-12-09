package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.GroundBuilt;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.grounds.GroundWorks;
import com.rndmodgames.futtoboru.match.ecs.view.GroundStands.Kind;
import com.rndmodgames.futtoboru.match.ecs.view.GroundStands.Layout;
import com.rndmodgames.futtoboru.match.ecs.view.GroundStands.Section;
import com.rndmodgames.futtoboru.match.ecs.view.GroundStands.Side;

/** GRD-VIS: built works are merged into the static stands descriptor; shares still add up to 1 over the new capacity. */
class GroundBuiltStandsTest {

    private static Stadium ground(String id, int capacity, GroundBuilt... built) {
        Stadium s = new Stadium();
        s.setDataId(id);
        s.setCapacity(capacity);
        s.getBuilt().addAll(List.of(built));
        return s;
    }

    private static double sum(Layout l) {
        double t = 0;
        for (Section s : l.sections()) {
            t += s.share;
        }
        return t;
    }

    @Test
    void aGroundWithNoWorksKeepsItsDescriptor() {
        assertEquals(GroundStands.shared().layout("deepdale"), GroundStands.forGround(ground("deepdale", 12000)));
        assertNull(GroundStands.forGround(ground("no-such-ground", 8000)), "generic crowd when bare");
        assertNull(GroundStands.forGround(null));
    }

    @Test
    void aBuiltStandAppearsOnItsSideAndTheCapacitySplitSumsToOne() {
        Layout base = GroundStands.shared().layout("deepdale");
        int before = 12000;
        Stadium s = ground("deepdale", before + 1500, new GroundBuilt(GroundWorks.STAND, "NEAR", 1889, 1500));
        Layout l = GroundStands.forGround(s);
        assertNotNull(l);
        assertEquals(base.structures(Side.NEAR).size() + 1, l.structures(Side.NEAR).size());
        Section stand = l.structures(Side.NEAR).get(l.structures(Side.NEAR).size() - 1);
        assertEquals(Kind.STAND, stand.kind);
        assertTrue(stand.covered);
        assertEquals(1500.0 / 13500, stand.share, 1e-9, "the stand holds exactly its places");
        assertEquals(1.0, sum(l), 1e-9);
        Section far = base.structures(Side.FAR).get(0);
        assertEquals(far.share * before, l.structures(Side.FAR).get(0).share * 13500, 1e-6);
        assertEquals(l.sections().size(), GroundStands.people(l, 5000, 13500, false).length);
    }

    @Test
    void bankingTurnsTheEndIntoABankAndFencingFeedsTheOpenPart() {
        Layout base = GroundStands.shared().layout("deepdale");
        Section ropesBefore = base.open(Side.NEAR);
        assertEquals(Kind.ROPES, ropesBefore.kind);
        Stadium s = ground("deepdale", 12000 + 4000 + 500, new GroundBuilt(GroundWorks.BANKING, "NEAR", 1889, 4000),
                new GroundBuilt(GroundWorks.FENCING, "FAR", 1890, 500));
        Layout l = GroundStands.forGround(s);
        assertEquals(Kind.BANK, l.open(Side.NEAR).kind);
        assertEquals((ropesBefore.share * 12000 + 4000) / 16500, l.open(Side.NEAR).share, 1e-9);
        assertEquals((base.open(Side.FAR).share * 12000 + 500) / 16500, l.open(Side.FAR).share, 1e-9);
        assertEquals(1.0, sum(l), 1e-9);
    }

    @Test
    void aBareGroundGetsAGeneratedDescriptorFromCapacityAndWorks() {
        Layout l = GroundStands.forGround(
                ground("no-such-ground", 8000 + 1500, new GroundBuilt(GroundWorks.STAND, "FAR", 1889, 1500)));
        assertNotNull(l);
        assertTrue(l.placeholder);
        assertEquals(1, l.structures(Side.FAR).size());
        assertEquals(1500.0 / 9500, l.structures(Side.FAR).get(0).share, 1e-9);
        assertEquals(Kind.BANK, l.open(Side.LEFT).kind);
        assertEquals(1.0, sum(l), 1e-9);
        Layout bare = GroundStands.generatedFor(ground("no-such-ground", 8000));
        assertNotNull(bare);
        assertEquals(1.0, sum(bare), 1e-9);
        assertEquals(4, bare.sections().size());
    }

    /** FIX-VIEW-CROWD: a ground with no descriptor is drawn to its size: a 60,000 bowl is not a 5,000 field. */
    @Test
    void aGeneratedGroundGrowsWithItsCapacity() {
        assertNull(GroundStands.forMatch(false, null, id -> null, ground("no-such-ground", 3000)),
                "a small ground keeps the generic crowd");
        Layout mid = GroundStands.forMatch(false, null, id -> null, ground("no-such-ground", 20_000));
        Layout bowl = GroundStands.forMatch(false, null, id -> null, ground("no-such-ground", 60_500));
        Layout small = GroundStands.generatedFor(ground("no-such-ground", 3000));
        assertNotNull(mid);
        assertNotNull(bowl);
        assertEquals(1.0, sum(mid), 1e-9);
        assertEquals(1.0, sum(bowl), 1e-9);
        assertTrue(small.structures(Side.FAR).isEmpty());
        assertEquals(Kind.GRANDSTAND, mid.structures(Side.FAR).get(0).kind);
        for (Side end : new Side[] { Side.LEFT, Side.RIGHT }) {
            assertEquals(Kind.STAND, bowl.structures(end).get(0).kind, "a bowl has stands behind the goals");
        }
        assertTrue(bowl.structures(Side.FAR).get(0).length > mid.structures(Side.FAR).get(0).length);
        assertTrue(rowsOf(bowl, Side.FAR) > rowsOf(mid, Side.FAR), "deeper far side");
        assertTrue(rowsOf(mid, Side.FAR) > rowsOf(small, Side.FAR));
        assertTrue(rowsOf(bowl, Side.LEFT) > rowsOf(small, Side.LEFT), "deeper ends");
        assertEquals(1, bowl.structures(Side.NEAR).get(0).depth, 1e-9, "the near line stays thin over the play");
    }

    private static int rowsOf(Layout l, Side side) {
        int rows = 0;
        for (Section s : l.sections()) {
            if (s.side == side) {
                rows = Math.max(rows, s.maxRows());
            }
        }
        return rows;
    }

    @Test
    void anAiClubsGroundReadsTheSameWay() {
        Stadium ai = ground("anfield", 20000 + 200, new GroundBuilt(GroundWorks.PRESS, "FAR", 1890, 200));
        Layout l = GroundStands.forMatch(false, null, id -> null, ai);
        assertNotNull(l);
        assertEquals(1.0, sum(l), 1e-9);
        Section press = l.structures(Side.FAR).get(l.structures(Side.FAR).size() - 1);
        assertTrue(press.covered);
    }

    @Test
    void theSideWithLeastCoverIsPicked() {
        Layout deepdale = GroundStands.shared().layout("deepdale"); // only the far side has a grandstand
        assertEquals("NEAR", GroundBuiltStands.pickSide(deepdale, GroundWorks.STAND));
        Layout withNear = GroundStands.forGround(ground("deepdale", 13500,
                new GroundBuilt(GroundWorks.STAND, "NEAR", 1889, 1500)));
        assertEquals("LEFT", GroundBuiltStands.pickSide(withNear, GroundWorks.STAND), "near is covered now");
        assertEquals("LEFT", GroundBuiltStands.pickSide(deepdale, GroundWorks.BANKING), "banks go on an end");
        assertEquals("NEAR", GroundBuiltStands.pickSide(null, GroundWorks.PRESS));
    }

    @Test
    void manyStandsOnOneSideNeverOverlapAndShareStaysOne() {
        GroundBuilt[] many = new GroundBuilt[8];
        for (int i = 0; i < many.length; i++) {
            many[i] = new GroundBuilt(GroundWorks.STAND, "RIGHT", 1889 + i, 1000);
        }
        Layout l = GroundStands.forGround(ground("no-such-ground", 8000 + 8000, many));
        assertEquals(1.0, sum(l), 1e-9);
        List<Section> right = l.structures(Side.RIGHT);
        for (int i = 0; i < right.size(); i++) {
            for (int j = i + 1; j < right.size(); j++) {
                assertTrue(Math.abs(right.get(i).at * 32 - right.get(j).at * 32) >= 30 - 1e-9, "no overlap on the end");
            }
        }
    }
}

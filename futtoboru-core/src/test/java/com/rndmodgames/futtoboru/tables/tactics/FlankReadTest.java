package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.ui.TacticBoard;

/** UXP-18: the flank read from the scouts' stars of the opponent's two wings. */
class FlankReadTest {

    private static TacticBoard.Foe foe(int slot, double lateral, int lo, int hi) {
        return new TacticBoard.Foe(slot, 0.5, lateral, "m" + slot,
                lo < 0 ? PerceptionStars.NONE : new PerceptionStars.Rating(true, lo, hi), false);
    }

    private static TacticBoard.Opposition wings(int leftLo, int leftHi, int rightLo, int rightHi) {
        List<TacticBoard.Foe> men = new ArrayList<>();
        men.add(foe(1, 0.8, leftLo, leftHi));
        men.add(foe(2, 0.6, leftLo, leftHi));
        men.add(foe(3, -0.8, rightLo, rightHi));
        men.add(foe(4, -0.6, rightLo, rightHi));
        men.add(foe(5, 0.0, 8, 8));
        return new TacticBoard.Opposition(men, null);
    }

    @Test
    void noMatchAndNoReportAreSaidPlainly() {
        assertEquals(FlankRead.Kind.NO_MATCH, FlankRead.of(false, null).kind());
        assertEquals(FlankRead.Kind.NO_REPORT, FlankRead.of(true, null).kind());
        assertEquals(FlankRead.Kind.NO_REPORT, FlankRead.of(true, TacticBoard.Opposition.none("x")).kind());
        assertTrue(FlankRead.of(true, null).unknown());
    }

    @Test
    void theWeakerWingIsNamedAndSureWhenTheSpreadsDoNotOverlap() {
        FlankRead.Read r = FlankRead.of(true, wings(2, 3, 7, 8));
        assertEquals(FlankRead.Kind.WEAK_LEFT, r.kind());
        assertTrue(r.sure());
        assertEquals("uxp18_flank_weak_left", r.key());
        FlankRead.Read other = FlankRead.of(true, wings(7, 8, 2, 3));
        assertEquals(FlankRead.Kind.WEAK_RIGHT, other.kind());
        assertEquals("uxp18_flank_weak_right", other.key());
    }

    @Test
    void aWideSpreadOnlySeems() {
        FlankRead.Read r = FlankRead.of(true, wings(1, 7, 4, 10));
        assertEquals(FlankRead.Kind.WEAK_LEFT, r.kind());
        assertTrue(!r.sure());
        assertEquals("uxp18_flank_weak_left_maybe", r.key());
    }

    @Test
    void alikeWingsAndUnseenWingsAreSaid() {
        assertEquals(FlankRead.Kind.ALIKE, FlankRead.of(true, wings(5, 6, 5, 6)).kind());
        assertEquals(FlankRead.Kind.UNSEEN, FlankRead.of(true, wings(-1, -1, 5, 6)).kind());
        assertTrue(FlankRead.of(true, wings(-1, -1, 5, 6)).unknown());
    }
}

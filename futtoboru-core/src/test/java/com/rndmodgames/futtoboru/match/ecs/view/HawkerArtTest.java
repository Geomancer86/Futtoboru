package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * VIEW-HAWKERS-ART: the vendors' baked figures. The Python baker (tools/art/match, test_hawkers.py) pins the pixels; this
 * pins the names the viewer asks for, the sheet's frame size, the ware colours and that the walk is a closed form.
 */
class HawkerArtTest {

    private static final SpriteIndex INDEX = SpriteIndex.load();

    @Test
    void everyFigureTheViewerAsksForIsOnTheSheetInBothEras() {
        for (int scale = 1; scale <= 2; scale++) {
            SpriteIndex.Layout layout = INDEX.layout("hawkers_" + scale + "x");
            assertNotNull(layout, "hawkers_" + scale + "x");
            for (HawkerLife.Ware w : HawkerLife.Ware.values()) {
                for (boolean shortJacket : new boolean[] { false, true }) {
                    SpriteIndex.Animation walk = layout.animations().get(HawkerArt.name(w, shortJacket) + "/walk");
                    assertNotNull(walk, HawkerArt.name(w, shortJacket));
                    assertEquals(8, walk.dirs());
                    assertTrue(walk.frames() >= 4, "a walk cycle");
                    for (int d = 0; d < 8; d++) {
                        for (int f = 0; f < walk.frames(); f++) {
                            assertNotNull(layout.regions().get(HawkerArt.prefix(w, shortJacket, d) + f),
                                    HawkerArt.prefix(w, shortJacket, d) + f);
                        }
                    }
                }
            }
        }
    }

    @Test
    void theWalkMatchesTheOtherWalkers() {
        SpriteIndex.Animation walk = INDEX.layout("hawkers_2x").animations().get("hawker-pies/walk");
        SpriteIndex.Animation other = INDEX.layout("people_2x").animations().get("committee/walk");
        assertEquals(other.frames(), walk.frames());
        assertEquals(other.fps(), walk.fps());
    }

    @Test
    void frameSizeIsAManWithATray() {
        int[] r1 = INDEX.layout("hawkers_1x").regions().get(HawkerArt.prefix(HawkerLife.Ware.PIES, false, 0) + 0);
        int[] r2 = INDEX.layout("hawkers_2x").regions().get(HawkerArt.prefix(HawkerLife.Ware.PIES, true, 4) + 3);
        assertTrue(r1[3] >= 10 && r1[3] <= 14 && r1[2] >= 6 && r1[2] <= 12, "1x cell " + r1[2] + "x" + r1[3]);
        assertTrue(r2[3] >= 20 && r2[3] <= 26 && r2[2] >= 8 && r2[2] <= 20, "2x cell " + r2[2] + "x" + r2[3]);
    }

    @Test
    void wareColoursPerKindAreDistinctGenericAndMatchTheBaker() {
        assertEquals(0x9A6A3A, HawkerLife.Ware.PIES.tint);
        assertEquals(0x5A6A70, HawkerLife.Ware.DRINKS.tint);
        assertEquals(0xD8D0B8, HawkerLife.Ware.CARDS.tint);
        assertEquals(0xC8B890, HawkerLife.Ware.PROGRAMMES.tint);
        Set<Integer> tints = new HashSet<>();
        for (HawkerLife.Ware w : HawkerLife.Ware.values()) {
            assertTrue(tints.add(w.tint), "one colour per kind: " + w);
        }
        // the names carry no brand and differ per ware and era
        Set<String> names = new HashSet<>();
        for (HawkerLife.Ware w : HawkerLife.Ware.values()) {
            assertTrue(names.add(HawkerArt.name(w, false)) && names.add(HawkerArt.name(w, true)));
        }
        assertEquals(8, names.size());
        assertNotEquals(HawkerArt.coat(false), HawkerArt.coat(true));
    }

    @Test
    void theShortJacketEraComesFromTheEraTableAndIsDeterministic() {
        HawkerLife.Plan early = new HawkerLife.Plan(true, true, true, HawkerLife.MAX);
        HawkerLife.Plan late = new HawkerLife.Plan(true, true, true, HawkerLife.MAX, true);
        assertTrue(HawkerLife.figures(early, HawkerLife.Phase.BREAK, 5, 52, 34, 0.8, 3).stream()
                .noneMatch(HawkerLife.Hawker::shortJacket));
        assertTrue(HawkerLife.figures(late, HawkerLife.Phase.BREAK, 5, 52, 34, 0.8, 3).stream()
                .allMatch(HawkerLife.Hawker::shortJacket));
        assertEquals(HawkerLife.figures(late, HawkerLife.Phase.BREAK, 5, 52, 34, 0.8, 3),
                HawkerLife.figures(late, HawkerLife.Phase.BREAK, 5, 52, 34, 0.8, 3));
        for (int f = 0; f < 8; f++) {
            assertEquals(TouchlinePass.hawkerFrame(12.5, 2, 8), TouchlinePass.hawkerFrame(12.5, 2, 8));
        }
        assertTrue(TouchlinePass.hawkerFrame(0.3, 1, 8) >= 0 && TouchlinePass.hawkerFrame(-4.2, 1, 8) < 8);
    }
}

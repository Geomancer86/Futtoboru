package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.GameData;

/** VIEW-HAWKERS: era-gated vendors, busy at the breaks, a closed form of (seed, view seconds), generic wares only. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class HawkerLifeTest {

    private static final AtmosphereEra ERA = GameData.loadDefault().atmosphere();

    private static HawkerLife.Plan plan(LocalDate day, String region) {
        Set<String> k = Set.of("league");
        return new HawkerLife.Plan(ERA.allow("hawkers", day, region, k).allowed(),
                ERA.allow("hawkers-cards", day, region, k).allowed(),
                ERA.allow("hawkers-programmes", day, region, k).allowed(), HawkerLife.MAX);
    }

    @Test
    void eraGated() {
        HawkerLife.Plan before = plan(LocalDate.of(1888, 3, 1), "england");
        assertEquals(0, HawkerLife.figures(before, HawkerLife.Phase.BREAK, 3, 52, 34, 0.8, 0).size());
        HawkerLife.Plan y1888 = plan(LocalDate.of(1888, 9, 8), "england");
        assertTrue(y1888.pies());
        assertFalse(y1888.cards());
        assertFalse(y1888.programmes());
        List<HawkerLife.Hawker> f = HawkerLife.figures(y1888, HawkerLife.Phase.BREAK, 3, 52, 34, 0.5, 0);
        assertTrue(f.size() >= 2 && f.size() <= 3, "two or three pie sellers before an 1888 match: " + f.size());
        assertTrue(f.stream().allMatch(h -> h.ware() == HawkerLife.Ware.PIES || h.ware() == HawkerLife.Ware.DRINKS));
        HawkerLife.Plan later = plan(LocalDate.of(1905, 9, 2), "england");
        assertTrue(later.cards() && later.programmes());
        assertTrue(HawkerLife.figures(later, HawkerLife.Phase.BREAK, 3, 52, 34, 0.5, 0).stream()
                .anyMatch(h -> h.ware() == HawkerLife.Ware.PROGRAMMES));
        assertEquals(0, HawkerLife.figures(HawkerLife.Plan.NONE, HawkerLife.Phase.BREAK, 3, 52, 34, 0.9, 0).size());
    }

    @Test
    void moreAtTheBreakThanInPlayAndNoneAfter() {
        HawkerLife.Plan p = plan(LocalDate.of(1905, 9, 2), "england");
        int brk = HawkerLife.figures(p, HawkerLife.Phase.BREAK, 9, 52, 34, 0.8, 5).size();
        int play = HawkerLife.figures(p, HawkerLife.Phase.PLAY, 9, 52, 34, 0.8, 5).size();
        assertTrue(brk > play, brk + " vs " + play);
        assertEquals(0, HawkerLife.figures(p, HawkerLife.Phase.OVER, 9, 52, 34, 0.8, 5).size());
        assertTrue(brk <= HawkerLife.MAX);
        HawkerLife.Plan capped = new HawkerLife.Plan(true, true, true, 1);
        assertEquals(1, HawkerLife.figures(capped, HawkerLife.Phase.BREAK, 9, 52, 34, 0.8, 5).size());
    }

    @Test
    void deterministicAndOnTheFarTerrace() {
        HawkerLife.Plan p = plan(LocalDate.of(1905, 9, 2), "england");
        for (double t : new double[] { 0, 37.5, 1800, 2705.25 }) {
            List<HawkerLife.Hawker> a = HawkerLife.figures(p, HawkerLife.Phase.BREAK, 11, 52, 34, 0.7, t);
            assertEquals(a, HawkerLife.figures(p, HawkerLife.Phase.BREAK, 11, 52, 34, 0.7, t));
            for (HawkerLife.Hawker h : a) {
                assertTrue(h.y() > 34 + 3 && h.y() < 34 + 8, "on the terrace: " + h.y());
                assertTrue(h.z() >= 0 && h.z() < 3);
                assertTrue(Math.abs(h.x()) < 52 * 1.1);
            }
        }
        assertFalse(HawkerLife.figures(p, HawkerLife.Phase.BREAK, 11, 52, 34, 0.7, 0)
                .equals(HawkerLife.figures(p, HawkerLife.Phase.BREAK, 11, 52, 34, 0.7, 20)), "they walk");
    }

    @Test
    void noBrandStrings() {
        for (HawkerLife.Ware w : HawkerLife.Ware.values()) {
            assertTrue(Set.of("PIES", "DRINKS", "CARDS", "PROGRAMMES").contains(w.name()));
        }
        for (AtmosphereEra.Row r : ERA.rows()) {
            if (r.effect().startsWith("hawkers")) {
                String s = (r.id() + r.effect()).toLowerCase();
                for (String brand : new String[] { "bovril", "oxo", "pukka", "coca", "pepsi", "bisto", "guinness" }) {
                    assertFalse(s.contains(brand));
                }
            }
        }
        assertTrue(ERA.rows().stream().anyMatch(r -> r.effect().equals("hawkers")));
    }
}

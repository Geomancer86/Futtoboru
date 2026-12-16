package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.GameData;

/** VIEW-CROWD65: the crowd's props by date, read from the shipped atmosphere table (placeholder curves, D30). */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class CrowdLookTest {

    private static final AtmosphereEra ERA = GameData.loadDefault().atmosphere();
    private static final Set<String> LEAGUE = Set.of("league");

    private static CrowdLook on(int year, Set<String> kinds) {
        return CrowdLook.at(ERA, LocalDate.of(year, 10, 1), "england", kinds);
    }

    @Test
    void victorian1888HasHatsAndNothingElse() {
        CrowdLook l = on(1888, LEAGUE);
        assertFalse(l.rattles());
        assertEquals(0, l.rattleShare());
        assertEquals(0, l.scarfShare(), 0.01);
        assertEquals(0, l.rosetteShare(), 0.01);
        assertTrue(l.hatShare() > 0.85);
    }

    @Test
    void rattlesComeWith1900AndRosettesAndScarvesWithTheYears() {
        CrowdLook l = on(1905, LEAGUE);
        assertTrue(l.rattles());
        assertEquals(CrowdLook.RATTLE_RARE, l.rattleShare());
        assertTrue(l.scarfShare() < 0.03);
        assertTrue(l.hatShare() < on(1888, LEAGUE).hatShare());
        CrowdLook m = on(1935, LEAGUE);
        assertTrue(m.rattles());
        assertEquals(CrowdLook.RATTLE_SPARSE, m.rattleShare());
        assertTrue(m.scarfShare() > l.scarfShare());
        assertTrue(m.rosetteShare() > l.rosetteShare());
    }

    @Test
    void hatsThinOutAndScarvesGrowToward1965() {
        CrowdLook a = on(1888, LEAGUE);
        CrowdLook b = on(1935, LEAGUE);
        CrowdLook c = on(1965, LEAGUE);
        assertTrue(a.hatShare() > b.hatShare() && b.hatShare() > c.hatShare());
        assertTrue(c.hatShare() < 0.1);
        assertTrue(c.scarfShare() > b.scarfShare());
        assertTrue(c.rattles());
    }

    @Test
    void aBigCupTieShowsAFewRosettesEvenIn1888() {
        assertEquals(0, on(1888, LEAGUE).rosetteShare(), 0.01);
        assertEquals(CrowdLook.FAVOUR_ROSETTES, on(1888, Set.of("cup", "cup-tie-big")).rosetteShare(), 0.01);
    }

    @Test
    void noDateOrNoTableIsThe1888Look() {
        assertSame(CrowdLook.NONE, CrowdLook.at(ERA, null, "england", LEAGUE));
        assertSame(CrowdLook.NONE, CrowdLook.at(null, LocalDate.of(1935, 1, 1), "england", LEAGUE));
        assertSame(CrowdLook.NONE, CrowdLook.of(null, ERA));
        CrowdLook empty = CrowdLook.at(AtmosphereEra.EMPTY, LocalDate.of(1935, 1, 1), "england", LEAGUE);
        assertFalse(empty.rattles());
        assertEquals(0, empty.scarfShare());
    }

    @Test
    void pickIsSteadyAndSpread() {
        assertEquals(CrowdLook.pick(7L, 3, CrowdLook.SALT_HAT), CrowdLook.pick(7L, 3, CrowdLook.SALT_HAT));
        int below = 0;
        for (int i = 0; i < 2000; i++) {
            double p = CrowdLook.pick(42L, i, CrowdLook.SALT_SCARF);
            assertTrue(p >= 0 && p < 1);
            if (p < 0.25) {
                below++;
            }
        }
        assertTrue(below > 400 && below < 600, "about a quarter: " + below);
    }
}

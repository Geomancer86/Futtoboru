package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.GameData;

/** VIEW-WOMEN: women in the crowd follow the era row, the stand takes more than the terrace, seats are steady. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class CrowdWomenTest {

    private static final AtmosphereEra ERA = GameData.loadDefault().atmosphere();
    private static final int N = 20000;

    private static CrowdLook on(int year, Set<String> kinds, String region) {
        return CrowdLook.at(ERA, LocalDate.of(year, 10, 1), region, kinds);
    }

    private static double fraction(CrowdLook l, int stand) {
        int w = 0;
        for (int i = 0; i < N; i++) {
            if (l.woman(42L, i, stand)) {
                w++;
            }
        }
        return w / (double) N;
    }

    @Test
    void shareFollowsTheRowAndIsGatedByTheEra() {
        CrowdLook l = on(1888, Set.of("league"), "england");
        assertEquals(0.05, l.womenShare(), 0.005);
        assertTrue(on(1930, Set.of("league"), "england").womenShare() > l.womenShare());
        assertEquals(0, CrowdLook.NONE.womenShare());
        assertEquals(0, CrowdLook.at(ERA, LocalDate.of(1880, 10, 1), "england", Set.of("league")).womenShare());
        assertEquals(0, on(1888, Set.of("league"), "nowhere").womenShare());
        assertEquals(0, fraction(CrowdLook.NONE, CrowdMoments.FAR));
    }

    @Test
    void aGalaRaisesTheShare() {
        assertTrue(on(1890, Set.of("gala"), "england").womenShare() > on(1890, Set.of("league"), "england").womenShare());
    }

    @Test
    void theStandGetsMoreWomenThanTheTerrace() {
        CrowdLook l = on(1900, Set.of("league"), "england");
        double stand = fraction(l, CrowdMoments.FAR);
        double terrace = fraction(l, CrowdMoments.END);
        assertTrue(stand > 2 * terrace, stand + " vs " + terrace);
        assertEquals(l.womenShare() * CrowdLook.WOMEN_STAND, stand, 0.01);
        assertEquals(l.womenShare() * CrowdLook.WOMEN_TERRACE, terrace, 0.01);
    }

    @Test
    void theSameSeatIsTheSamePersonEveryTime() {
        CrowdLook l = on(1888, Set.of("league"), "england");
        for (int i = 0; i < 500; i++) {
            assertEquals(l.woman(7L, i, CrowdMoments.FAR), l.woman(7L, i, CrowdMoments.FAR));
        }
        boolean differs = false;
        for (int i = 0; i < 2000 && !differs; i++) {
            differs = l.woman(7L, i, CrowdMoments.FAR) != l.woman(8L, i, CrowdMoments.FAR);
        }
        assertTrue(differs);
    }

    @Test
    void skirtsAreLongWhileHatsAreWornAndShortenAfter() {
        assertTrue(on(1888, Set.of("league"), "england").skirtLength() > 0.4);
        assertTrue(on(1965, Set.of("league"), "england").skirtLength() < 0.2);
    }
}

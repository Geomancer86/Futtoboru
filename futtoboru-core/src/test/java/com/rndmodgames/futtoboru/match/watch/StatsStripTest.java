package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.report.MatchStats;

/** MATCH-UX-6: the possession display rule: a dash before enough touches, then 0-100 shares that sum to 100. */
class StatsStripTest {

    @Test
    void tooFewTouchesPrintTheDashNeverOneHundredToNothing() {
        assertEquals("-", StatsStrip.possession(100, StatsStrip.MIN_TOUCHES - 1, "-"));
        assertEquals("-", StatsStrip.possession(-1, 500, "-"));
        assertEquals("100% - 0%", StatsStrip.possession(100, StatsStrip.MIN_TOUCHES, "-"));
    }

    @Test
    void enoughTouchesSumToOneHundredAndStayInRange() {
        for (int home = -5; home <= 105; home++) {
            String s = StatsStrip.possession(home, 40, "-");
            if (home < 0) {
                assertEquals("-", s);
                continue;
            }
            String[] f = s.replace("%", "").split(" - ");
            int h = Integer.parseInt(f[0]);
            int a = Integer.parseInt(f[1]);
            assertTrue(h >= 0 && h <= 100 && a >= 0 && a <= 100, s);
            assertEquals(100, h + a, s);
        }
        assertEquals("52% - 48%", StatsStrip.possession(52, MatchStats.UNKNOWN, "-"));
    }
}

package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.finances.PerceivedMoney;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/** AI-DOUBT (D31): an AI read of a rival's figure differs from the truth within the player's band and is stable per seed. */
@Tag("slow")
class RivalDoubtTest extends ScreenHarness {

    @Test
    void aRivalIsReadWithDoubtWithinTheBandAndStablePerSeedAndOwnIsExact() {
        application.setSeed(1888L);
        SaveGame save = NewGameFixture.newGame(application);
        Club mine = save.getCurrentClub();
        Club rival = save.getAllClubs().stream().filter(c -> c != mine && c.getId() != null).findFirst().orElseThrow();
        assertNotNull(rival);

        double half = RivalDoubt.strengthSpread(save, mine, rival);
        assertTrue(half > 0 && half < PerceivedMoney.spread(save, mine, rival), "strength doubt is the narrower one");
        int moved = 0;
        for (int i = 0; i < 12; i++) {
            double truth = 8 + i;
            double read = RivalDoubt.strength(save, mine, rival, "eleven", truth);
            assertEquals(read, RivalDoubt.strength(save, mine, rival, "eleven", truth), 0, "stable for the seed");
            assertTrue(Math.abs(read - truth) <= half * truth * RivalDoubt.SKEW + 1e-9, "inside the band: " + read);
            if (read != truth) {
                moved++;
            }
        }
        assertTrue(moved >= 10, "the read is not the truth: " + moved);
        assertEquals(12.5, RivalDoubt.strength(save, mine, mine, "eleven", 12.5), 0, "own figures are exact");

        BigDecimal truth = new BigDecimal("5000");
        PerceivedMoney.Band band = PerceivedMoney.band(save, RivalDoubt.root(save), mine, rival, "balance", truth);
        BigDecimal read = RivalDoubt.money(save, mine, rival, "balance", truth);
        assertTrue(read.compareTo(band.lo()) >= 0 && read.compareTo(band.hi()) <= 0, "inside the player's band");
        int off = 0;
        for (int v = 1000; v < 9000; v += 700) { // rounding may land one middle on the truth, not most
            BigDecimal t = BigDecimal.valueOf(v);
            BigDecimal r = RivalDoubt.money(save, mine, rival, "balance", t);
            PerceivedMoney.Band b = PerceivedMoney.band(save, RivalDoubt.root(save), mine, rival, "balance", t);
            assertTrue(r.compareTo(b.lo()) >= 0 && r.compareTo(b.hi()) <= 0);
            off += r.compareTo(t) != 0 ? 1 : 0;
        }
        assertTrue(off >= 8, "the middle of a band is mostly not the truth: " + off);
        assertEquals(read, RivalDoubt.money(save, mine, rival, "balance", truth));
        assertEquals(truth, RivalDoubt.money(save, mine, mine, "balance", truth));

        application.setSeed(1889L);
        SaveGame other = NewGameFixture.newGame(application);
        Club m2 = other.getCurrentClub();
        Club r2 = other.getAllClubs().stream().filter(c -> c != m2 && c.getId() != null).findFirst().orElseThrow();
        boolean differs = false;
        for (int i = 0; i < 6 && !differs; i++) {
            differs = RivalDoubt.strength(other, m2, r2, "eleven", 9 + i) != RivalDoubt.strength(save, mine, rival, "eleven", 9 + i);
        }
        assertTrue(differs || other.getSeed() == null || other.getSeed().equals(save.getSeed()), "another seed, another read");
    }
}

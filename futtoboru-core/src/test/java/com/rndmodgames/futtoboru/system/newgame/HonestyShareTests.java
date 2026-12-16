package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.GameData;

/** HON-c: the share of men from the record, made up and guessed in a start world, counted from the loaded data. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class HonestyShareTests {

    @Test
    void sourcedGeneratedAndPlaceholderMenAreCountedApart() {
        GameData data = GameData.load(new GameData.ClasspathSource("gamedata-fixtures/named"));
        HonestyShare.Counts c = HonestyShare.of(data, "1900-01");
        // Ann + Carl sourced; Fay generated (in two squads, counted once); Eve a placeholder with a line-up source
        assertEquals(4, c.men());
        assertEquals(2, c.record());
        assertEquals(1, c.generated());
        assertEquals(1, c.guessed());
        assertArrayEquals(new int[] { 50, 25, 25 }, c.percents());
        assertEquals(3, c.stars(), "half history: the third band");
        assertEquals("honesty_3", c.wordKey());
    }

    @Test
    void theSquadsAreWalkedOncePerReadSeasonAndCountry() {
        GameData data = GameData.load(new GameData.ClasspathSource("gamedata-fixtures/named"));
        int before = HonestyShare.countedRuns();
        HonestyShare.Counts first = HonestyShare.of(data, "1900-01");
        assertEquals(before + 1, HonestyShare.countedRuns());
        assertEquals(first, HonestyShare.of(data, "1900-01"));
        assertEquals(before + 1, HonestyShare.countedRuns(), "the second ask is the cached answer");
        HonestyShare.of(data, "1900-01", "england");
        assertEquals(before + 2, HonestyShare.countedRuns(), "another country is another count");
    }

    @Test
    void aCountryCountsOnlyItsOwnClubs() {
        GameData data = GameData.load(new GameData.ClasspathSource("gamedata-fixtures/named"));
        assertEquals(4, HonestyShare.of(data, "1900-01", "england").men());
        assertEquals(0, HonestyShare.of(data, "1900-01", "nowhere").men());
        assertEquals("honesty_none", HonestyShare.of(data, "1900-01", "nowhere").wordKey());
    }

    @Test
    void percentsAlwaysAddUpToOneHundred() {
        for (int n = 1; n < 60; n++) {
            for (int a = 0; a <= n; a += 3) {
                int b = (n - a) / 2;
                int[] p = new HonestyShare.Counts(n, a, b, n - a - b).percents();
                assertEquals(100, p[0] + p[1] + p[2], n + "/" + a);
            }
        }
        assertArrayEquals(new int[3], new HonestyShare.Counts(0, 0, 0, 0).percents());
    }

    @Test
    void noDataHasNoRating() {
        assertEquals(0, HonestyShare.of(null, "1888-89").stars());
        assertEquals(0, HonestyShare.of(GameData.load(new GameData.ClasspathSource("gamedata-fixtures/named")),
                "1999-00").men());
    }

    @Test
    void theBandsFollowTheRecordShare() {
        assertEquals(5, new HonestyShare.Counts(100, 100, 0, 0).stars());
        assertEquals(1, new HonestyShare.Counts(100, 5, 90, 5).stars());
    }

    @Test
    void the1888WorldHasMenFromTheRecordAndMadeUpOnes() {
        HonestyShare.Counts c = HonestyShare.of(GameData.loadDefault(), "1888-89");
        assertTrue(c.record() > 0 && c.generated() + c.guessed() > 0, c.toString());
        assertEquals(c.men(), c.record() + c.generated() + c.guessed());
    }
}

package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** PROMO-PEOPLE: core births from the R-710..R-733 proposals and the R-726 dedupes that dropped core ids. */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class PromoPeopleTests {

    private static final Map<String, String> DROPPED = Map.of(
            "edward-may-1865", "teddy-may-1865",
            "robert-holmes-1867", "bob-holmes-1867",
            "robert-buchanan-1865", "robert-buchanan-1867",
            "jimmy-turner-1865", "jimmy-turner-1865-2",
            "bob-ramsay-1863", "bob-ramsay-1865",
            "bob-kelso-1863", "bob-kelso-1865");

    @Test
    void droppedCoreIdsResolveToTheKeptManAndCoreLoadsClean() {
        GameData data = GameData.loadDefault();

        assertEquals("", data.getReport().errorsText());
        for (Map.Entry<String, String> e : DROPPED.entrySet()) {
            assertEquals(e.getValue(), data.resolve(GameData.PERSON, e.getKey()), e.getKey());
            DataRecord kept = data.get(GameData.PERSON, e.getValue());
            assertNotNull(kept, e.getValue());
            assertEquals("core", kept.pack(), e.getValue() + " lives in core");
            // the old id only exists as an alias of the kept man
            assertEquals(kept, data.get(GameData.PERSON, e.getKey()), e.getKey());
        }
    }

    @Test
    void theCoreBirthsArePresent() {
        GameData data = GameData.loadDefault();
        Map<String, String> births = Map.of(
                "johnny-hill-1860", "1862-07-03",
                "george-goodfellow-1865", "1869-12-10",
                "william-smith-1868", "1868-11-10",
                "tom-forrester-1865", "1864-06",
                "jimmy-turner-1865-2", "1866-10-06",
                "bob-kelso-1865", "1865-10-02");
        for (Map.Entry<String, String> e : births.entrySet()) {
            assertEquals(e.getValue(), data.get(GameData.PERSON, e.getKey()).str("born"), e.getKey());
        }
    }
}

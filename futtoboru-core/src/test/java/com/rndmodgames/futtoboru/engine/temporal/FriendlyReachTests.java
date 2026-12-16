package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * FIX-ARG-MATCHDAY: friendly and fixture-offer partners are within reach: the same country, or a country of the same
 * {@code friendlyReach} group in countries.json. Lomas Athletic and Celtic are not; Preston and Queen's Park are.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class FriendlyReachTests {

    private static final Map<String, String> GROUPS = Map.of("england", "british-isles", "scotland", "british-isles",
            "argentina", "river-plate", "uruguay", "river-plate");

    private final Map<String, String> before = FriendlyReach.installed();

    @AfterEach
    void reset() {
        FriendlyReach.install(before); // the groups loaded before this test, for any test after it
    }

    private static Club club(String country) {
        Club c = new Club();
        if (country != null) {
            Country k = new Country();
            k.setDataId(country);
            c.setCountry(k);
        }
        return c;
    }

    @Test
    void sameCountryOrSameGroupIsWithinReach() {
        FriendlyReach.install(GROUPS);
        assertTrue(FriendlyReach.withinReach(club("argentina"), club("argentina")));
        assertTrue(FriendlyReach.withinReach(club("england"), club("scotland")), "the League's Scottish friendlies");
        assertTrue(FriendlyReach.withinReach(club("argentina"), club("uruguay")), "across the River Plate");
        assertFalse(FriendlyReach.withinReach(club("argentina"), club("scotland")), "Lomas does not write to Celtic");
        assertFalse(FriendlyReach.withinReach(club("england"), club("uruguay")));
        assertFalse(FriendlyReach.withinReach(club("france"), club("belgium")), "no group: own country only");
        assertTrue(FriendlyReach.withinReach(club("france"), club("france")));
    }

    @Test
    void aClubWithoutACountryIsNeverLeftOut() {
        FriendlyReach.install(GROUPS);
        assertTrue(FriendlyReach.withinReach(club(null), club("argentina")));
        assertTrue(FriendlyReach.withinReach(club("scotland"), null));
        assertFalse(FriendlyReach.sameCountry(club(null), club(null)));
    }

    @Test
    void theGroupsComeFromCountriesJson() {
        GameData data = GameData.loadDefault();
        Map<String, String> found = new java.util.HashMap<>();
        for (DataRecord r : data.all(GameData.COUNTRY)) {
            if (r.has("friendlyReach")) {
                found.put(r.id(), r.str("friendlyReach"));
            }
        }
        assertEquals("british-isles", found.get("england"));
        assertEquals("british-isles", found.get("scotland"));
        assertEquals("british-isles", found.get("wales"));
        assertEquals("british-isles", found.get("ireland"));
        assertEquals("river-plate", found.get("argentina"));
        assertEquals("river-plate", found.get("uruguay"));
    }
}

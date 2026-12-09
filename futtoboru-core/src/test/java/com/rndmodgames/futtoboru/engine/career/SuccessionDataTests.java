package com.rndmodgames.futtoboru.engine.career;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** SUCC-01 (D83): both files load and resolve by country and date (an Argentine 1965 and an English 1888 row). */
class SuccessionDataTests {

    @Test
    void filesLoad() {
        assertTrue(SuccessionRules.rowCount() > 60);
        assertTrue(FamilyRules.rowCount() > 40);
    }

    @Test
    void englishEighteenEightyEight() {
        assertEquals(40, SuccessionRules.kindWeight("heir", "england", 1888), 1e-9);
        assertEquals(0.70, SuccessionRules.keepShare("protege", "tactics", "england", 1888), 1e-9);
        assertEquals(2, SuccessionRules.relearnRate("heir", "england", 1888), 1e-9);
        assertEquals(60, SuccessionRules.earlyHandoverAge("england", 1888));
        assertEquals(12, FamilyRules.leaveSchoolAge("england", 1888));
        assertEquals(26, FamilyRules.marryAgeMin("england", 1888));
        assertFalse(FamilyRules.twoSurnames("england", 1888));
        assertTrue(SuccessionRules.isPlaceholder("kind-weight", "heir", "england", 1888));
    }

    @Test
    void argentineNineteenSixtyFive() {
        // the 1950 row (latest from <= 1965) wins over the 1890 one
        assertEquals(20, SuccessionRules.kindWeight("heir", "argentina", 1965), 1e-9);
        assertEquals(14, FamilyRules.leaveSchoolAge("argentina", 1965));
        assertTrue(FamilyRules.twoSurnames("argentina", 1965));
        // a country-less row (the keep shares) holds for every country
        assertEquals(0.5, SuccessionRules.keepShare("heir", "administration", "argentina", 1965), 1e-9);
        assertTrue(FamilyRules.isPlaceholder("heir-min-age", "argentina", 1965));
    }
}

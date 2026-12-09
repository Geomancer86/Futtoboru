package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;

/** DC-03b (D80): the pound fallback of the admission tables is the data's default country, not a literal. */
class AdmissionDefaultCountryTests extends BaseTest {

    @Test
    void thePoundFallbackIsTheFlaggedDefault() {
        assertEquals("england", AdmissionTables.poundFallback());
    }

    @Test
    void aClubOfNoCountryInPoundsReadsTheDefaultTable() {
        assertEquals("england", AdmissionTables.tableCountry(null, List.of("england", "argentina")));
        assertNull(AdmissionTables.tableCountry(null, List.of("argentina")));
    }
}

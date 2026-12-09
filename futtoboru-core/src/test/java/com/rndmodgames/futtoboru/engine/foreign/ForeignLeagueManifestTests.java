package com.rndmodgames.futtoboru.engine.foreign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.newgame.Detail;

/** W65-05: the foreign-leagues manifest loads, Argentina is its first entry (W65-07 adds the others), and the loader reads more than one. */
class ForeignLeagueManifestTests {

    @Test
    void gameManifestStartsWithArgentina() {
        List<ForeignLeagueManifest.Entry> all = ForeignLeagueManifest.entries();
        assertEquals(15, all.size(), "Argentina, the eleven leagues of W65-07 and Primera B, C, D (C2-18d)");
        assertEquals(ForeignLeagues.ARGENTINA, all.get(0).id());
        ForeignLeagueManifest.Entry arg = ForeignLeagueManifest.entry(ForeignLeagues.ARGENTINA);
        assertNotNull(arg);
        assertEquals("argentina", arg.country());
        assertEquals("foreign/argentina.csv", arg.resource());
        assertEquals("CY", arg.calendar());
        assertEquals(1893, arg.firstYear());
        assertEquals(Detail.SCORES, arg.detail());
        assertEquals("foreign_argentina_name", arg.textKey());
        assertNotNull(ForeignLeagueManifest.class.getClassLoader().getResource(arg.resource()), "its CSV exists");
    }

    @Test
    void foreignLeaguesReadsTheManifest() {
        assertEquals("argentina", ForeignLeagues.ARGENTINA_COUNTRY);
        assertEquals(1893, ForeignLeagues.FIRST_YEAR);
    }

    @Test
    void loaderHandlesTwoEntriesAndDefaults() {
        List<ForeignLeagueManifest.Entry> two = ForeignLeagueManifest.load("foreign-test/leagues.json");
        assertEquals(2, two.size());
        ForeignLeagueManifest.Entry dummy = ForeignLeagueManifest.find(two, "dummy-primera");
        assertNotNull(dummy);
        assertEquals("uruguay", dummy.country());
        assertEquals("AM", dummy.calendar());
        assertEquals(1900, dummy.firstYear());
        assertEquals(Detail.SQUADS, dummy.detail(), "old name L1 reads as Squads (LD-01)");
        assertEquals("foreign_uruguay_name", dummy.textKey(), "default name key from the country");
        assertNotNull(ForeignLeagueManifest.find(two, ForeignLeagues.ARGENTINA));
        assertNull(ForeignLeagueManifest.find(two, "nope"));
    }

    @Test
    void missingManifestIsEmpty() {
        assertTrue(ForeignLeagueManifest.load("foreign-test/none.json").isEmpty());
    }
}

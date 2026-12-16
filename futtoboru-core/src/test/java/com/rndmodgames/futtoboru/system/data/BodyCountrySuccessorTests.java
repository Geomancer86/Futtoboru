package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Country;

/** POL-04: the DFB's country reads west-germany until 2 Oct 1990 and germany from 3 Oct 1990 (dated successor). */
@Tag("slow") // D111: 9 s, over the 2 s of a per-merge test
class BodyCountrySuccessorTests {

    private static Country state(String id, String from, String until, String... successors) {
        Country c = new Country();
        c.setDataId(id);
        c.setDates(from, until);
        c.setSuccessors(List.of(successors));
        return c;
    }

    private static final Map<String, Country> WORLD = Map.of(
            "west-germany", state("west-germany", "1949-05-23", "1990-10-02", "germany"),
            "germany", state("germany", null, null),
            "east-germany", state("east-germany", "1949-10-07", "1990-10-02"),
            "ussr", state("ussr", null, "1991-12-26", "russia", "ukraine"));

    private static String on(String id, int y, int m, int d) {
        return StatesByDate.countryIdOn(id, LocalDate.of(y, m, d), WORLD::get);
    }

    @Test
    void dfbReadsWestGermanyBeforeAndGermanyAfterReunification() {
        assertEquals("west-germany", on("west-germany", 1965, 8, 21));
        assertEquals("west-germany", on("west-germany", 1990, 10, 2));
        assertEquals("germany", on("west-germany", 1990, 10, 3));
        assertEquals("germany", on("west-germany", 1991, 6, 1));
    }

    @Test
    void otherReadsAreUnchanged() {
        assertEquals("germany", on("germany", 1965, 8, 21));
        assertEquals("east-germany", on("east-germany", 1965, 8, 21));
        assertEquals("east-germany", on("east-germany", 1995, 1, 1)); // no successor named: stays
        assertEquals("ussr", on("ussr", 1995, 1, 1)); // two successors are ambiguous: stays
        assertEquals("nowhere", on("nowhere", 1995, 1, 1));
        assertNull(on(null, 1995, 1, 1));
        assertEquals("west-germany", StatesByDate.countryIdOn("west-germany", null, WORLD::get));
    }

    @Test
    void storedIdsStillResolveInTheData() {
        GameData g = GameData.loadDefault();
        assertEquals("", g.getReport().errorsText());
        LivingHistoryData.Body dfb = g.livingHistory().body("dfb-1950");
        assertNotNull(dfb);
        assertEquals("west-germany", dfb.country());
        assertEquals(List.of("fifa", "uefa"), dfb.parentsOn(LocalDate.of(1965, 8, 21)));
    }

    /** FU-SUCCESSOR: owner and AuthorityOverview read the successor from 3 Oct 1990, the stored state before. */
    @Test
    void ownerAndAuthorityOverviewFollowTheSuccessor() {
        LivingHistoryData h = GameData.loadDefault().livingHistory();
        LivingHistoryData.Body dfb = h.body("dfb-1950");
        java.util.function.Function<String, Country> look = WORLD::get;
        LocalDate d1965 = LocalDate.of(1965, 8, 21);
        LocalDate d1990 = LocalDate.of(1990, 10, 2);
        LocalDate d1991 = LocalDate.of(1990, 10, 3);
        for (LocalDate d : List.of(d1965, d1990)) {
            assertEquals("west-germany", com.rndmodgames.futtoboru.tables.authority.AuthorityOverview.countryOf(h, dfb, d, look));
            assertEquals(true, com.rndmodgames.futtoboru.tables.authority.AuthorityOverview.bodiesFor(h, "west-germany", d, look).contains("dfb-1950"));
            assertEquals(false, com.rndmodgames.futtoboru.tables.authority.AuthorityOverview.bodiesFor(h, "germany", d, look).contains("dfb-1950"));
        }
        assertEquals("germany", com.rndmodgames.futtoboru.tables.authority.AuthorityOverview.countryOf(h, dfb, d1991, look));
        assertEquals(true, com.rndmodgames.futtoboru.tables.authority.AuthorityOverview.bodiesFor(h, "germany", d1991, look).contains("dfb-1950"));
        assertEquals(false, com.rndmodgames.futtoboru.tables.authority.AuthorityOverview.bodiesFor(h, "west-germany", d1991, look).contains("dfb-1950"));
        // owner: a synthetic body holding a power in west-germany
        LivingHistoryData.Body fake = new LivingHistoryData.Body("dfb-x", "DFB", 0, 0, LocalDate.of(1950, 1, 21), List.of(),
                "*", 20, 0.667, "west-germany", "national", null, List.of(),
                List.of(new LivingHistoryData.Power("discipline", LocalDate.of(1950, 1, 21), null, null)), List.of(), null, null,
                Map.of());
        LivingHistoryData w = new LivingHistoryData(Map.of("dfb-x", fake), h.constants());
        assertEquals(fake, w.owner("discipline", "west-germany", d1965, look));
        assertEquals(fake, w.owner("discipline", "west-germany", d1990, look));
        assertNull(w.owner("discipline", "germany", d1990, look));
        assertNull(w.owner("discipline", "west-germany", d1991, look));
        assertEquals(fake, w.owner("discipline", "germany", d1991, look));
    }
}

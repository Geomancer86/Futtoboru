package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Country;

/**
 * W65-02 (D73 Q1 B, Q2 A, Q3 A): the historical states of the shipped countries.json exist on their sourced dates and
 * a New Game outside them does not offer them; their successors are hidden while they stand; names by date.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class HistoricalStatesTests {

    private static final Map<String, Country> BY_ID = new LinkedHashMap<>();
    private static final List<Country> ALL = new ArrayList<>();

    @BeforeAll
    static void load() {
        GameData data = GameData.loadDefault();
        assertTrue(data.getReport().getErrors().isEmpty(), data.getReport().getErrors().toString());
        for (DataRecord r : data.all(GameData.COUNTRY)) {
            Country c = new Country();
            c.setDataId(r.id());
            c.setCommonName(r.str("name"));
            StatesByDate.dateFrom(c, r, data);
            BY_ID.put(r.id(), c);
            ALL.add(c);
        }
    }

    private static Country c(String id) {
        Country c = BY_ID.get(id);
        assertNotNull(c, id);
        return c;
    }

    private static boolean offered(String id, String day) {
        return StatesByDate.isOffered(c(id), ALL, LocalDate.parse(day));
    }

    /** the state is offered on its first and last day and in 1965, hidden the day before and the day after */
    private static void livesFromTo(String id, String first, String last) {
        assertEquals(first, c(id).getFrom(), id + " from");
        assertEquals(last, c(id).getUntil(), id + " until");
        assertTrue(offered(id, first), id + " on " + first);
        assertTrue(offered(id, "1965-08-21"), id + " in 1965");
        assertTrue(offered(id, last), id + " on " + last);
        assertFalse(offered(id, LocalDate.parse(first).minusDays(1).toString()), id + " before " + first);
        assertFalse(offered(id, LocalDate.parse(last).plusDays(1).toString()), id + " after " + last);
        assertFalse(offered(id, "1888-09-08"), id + " in 1888");
    }

    @Test
    void sovietUnion1922To1991StandsForItsFifteenRepublics() {
        livesFromTo("soviet-union", "1922-12-30", "1991-12-26");
        assertEquals(15, c("soviet-union").getSuccessors().size());
        assertFalse(offered("russia", "1965-08-21"));
        assertFalse(offered("ukraine", "1965-08-21"));
        assertTrue(offered("russia", "1888-09-08"));
        assertTrue(offered("russia", "1991-12-27"));
    }

    @Test
    void eastGermany1949To1990() {
        livesFromTo("east-germany", "1949-10-07", "1990-10-02");
        assertEquals(Arrays.asList("germany"), c("east-germany").getSuccessors());
    }

    @Test
    void westGermany1949To1990MergesBackIntoGermany() {
        livesFromTo("west-germany", "1949-05-23", "1990-10-02");
        assertEquals(Arrays.asList("germany"), c("west-germany").getSuccessors());
        assertTrue(offered("germany", "1888-09-08"));
        assertTrue(offered("germany", "1949-05-22"));
        assertFalse(offered("germany", "1965-08-21"));
        assertTrue(offered("germany", "1990-10-03"));
    }

    @Test
    void yugoslavia1918To1992() {
        livesFromTo("yugoslavia", "1918-12-01", "1992-04-27");
        assertTrue(c("yugoslavia").getSuccessors().containsAll(Arrays.asList("serbia", "croatia", "slovenia")));
        assertFalse(offered("serbia", "1965-08-21"));
        assertTrue(offered("serbia", "1893-09-01"));
    }

    @Test
    void czechoslovakia1918To1992() {
        livesFromTo("czechoslovakia", "1918-10-28", "1992-12-31");
        assertEquals(Arrays.asList("czech-republic", "slovakia"), c("czechoslovakia").getSuccessors());
        assertFalse(offered("slovakia", "1965-08-21"));
        assertTrue(offered("slovakia", "1993-01-01"));
    }

    @Test
    void republicOfIrelandFrom1921BesideTheIfaSide() {
        assertEquals("1921-05-03", c("republic-of-ireland").getFrom());
        assertTrue(offered("republic-of-ireland", "1921-05-03"));
        assertTrue(offered("republic-of-ireland", "1965-08-21"));
        assertTrue(offered("republic-of-ireland", "2026-12-06"));
        assertFalse(offered("republic-of-ireland", "1921-05-02"));
        assertFalse(offered("republic-of-ireland", "1888-09-08"));
        assertTrue(offered("ireland", "1888-09-08"));
        assertTrue(offered("ireland", "1965-08-21"));
    }

    @Test
    void namesByDate() {
        assertEquals("Ireland", c("ireland").getNameOn("1888-09-08"));
        assertEquals("Ireland", c("ireland").getNameOn("1921-05-02"));
        assertEquals("Northern Ireland", c("ireland").getNameOn("1921-05-03"));
        assertEquals("Northern Ireland", c("ireland").getNameOn("1965-08-21"));
        assertEquals("Southern Ireland", c("republic-of-ireland").getNameOn("1921-09-17"));
        assertEquals("Irish Free State", c("republic-of-ireland").getNameOn("1930-01-01"));
        assertEquals("Ireland", c("republic-of-ireland").getNameOn("1940-01-01"));
        assertEquals("Republic of Ireland", c("republic-of-ireland").getNameOn("1965-08-21"));
        assertEquals("Kingdom of Serbs, Croats and Slovenes", c("yugoslavia").getNameOn("1925-01-01"));
        assertEquals("Yugoslavia", c("yugoslavia").getNameOn("1965-08-21"));
        // Q1 B: "West Germany" is its own id; germany keeps its name on both sides of the split
        assertEquals("West Germany", c("west-germany").getNameOn("1966-07-30"));
        assertEquals("Germany", c("germany").getNameOn("1938-06-04"));
        assertEquals("Germany", c("germany").getNameOn("1990-10-03"));
        assertEquals("Soviet Union", c("soviet-union").getNameOn(LocalDate.of(1965, 8, 21)));
    }

    @Test
    void bornByKeepsDissolvedStatesAndDropsUnfoundedOnes() {
        List<Country> in1888 = StatesByDate.bornBy(ALL, LocalDate.of(1888, 9, 8));
        assertFalse(in1888.contains(c("west-germany")));
        assertFalse(in1888.contains(c("soviet-union")));
        assertTrue(in1888.contains(c("germany")));
        List<Country> in1995 = StatesByDate.bornBy(ALL, LocalDate.of(1995, 8, 1));
        assertTrue(in1995.contains(c("soviet-union")), "born in the USSR, managing in 1995");
        assertEquals(ALL, StatesByDate.offered(ALL, null));
    }
}

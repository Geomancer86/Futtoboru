package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ARG-COPA69 (D85): the Copa Argentina as data. Years 1969 and 1970 have a closed entrant record of 32 clubs and the
 * sourced tie rule (two legs on aggregate, a level aggregate to penalties, no away goals); the cup opens in 1969,
 * is suspended from 1971 and the 1970 edition is abandoned after the final's first leg. 1968 and 1971 have none.
 * No Java names the cup: the rules are read from the data.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class CopaArgentinaRulesTests {

    private static final String CUP = "copa-argentina";
    private static GameData data;

    @BeforeAll
    static void load() {
        data = GameData.loadDefault();
        List<Qualification.Rule> rules = new ArrayList<>();
        for (DataRecord rec : data.records("qualification", null)) {
            rules.add(Qualification.parse(rec::raw));
        }
        Qualification.testRules = rules;
    }

    @AfterAll
    static void restore() {
        Qualification.testRules = null;
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theCupOpensIn1969IsSuspendedFrom1971AndStopsAfterTheFirstLegOfTheFinalIn1970() {
        DataRecord c = data.get(GameData.COMPETITION, CUP);
        assertNotNull(c);
        assertEquals("CUP", c.str("type"));
        assertEquals(Integer.valueOf(1969), c.integer("openFrom"));
        assertEquals(Integer.valueOf(1971), c.integer("suspendedFrom"));
        assertEquals(1, c.raw("abandoned").size);
        assertEquals(1970, c.raw("abandoned").child.getInt("season"));
        assertEquals("final-first-leg", c.raw("abandoned").child.getString("after"));
    }

    @Test
    void thirtyTwoClubsEnterIn1969And1970ByTheClosedRecordAndNoOtherYearHasOne() {
        assertEquals(Integer.valueOf(32), Qualification.at(CUP, 1969).count());
        assertTrue(Qualification.at(CUP, 1969).closed());
        assertEquals(Integer.valueOf(32), Qualification.at(CUP, 1970).count());
        assertTrue(Qualification.at(CUP, 1970).closed());
        assertNull(Qualification.at(CUP, 1968), "no record for 1968");
        assertNull(Qualification.at(CUP, 1971), "no record for 1971");
    }

    @Test
    void everyRoundIsTwoLeggedOnAggregateWithPenaltiesAndNoAwayGoals() {
        DataRecord c = data.get(GameData.COMPETITION, CUP);
        for (int year : new int[] { 1969, 1970 }) {
            for (String round : new String[] { "1", "3", "SF", "F" }) {
                TieRules t = TieRules.fromBlocks(c.raw("ties"), year, round);
                assertNotNull(t, year + " " + round);
                assertEquals(2, t.legs());
                assertEquals(Integer.MAX_VALUE, t.awayGoalsFrom(), "no away-goals rule");
                String steps = t.steps().toString();
                assertTrue(steps.contains("PENALT"), "a level aggregate goes to penalties: " + steps);
                assertTrue(!steps.contains("REPLAY"), "no replay: " + steps);
            }
        }
    }
}

package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * NAT-01 (NATIONAL_SIDES §6-7): the shipped {@code internationals/} files load through the GameData specs, the loader
 * answers by country and date, {@code home_championship.json} is still read, and a malformed file is refused with
 * validate.py's messages.
 */
@Tag("slow") // D111: 10 s, over the 2 s of a per-merge test
class NationalDataTests {

    private static final GameData.Source BASE = new GameData.ClasspathSource("gamedata");

    private static GameData shipped;

    /** One load of the shipped pack for the read-only tests (a full load is ~1.5 s). */
    private static synchronized GameData shipped() {
        if (shipped == null) {
            shipped = shippedWith(Map.of());
        }
        return shipped;
    }

    /** The shipped pack with some core files replaced (path under gamedata/ to text). */
    private static GameData shippedWith(Map<String, String> replaced) {
        return GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                return replaced.containsKey(path) ? replaced.get(path) : BASE.read(path);
            }

            @Override
            public List<String> listJson(String folder) {
                return BASE.listJson(folder);
            }

            @Override
            public List<String> listFolders() {
                return BASE.listFolders();
            }
        });
    }

    @Test
    void theShippedFilesLoadCleanly() {
        GameData data = shipped();
        assertEquals("", data.getReport().errorsText());
        NationalData n = NationalData.of(data);
        assertEquals(36, n.competitions().size());
        assertEquals(16, n.competition("world-cup-1966").sides());
        assertEquals(4, n.competition("world-cup-1966").groups());
        assertEquals(8, n.competition("european-nations-cup-1968").groups());
        assertEquals(46, n.sides().size()); // NAT66C-01b: + 13 sides of the 1966 qualifying; NAT-FMT-COPA: + Bolivia, Colombia, Ecuador, Paraguay, Venezuela; NAT-11c: + 8 1970 finalists; H-14a (bb9040f1f): + the 13 other 1966 World Cup finalists; NAT-D-ROI: + the Republic of Ireland
        assertEquals(1, n.side("england").tier());
        assertEquals(3, n.side("uruguay").tier());
        assertEquals(3, n.side("brazil").tier());
        assertNull(n.side("iceland")); // did not enter in 1966: no side yet
    }

    @Test
    void homeChampionshipIsStillRead() {
        GameData data = shipped();
        List<DataRecord> fixtures = data.records("international_match", null);
        assertEquals(146, fixtures.size()); // less the 3 of Ireland v Spain 1965 (Group 9's file); less the 4 of Argentina's 1965 qualifying group (its own file, NAT66C-01b); 18 England and Scotland 1965-66 (NATREV-02; their Group 8 is a tournament file) + 24 Home Championship + 63 Argentina + 38 Republic of Ireland 1965-72 + 10 Sudamericano 1967 (NAT-D-BR-URU)
        assertEquals("hc-1889-02-23-england-v-wales", fixtures.get(0).str("id"));
    }

    @Test
    void selectionFollowsTheDate() {
        NationalData n = NationalData.of(shipped());
        assertEquals("committee", n.selection("england", LocalDate.of(1889, 3, 2)).mode());
        assertEquals("committee-manager", n.selection("england", LocalDate.of(1950, 6, 1)).mode());
        NationalData.Selection ramsey = n.selection("england", LocalDate.of(1966, 7, 23));
        assertEquals("manager", ramsey.mode());
        assertTrue(ramsey.clubMustRelease());
        assertFalse(n.selection("scotland", LocalDate.of(1890, 1, 1)).picksAbroad());
        assertEquals("selection-scotland-1954", n.selection("scotland", LocalDate.of(1954, 1, 1)).id());
        assertNull(n.selection("england", LocalDate.of(1880, 1, 1)), "before the first row");
        assertNull(n.selection("el-salvador", LocalDate.of(1966, 1, 1)), "no row: the caller's default");
    }

    @Test
    void theOptionalMatchFieldsAreAccepted() {
        String match = "[{\"id\": \"wc-1966-qf-england-v-argentina\", \"date\": \"1966-07-23\", \"home\": \"england\","
                + " \"away\": \"argentina\", \"venue\": \"Wembley\", \"competition\": \"world-cup-1966\","
                + " \"kickOff\": \"15:00\", \"stage\": \"quarter-final\", \"group\": \"\", \"assemble\": 21,"
                + " \"release\": 2, \"neutral\": false, \"score\": \"1-0\", \"confidence\": \"placeholder\","
                + " \"sources\": []}]";
        GameData data = shippedWith(Map.of("core/internationals/home_championship.json", match));
        assertEquals("", data.getReport().errorsText());
        DataRecord r = data.records("international_match", null).get(0);
        assertEquals(21, r.integer("assemble"));
        assertEquals("1-0", r.str("score"));
        assertFalse(r.bool("neutral", true));
    }

    @Test
    void malformedFilesAreRefused() {
        String comps = "[{\"id\": \"x\", \"name\": \"X\", \"kind\": \"league\", \"from\": 1966, \"until\": 1950,"
                + " \"sides\": 1, \"groups\": 0, \"confidence\": \"placeholder\", \"sources\": []}]";
        String sel = "[{\"id\": \"s\", \"country\": \"england\", \"from\": \"1950-01-01\", \"until\": \"1949-01-01\","
                + " \"mode\": \"dictator\", \"clubMustRelease\": false, \"leagueStops\": false, \"picksAbroad\": true,"
                + " \"confidence\": \"high\", \"sources\": []}]";
        String sides = "[{\"id\": \"side-x\", \"country\": \"england\", \"tier\": 9, \"strength\": 2,"
                + " \"confidence\": \"placeholder\", \"sources\": []}]";
        String errors = shippedWith(Map.of("core/internationals/competitions.json", comps,
                "core/internationals/selection.json", sel, "core/internationals/sides.json", sides))
                .getReport().errorsText();
        assertTrue(errors.contains("must be one of round-robin, tournament, knockout"), errors);
        assertTrue(errors.contains("two sides or more"), errors);
        assertTrue(errors.contains("one group or more"), errors);
        assertTrue(errors.contains("`until` is before `from`"), errors);
        assertTrue(errors.contains("must be one of committee, committee-manager, manager, technical-commission"), errors);
        assertTrue(errors.contains("`until` is not after `from`"), errors);
        assertTrue(errors.contains("no source"), errors);
        assertTrue(errors.contains("must be 1 to 4"), errors);
        assertTrue(errors.contains("must be from 0 to 1"), errors);
    }
}

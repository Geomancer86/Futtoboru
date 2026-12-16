package com.rndmodgames.futtoboru.engine.grounds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.engine.random.RandomSource;

/**
 * GRD-01 (D61 F4): a ground through time. The schema loads (optional fields), the capacity of the save's season comes
 * from the history with the single capacity as the fallback, moved/closed reads, and a ground without history is
 * exactly what it was (the seeded results cannot move).
 */
@Tag("slow") // D111: 41 s, over the 2 s of a per-merge test
class GroundHistoryTests extends BaseTest {

    private static final String DEEPDALE = "\"id\": \"deepdale\",";
    private static final String OVAL = "\"id\": \"kennington-oval\",";

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    /** The shipped pack with core/grounds.json changed by {@code edit}. */
    private static GameData shippedWithGrounds(java.util.function.UnaryOperator<String> edit) {
        GameData.Source base = new GameData.ClasspathSource("gamedata");
        return GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                String text = base.read(path);
                return text != null && path.equals("core/grounds.json") ? edit.apply(text) : text;
            }

            @Override
            public List<String> listJson(String folder) {
                return base.listJson(folder);
            }

            @Override
            public List<String> listFolders() {
                return base.listFolders();
            }
        });
    }

    private static String history(String steps) {
        return DEEPDALE + " \"capacityHistory\": [" + steps + "],";
    }

    private static final String TWO_STEPS =
            "{\"from\": 1890, \"capacity\": 15000, \"confidence\": \"placeholder\"},"
                    + "{\"from\": 1895, \"capacity\": 20000, \"confidence\": \"placeholder\"}";

    private static String errors(GameData d) {
        return d.getReport().errorsText();
    }

    @Test
    void aGroundWithoutHistoryReadsAsBeforeForEverySeason() {
        GameData shipped = GameData.loadDefault();
        assertEquals("", errors(shipped));
        int without = 0;
        for (DataRecord g : shipped.all(GameData.GROUND)) {
            GroundHistory h = GroundHistory.of(g);
            if (!h.isEmpty()) {
                continue; // a ground with researched history is read by the tests below; this one is the no-history rule
            }
            without++;
            assertNull(h.closure());
            assertFalse(h.closedBy(2100));
            for (int year = 1870; year <= 1930; year += 3) {
                assertEquals(g.integer("capacity"), GroundHistory.capacityFor(g, year), g.id() + " " + year);
            }
        }
        assertTrue(without > 0, "the shipped pack still holds grounds without history");
    }

    @Test
    void theLoadedDatabaseHoldsTheRecordsCapacityWhenThereIsNoHistory() {
        GameData shipped = GameData.loadDefault();
        DatabaseLoader.load(shipped, RandomSource.seeded(1888));
        DatabaseLoader db = DatabaseLoader.getInstance();
        for (Club club : db.getClubs()) {
            if (club.getStadium() != null && club.getStadium().getDataId() != null) {
                assertEquals(shipped.get(GameData.GROUND, club.getStadium().getDataId()).integer("capacity"),
                        club.getStadium().getCapacity(), club.getDataId());
            }
        }
        assertEquals(shipped.get(GameData.GROUND, "kennington-oval").integer("capacity"),
                db.getGroundByDataId("kennington-oval").getCapacity());
    }

    @Test
    void capacityForASeasonTakesTheLatestStepAndFallsBackToTheSingleValue() {
        GameData data = shippedWithGrounds(t -> t.replace(DEEPDALE, history(TWO_STEPS)));
        assertEquals("", errors(data));
        DataRecord g = data.get(GameData.GROUND, "deepdale");
        assertEquals(2, GroundHistory.of(g).steps().size());
        assertEquals(Integer.valueOf(10000), GroundHistory.capacityFor(g, 1888)); // before the first step: the record's
        assertEquals(Integer.valueOf(10000), GroundHistory.capacityFor(g, 1889));
        assertEquals(Integer.valueOf(15000), GroundHistory.capacityFor(g, 1890));
        assertEquals(Integer.valueOf(15000), GroundHistory.capacityFor(g, 1894));
        assertEquals(Integer.valueOf(20000), GroundHistory.capacityFor(g, 1895));
        assertEquals(Integer.valueOf(20000), GroundHistory.capacityFor(g, 1950));
        assertNull(GroundHistory.of(g).capacityFor(1888, null), "no step and no single value: no capacity");
    }

    @Test
    void theSavesStartSeasonDecidesTheCapacityInTheLoadedDatabase() {
        // the start season is 1888-89: a step from 1888 is the capacity of a new game, for a club ground and a neutral one
        GameData data = shippedWithGrounds(t -> t
                .replace(DEEPDALE, history("{\"from\": 1888, \"capacity\": 12345, \"confidence\": \"placeholder\"}"))
                .replace(OVAL, OVAL + " \"capacityHistory\": [{\"from\": 1880, \"capacity\": 777,"
                        + " \"confidence\": \"placeholder\"}],"));
        assertEquals("", errors(data));
        DatabaseLoader.load(data, RandomSource.seeded(1888));
        DatabaseLoader db = DatabaseLoader.getInstance();
        assertEquals(Integer.valueOf(12345), db.getClubByDataId("preston-north-end").getStadium().getCapacity());
        assertEquals(Integer.valueOf(777), db.getGroundByDataId("kennington-oval").getCapacity());

        // a step after the start season leaves the start capacity alone
        GameData later = shippedWithGrounds(t -> t.replace(DEEPDALE, history(TWO_STEPS)));
        DatabaseLoader.load(later, RandomSource.seeded(1888));
        assertEquals(Integer.valueOf(10000),
                DatabaseLoader.getInstance().getClubByDataId("preston-north-end").getStadium().getCapacity());
    }

    @Test
    void worksRecordGateAndClosureAreRead() {
        GameData data = shippedWithGrounds(t -> t.replace(DEEPDALE, DEEPDALE
                + " \"works\": [{\"date\": \"1892-05\", \"kind\": \"stand\", \"name\": \"Town End\", \"places\": 4000,"
                + " \"confidence\": \"placeholder\"}, {\"date\": \"1899\", \"confidence\": \"placeholder\"}],"
                + " \"recordGate\": {\"date\": \"1888-10-06\", \"attendance\": 14000, \"sources\": [\"https://example.org/a\"],"
                + " \"confidence\": \"low\"},"
                + " \"closed\": {\"date\": \"1920-05-01\", \"successor\": \"kennington-oval\","
                + " \"confidence\": \"placeholder\"},"));
        assertEquals("", errors(data));
        GroundHistory h = GroundHistory.of(data.get(GameData.GROUND, "deepdale"));
        assertFalse(h.isEmpty());
        assertEquals(2, h.works().size());
        assertEquals("Town End", h.works().get(0).name());
        assertEquals(4000, h.works().get(0).places());
        assertEquals(0, h.works().get(1).places());
        assertEquals(14000, h.recordGate().attendance());
        assertEquals("1888-10-06", h.recordGate().date());
        assertNotNull(h.closure());
        assertEquals("kennington-oval", h.closure().successor());
        assertFalse(h.closedBy(1919));
        assertTrue(h.closedBy(1920));

        // H03-DATA: a record gate is no fact before its day (shared records: a 1952 crowd in an 1893 career)
        assertNull(h.recordGateBy(java.time.LocalDate.of(1888, 10, 5)));
        assertEquals(14000, h.recordGateBy(java.time.LocalDate.of(1888, 10, 6)).attendance());
        assertNotNull(h.recordGateBy(null));
        GroundHistory yearOnly = GroundHistory.of(shippedWithGrounds(t -> t.replace(DEEPDALE, DEEPDALE
                + " \"recordGate\": {\"date\": \"1930\", \"attendance\": 68386, \"confidence\": \"placeholder\"},"))
                .get(GameData.GROUND, "deepdale"));
        assertNull(yearOnly.recordGateBy(java.time.LocalDate.of(1929, 12, 31)));
        assertNotNull(yearOnly.recordGateBy(java.time.LocalDate.of(1930, 1, 1)));
    }

    @Test
    void theValidatorRejectsBadHistory() {
        // seasons out of order, a capacity of 0, no source and not a placeholder
        String bad = errors(shippedWithGrounds(t -> t.replace(DEEPDALE, history(
                "{\"from\": 1895, \"capacity\": 20000, \"confidence\": \"placeholder\"},"
                        + "{\"from\": 1890, \"capacity\": 0, \"confidence\": \"high\"}"))));
        assertTrue(bad.contains("is not after the entry before"), bad);
        assertTrue(bad.contains("must be more than 0"), bad);
        assertTrue(bad.contains("needs a source, or confidence `placeholder`"), bad);

        // works out of order, before the ground opened (1875), a closure before the works; the successor must exist
        String dates = errors(shippedWithGrounds(t -> t.replace(DEEPDALE, DEEPDALE
                + " \"works\": [{\"date\": \"1899\", \"confidence\": \"placeholder\"},"
                + " {\"date\": \"1892-05\", \"confidence\": \"placeholder\"}, {\"date\": \"1870\","
                + " \"confidence\": \"placeholder\"}],"
                + " \"closed\": {\"date\": \"1890\", \"successor\": \"kennington-oval\", \"confidence\": \"placeholder\"},")));
        assertTrue(dates.contains("is before the work before it"), dates);
        assertTrue(dates.contains("is before the ground opened (1875)"), dates);
        assertTrue(dates.contains("is before the works or record gate"), dates);

        String missing = errors(shippedWithGrounds(t -> t.replace(DEEPDALE, DEEPDALE
                + " \"closed\": {\"date\": \"1940\", \"successor\": \"no-such-ground\", \"confidence\": \"placeholder\"},")));
        assertTrue(missing.contains("unknown ground `no-such-ground`"), missing);

        String self = errors(shippedWithGrounds(t -> t.replace(DEEPDALE, DEEPDALE
                + " \"closed\": {\"date\": \"1940\", \"successor\": \"deepdale\", \"confidence\": \"placeholder\"},")));
        assertTrue(self.contains("can't succeed itself"), self);

        String typo = errors(shippedWithGrounds(t -> t.replace(DEEPDALE, DEEPDALE
                + " \"recordGate\": {\"date\": \"1888\", \"attendence\": 5, \"confidence\": \"placeholder\"},")));
        assertTrue(typo.contains("unknown field `attendence`"), typo);
    }
}

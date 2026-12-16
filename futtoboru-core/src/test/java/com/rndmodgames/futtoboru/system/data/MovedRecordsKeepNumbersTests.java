package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * PACK-89 (producer): the 72 records (11 clubs, 10 grounds, 51 men) moved from the season packs into core keep the
 * runtime number their pack registered (core ids.json {@code moved}; the pack's entry stays, append-only). A save
 * made before PACK-89 stored those numbers, so an 1889-90 career still resolves them to the same clubs, grounds and
 * men: with every pack loaded, core-only, and in the 1889-90 start world.
 */
@Tag("slow") // D111: 13 s, over the 2 s of a per-merge test
class MovedRecordsKeepNumbersTests extends BaseTest {

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static JsonValue moved() {
        JsonValue ids = new JsonReader().parse(GameData.class.getClassLoader()
                .getResourceAsStream("gamedata/core/ids.json"));
        return ids.get("moved");
    }

    private static long packNumber(String pack, String kind, String id) {
        JsonValue ids = new JsonReader().parse(GameData.class.getClassLoader()
                .getResourceAsStream("gamedata/" + pack + "/ids.json"));
        return ids.get("ids").get(kind).getLong(id);
    }

    @Test
    void everyMovedRecordKeepsItsPackNumberWithEveryPackAndCoreOnly() {
        GameData all = GameData.loadDefault();
        GameData core = GameData.load(SeasonPackFixture.coreOnly());
        assertEquals("", all.getReport().errorsText());
        assertFalse(core.getReport().errorsText().contains("moved"), core.getReport().errorsText());
        int n = 0;
        for (JsonValue kind = moved().child; kind != null; kind = kind.next) {
            for (JsonValue e = kind.child; e != null; e = e.next) {
                long number = e.getLong("number");
                assertEquals(packNumber(e.getString("from"), kind.name, e.name), number,
                        kind.name + " " + e.name + ": the pack's entry stays");
                DataRecord a = all.get(kind.name, e.name);
                DataRecord c = core.get(kind.name, e.name);
                assertNotNull(a, e.name);
                assertNotNull(c, e.name);
                assertEquals("core", a.pack, e.name + " lives in core");
                assertEquals(number, a.runtimeId(), e.name + " with every pack");
                assertEquals(number, c.runtimeId(), e.name + " core-only");
                n++;
            }
        }
        assertEquals(73, n, "11 clubs, 10 grounds and 51 men moved into core (13 men PACK-90 numbered in season-1890-91);"
                + " C2-03: the Second Division competition");
    }

    @Test
    void anEighteenEightyNineCareerResolvesTheMovedClubsToTheirOldNumbers() {
        GameData data = GameData.loadDefault();
        data.useStartSeason("1889-90");
        DatabaseLoader.load(data, RandomSource.seeded(1889L));
        DatabaseLoader db = DatabaseLoader.getInstance();
        Map<String, Long> before = Map.of("hibernian", packNumber("season-1889-90", "club", "hibernian"),
                "queens-park", packNumber("season-1889-90", "club", "queens-park"),
                "leith-athletic", packNumber("season-1889-90", "club", "leith-athletic"));
        for (Map.Entry<String, Long> e : before.entrySet()) {
            Club club = db.getClubByDataId(e.getKey());
            assertNotNull(club, e.getKey() + " is in the 1889-90 database");
            assertEquals(e.getValue(), club.getId(), e.getKey() + ": a pre-PACK-89 save's id still finds it");
            assertTrue(db.getClubById(club.getId()) == club, e.getKey());
        }
    }
}

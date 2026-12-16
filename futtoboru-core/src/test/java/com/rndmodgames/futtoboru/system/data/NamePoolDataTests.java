package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonValue;

/**
 * RG-1a (D75, REGENS.md §6.1): {@code core/names/<country>.json} (tools/data/build_name_pools.py) loads through the
 * GameData spec {@code name_pool}, and a malformed pool is refused with validate.py's messages.
 */
@Tag("slow") // D111: 17 s, over the 2 s of a per-merge test
class NamePoolDataTests {

    private static final String GOOD = "[{\"country\": \"scotland\", \"generatedBy\": \"t\", \"barRule\": \"r\","
            + " \"decades\": [{\"decade\": 1860, \"origin\": \"packs\", \"people\": 2,"
            + " \"firstNames\": {\"John\": 2}, \"lastNames\": {\"Smith\": 1, \"Brown\": 1}}],"
            + " \"barred\": [\"John Smith\"]}]";

    /** The shipped packs with one names file replaced. */
    private static GameData shippedWith(String path, String text) {
        GameData.Source base = new GameData.ClasspathSource("gamedata");
        return GameData.load(new GameData.Source() {
            @Override
            public String read(String p) {
                return p.equals(path) ? text : base.read(p);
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

    @Test
    void shippedPoolsLoadForArgentinaAndScotland() {
        GameData data = GameData.load(new GameData.ClasspathSource("gamedata"));
        assertFalse(data.getReport().hasErrors(), data.getReport().errorsText());
        Map<String, DataRecord> byCountry = new HashMap<>();
        for (DataRecord r : data.records("name_pool", null)) {
            byCountry.put(r.ref("country"), r);
        }
        for (String c : new String[] { "argentina", "scotland", "england" }) {
            DataRecord r = byCountry.get(c);
            assertTrue(r != null, c + " has a name pool");
            JsonValue decades = r.raw("decades");
            assertTrue(decades.size > 0, c);
            assertTrue(decades.child.get("firstNames").child.asInt() >= 1, c);
            assertFalse(r.strs("barred").isEmpty(), c);
        }
    }

    @Test
    void goodPoolLoads() {
        GameData data = shippedWith("core/names/scotland.json", GOOD);
        assertFalse(data.getReport().hasErrors(), data.getReport().errorsText());
    }

    @Test
    void badPoolsAreRefused() {
        String zero = GOOD.replace("\"John\": 2", "\"John\": 0");
        assertTrue(shippedWith("core/names/scotland.json", zero).getReport().errorsText()
                .contains("expected a whole number >= 1"));
        String origin = GOOD.replace("\"packs\"", "\"guess\"");
        assertTrue(shippedWith("core/names/scotland.json", origin).getReport().errorsText()
                .contains("one of [packs, packs+staging, staging]"));
        String wrongFile = GOOD.replace("\"scotland\"", "\"england\"");
        String errors = shippedWith("core/names/scotland.json", wrongFile).getReport().errorsText();
        assertTrue(errors.contains("expected one record whose country is `scotland`"), errors);
        assertEquals(1, errors.split("whose country").length - 1);
    }
}

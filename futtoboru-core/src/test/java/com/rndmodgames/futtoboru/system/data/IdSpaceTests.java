package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/** ID-SPACE: the ids.json number bands (core, country, mod, pack) the loader checks. */
class IdSpaceTests {

    @Test
    void bandsCoverTheRegistryWithoutGaps() {
        assertEquals("core", IdAllocator.bandOf(1, 89_999));
        assertEquals("country", IdAllocator.bandOf(90_000, 99_999));
        assertEquals("mod", IdAllocator.bandOf(100_000, 109_999));
        assertEquals("pack", IdAllocator.bandOf(810_000, 819_999));
        assertNull(IdAllocator.bandOf(1, 99_999), "crosses core and country");
        assertNull(IdAllocator.bandOf(190_000, 209_999), "crosses mod and pack");
        assertNull(IdAllocator.bandOf(890_000, 900_000), "past the registry");
    }

    @Test
    void theCoreBandIsCoresAlone() {
        assertNull(IdAllocator.bandProblem("core", 1, 89_999));
        assertNotNull(IdAllocator.bandProblem("someone.mod", 50_000, 59_999));
        assertNotNull(IdAllocator.bandProblem("core", 200_000, 209_999));
        assertNull(IdAllocator.bandProblem("someone.mod", 100_000, 199_999), "an old 100 000 mod block still loads");
    }

    @Test
    void everyShippedPackRangeFitsOneBand() throws IOException {
        String index = read("/gamedata/index.txt");
        int packs = 0;
        for (String line : index.split("\\R")) {
            String pack = line.trim();
            if (pack.isEmpty() || pack.startsWith("#")) {
                continue;
            }
            JsonValue range = new JsonReader().parse(read("/gamedata/" + pack + "/ids.json")).get("range");
            for (long[] r : GameData.parseRanges(range)) {
                assertNull(IdAllocator.bandProblem(pack, r[0], r[1]), pack);
                if (!pack.equals("core")) {
                    assertEquals(10_000, r[1] - r[0] + 1, pack + ": blocks of 10 000");
                }
            }
            packs++;
        }
        assertEquals(true, packs >= 9, "core and the start packs");
    }

    @Test
    void aRangeIsOnePairOrAListOfPairs() {
        JsonReader json = new JsonReader();
        List<long[]> one = GameData.parseRanges(json.parse("[860000, 869999]"));
        assertEquals(1, one.size(), "the old single range is a one-item list");
        assertEquals(869_999L, one.get(0)[1]);
        List<long[]> two = GameData.parseRanges(json.parse("[[860000, 869999], [730000, 739999]]"));
        assertEquals(2, two.size());
        assertEquals(730_000L, two.get(1)[0]);
        assertNull(GameData.parseRanges(json.parse("[[860000, 869999], [5]]")));
        assertNull(GameData.parseRanges(json.parse("[]")));
        assertNull(GameData.parseRanges(json.parse("[869999, 860000]")));
    }

    private static String read(String path) throws IOException {
        try (InputStream in = IdSpaceTests.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}

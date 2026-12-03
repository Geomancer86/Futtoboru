package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class SaveSizeProbeTests {

    @Test
    void sectionsAreListedBiggestFirstFromGameFieldsAndTableRows() {
        String text = "{\"game\":{\"a\":\"xxxxxxxxxx\",\"b\":1},\"players\":[{\"id\":1,\"history\":[1,2,3,4,5,6]},"
                + "{\"id\":2,\"history\":[1,2,3,4,5,6]}],\"clubs\":[]}";
        List<Map.Entry<String, Long>> top = SaveSizeProbe.sections(text);
        assertEquals("players.history", top.get(0).getKey());
        assertTrue(top.stream().anyMatch(e -> e.getKey().equals("game.a")));
        assertTrue(top.get(0).getValue() >= top.get(1).getValue());
    }

    @Test
    void theTopListIsCut() {
        Map<String, Long> m = new java.util.TreeMap<>();
        for (int i = 0; i < 30; i++) {
            m.put("k" + i, (long) i);
        }
        List<Map.Entry<String, Long>> top = SaveSizeProbe.top(m, 10);
        assertEquals(10, top.size());
        assertEquals("k29", top.get(0).getKey());
    }

    @Test
    void gzipIsSmallerThanRepetitiveText() {
        String text = "abcdefgh".repeat(1000);
        assertTrue(SaveSizeProbe.gzip(text) < text.length());
    }
}

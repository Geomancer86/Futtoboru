package com.rndmodgames.futtoboru;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/** NATARG: a byte-order mark glues itself to a fragment's first key and the key reads as missing (nat21_ko_through leaked raw) */
class FragmentBomTest {

    @Test
    void noLanguageFragmentStartsWithAByteOrderMark() throws Exception {
        Path root = Path.of("src", "main", "resources", "mods", "language");
        try (Stream<Path> walk = Files.walk(root)) {
            List<Path> bad = walk.filter(p -> p.toString().endsWith(".properties")).filter(p -> {
                try {
                    byte[] b = Files.readAllBytes(p);
                    return b.length >= 3 && (b[0] & 0xFF) == 0xEF && (b[1] & 0xFF) == 0xBB && (b[2] & 0xFF) == 0xBF;
                } catch (java.io.IOException e) {
                    return false;
                }
            }).toList();
            assertTrue(bad.isEmpty(), "BOM in " + bad);
        }
    }
}

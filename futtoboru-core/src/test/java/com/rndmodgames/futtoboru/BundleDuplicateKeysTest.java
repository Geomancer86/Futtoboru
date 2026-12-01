package com.rndmodgames.futtoboru;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

/** A key defined twice in a language bundle hides one of the two values: every key once per bundle. */
class BundleDuplicateKeysTest {

    private static final Path BUNDLES = Paths.get("src/main/resources/mods/language");

    @Test
    void everyKeyAppearsOncePerBundle() throws IOException {
        List<String> duplicates = new ArrayList<>();
        try (DirectoryStream<Path> files = Files.newDirectoryStream(BUNDLES, "BaseBundle_*.properties")) {
            for (Path file : files) {
                Set<String> seen = new HashSet<>();
                for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                    String trimmed = line.trim();
                    int eq = trimmed.indexOf('=');
                    if (trimmed.isEmpty() || trimmed.startsWith("#") || eq <= 0) {
                        continue;
                    }
                    String key = trimmed.substring(0, eq).trim();
                    if (!seen.add(key)) {
                        duplicates.add(file.getFileName() + ": " + key);
                    }
                }
            }
        }
        assertTrue(duplicates.isEmpty(), "duplicate bundle keys: " + duplicates);
    }
}

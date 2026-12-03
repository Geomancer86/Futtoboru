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
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.rndmodgames.localization.BundleFragments;

/**
 * A key defined twice in a language bundle hides one of the two values: every key once per bundle. BUNDLE-FRAG: the
 * fragments ({@code fragments/<lang>/*.properties}) count too: a key once per fragment, never in two fragments of one
 * language, never in a fragment and its base bundle.
 */
class BundleDuplicateKeysTest {

    private static final Path BUNDLES = Paths.get("src/main/resources/mods/language");
    private static final Path FRAGMENTS = BUNDLES.resolve("fragments");

    /** The base bundles, then every fragment file. */
    private static List<Path> bundleFiles() throws IOException {
        List<Path> out = new ArrayList<>();
        try (DirectoryStream<Path> files = Files.newDirectoryStream(BUNDLES, "BaseBundle_*.properties")) {
            files.forEach(out::add);
        }
        if (Files.isDirectory(FRAGMENTS)) {
            try (Stream<Path> files = Files.walk(FRAGMENTS)) {
                files.filter(f -> f.toString().endsWith(".properties")).sorted().forEach(out::add);
            }
        }
        return out;
    }

    @Test
    void noKeyInAFragmentAndItsBaseOrInTwoFragments() {
        List<String> problems = new ArrayList<>();
        for (String id : BundleFragments.BUILT_IN) {
            BundleFragments.bundle(getClass().getClassLoader(), BundleFragments.ROOT, BundleFragments.BASE, id,
                    problems);
        }
        assertTrue(problems.isEmpty(), "language fragment problems: " + problems);
    }

    /** A fragment folder is a built-in language id and holds only {@code .properties} files (lane id names). */
    @Test
    void fragmentFoldersAreBuiltInLanguages() throws IOException {
        if (!Files.isDirectory(FRAGMENTS)) {
            return;
        }
        List<String> problems = new ArrayList<>();
        try (Stream<Path> entries = Files.list(FRAGMENTS)) {
            for (Path entry : entries.toList()) {
                String name = entry.getFileName().toString();
                if (Files.isDirectory(entry) && !BundleFragments.BUILT_IN.contains(name)) {
                    problems.add(name + ": not a built-in language id " + BundleFragments.BUILT_IN);
                }
            }
        }
        assertTrue(problems.isEmpty(), "fragment folders: " + problems);
    }

    @Test
    void everyKeyAppearsOncePerBundle() throws IOException {
        List<String> duplicates = new ArrayList<>();
        for (Path file : bundleFiles()) {
            Set<String> seen = new HashSet<>();
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String trimmed = line.trim();
                int eq = trimmed.indexOf('=');
                if (trimmed.isEmpty() || trimmed.startsWith("#") || eq <= 0) {
                    continue;
                }
                String key = trimmed.substring(0, eq).trim();
                if (!seen.add(key)) {
                    duplicates.add(BUNDLES.relativize(file) + ": " + key);
                }
            }
        }
        assertTrue(duplicates.isEmpty(), "duplicate bundle keys: " + duplicates);
    }

    /** Every bundle is UTF-8 (a Latin-1 line shows garbled in game) and carries no leftover merge-conflict marker. */
    @Test
    void everyBundleIsCleanUtf8WithoutConflictMarkers() throws IOException {
        List<String> problems = new ArrayList<>();
        for (Path file : bundleFiles()) {
            byte[] raw = Files.readAllBytes(file);
            try {
                StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(raw));
            } catch (java.nio.charset.CharacterCodingException e) {
                problems.add(BUNDLES.relativize(file) + ": not UTF-8");
                continue;
            }
            int n = 0;
            for (String line : new String(raw, StandardCharsets.UTF_8).split("\\r?\\n")) {
                n++;
                if (line.startsWith("<<<<<<< ") || line.equals("=======") || line.startsWith(">>>>>>> ")) {
                    problems.add(BUNDLES.relativize(file) + ":" + n + ": conflict marker");
                }
            }
        }
        assertTrue(problems.isEmpty(), "bundle problems: " + problems);
    }
}

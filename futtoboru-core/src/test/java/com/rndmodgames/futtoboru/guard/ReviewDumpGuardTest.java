package com.rndmodgames.futtoboru.guard;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * V-DUMP: a test class whose name ends in ReviewTest, DumpTest or ReviewDumpTest is a review dump and must carry
 * {@code @ReviewDump} (tag long + run limit), so it can never slip into the fast tier or run unbounded.
 */
class ReviewDumpGuardTest {

    private static final Path ROOT = Paths.get("src", "test", "java");
    private static final Pattern NAME = Pattern.compile(".*(ReviewTest|DumpTest)\\.java");
    private static final Pattern ANNOTATED = Pattern.compile("(?m)^@ReviewDump\\b");
    private static final Pattern WRONG_TAG = Pattern.compile("(?m)^@Tag\\(\"(slow|season|soak|smoke)\"\\)");

    private static final Pattern WRITES = Pattern.compile("Files\\.write|PrintWriter|FileWriter|FileOutputStream");

    /** CAL-STAMP (D101): a @ReviewDump class that writes output must stamp it with DumpStamp (engine, save, commit, date, settings). */
    @Test
    void everyReviewDumpThatWritesOutputIsStamped() throws IOException {
        List<String> bad = new ArrayList<>();
        try (Stream<Path> s = Files.walk(ROOT)) {
            for (Path p : (Iterable<Path>) s.filter(f -> f.toString().endsWith(".java"))::iterator) {
                if (p.getFileName().toString().equals("ReviewDumpGuardTest.java")) {
                    continue;
                }
                String src = Files.readString(p);
                if (ANNOTATED.matcher(src).find() && WRITES.matcher(src).find() && !src.contains("DumpStamp.")) {
                    bad.add(p + " is a @ReviewDump that writes output without DumpStamp");
                }
            }
        }
        assertTrue(bad.isEmpty(), "Dumps must say what they measured (CAL-STAMP, D101): use DumpStamp.write:\n"
                + String.join("\n", bad));
    }

    @Test
    void everyReviewDumpClassCarriesTheAnnotation() throws IOException {
        List<String> bad = new ArrayList<>();
        int seen = 0;
        try (Stream<Path> s = Files.walk(ROOT)) {
            for (Path p : (Iterable<Path>) s.filter(f -> NAME.matcher(f.getFileName().toString()).matches())::iterator) {
                if (p.getFileName().toString().equals("ReviewDumpGuardTest.java")) {
                    continue;
                }
                seen++;
                String src = Files.readString(p);
                if (!ANNOTATED.matcher(src).find()) {
                    bad.add(p + " lacks @ReviewDump");
                }
                if (WRONG_TAG.matcher(src).find()) {
                    bad.add(p + " carries a slow/soak/smoke tag next to @ReviewDump (dumps are long only)");
                }
            }
        }
        assertTrue(seen > 0, "no review dump classes found: wrong working directory?");
        assertTrue(bad.isEmpty(), "Review dumps must be @ReviewDump (V-DUMP, docs/BUILD.md \"The gate\"):\n"
                + String.join("\n", bad));
    }
}

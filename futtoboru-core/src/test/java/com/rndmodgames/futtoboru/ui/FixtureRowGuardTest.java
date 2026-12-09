package com.rndmodgames.futtoboru.ui;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * QOL-DASH (D31, shared widget + guard): a "Home – Away" line is laid out only by
 * {@code CompetitionUi.fixtureRow}, which centres the middle label. A screen that puts its own dash, score or "v" in a
 * {@code col.score} cell with {@code .center()} brings back the playtest bug (the dash hugging the home name: a sized
 * cell left-aligns a label's text) and fails here.
 */
class FixtureRowGuardTest {

    private static final Path MAIN = Paths.get("src/main/java");
    private static final String PATTERN = "size(\"col.score\")).center()";
    private static final String OWNER = "CompetitionUi.java";

    @Test
    void onlyTheSharedRowCentresAScoreCell() throws IOException {
        assertTrue(Files.isDirectory(MAIN), "run from futtoboru-core");
        List<String> offenders = new ArrayList<>();
        try (Stream<Path> files = Files.walk(MAIN)) {
            for (Path p : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".java"))::iterator) {
                if (p.getFileName().toString().equals(OWNER)) {
                    continue;
                }
                List<String> lines = Files.readAllLines(p, StandardCharsets.UTF_8);
                for (int i = 0; i < lines.size(); i++) {
                    if (lines.get(i).contains(PATTERN)) {
                        offenders.add(MAIN.relativize(p) + ":" + (i + 1));
                    }
                }
            }
        }
        assertTrue(offenders.isEmpty(), "lay fixture lines out with CompetitionUi.fixtureRow: " + offenders);
    }
}

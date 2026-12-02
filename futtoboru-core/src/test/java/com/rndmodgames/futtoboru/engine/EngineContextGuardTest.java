package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.training.TrainingContext;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;

/**
 * RF-02 guard: an engine area moved to an explicit context ({@code TrainingContext} for {@code engine/training}) never
 * goes back to the static lookups {@code getCurrentGame()} and {@code DatabaseLoader.getInstance()}. A lane that moves
 * the next area adds its package to {@link #CLEAN} (docs/CODE_GUIDE.md "Engine context").
 */
class EngineContextGuardTest {

    private static final Path ENGINE = Paths.get("src", "main", "java", "com", "rndmodgames", "futtoboru", "engine");

    /** Engine packages (relative to {@code engine/}) that take their context instead of looking it up. */
    static final List<String> CLEAN = List.of("training");

    private static final Pattern STATIC_LOOKUP = Pattern.compile(
            "\\bgetCurrentGame\\s*\\(|\\bDatabaseLoader\\s*\\.\\s*getInstance\\s*\\(");

    @Test
    void cleanPackagesHaveNoStaticLookups() throws IOException {
        List<String> found = new ArrayList<>();
        for (String pkg : CLEAN) {
            Path dir = ENGINE.resolve(pkg);
            assertTrue(Files.isDirectory(dir), "no engine package " + dir);
            try (Stream<Path> files = Files.walk(dir)) {
                for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                    List<String> lines = Files.readAllLines(f, StandardCharsets.UTF_8);
                    for (int i = 0; i < lines.size(); i++) {
                        String code = lines.get(i).replaceAll("//.*$", "");
                        if (STATIC_LOOKUP.matcher(code).find()) {
                            found.add(ENGINE.relativize(f) + ":" + (i + 1) + ": " + lines.get(i).trim());
                        }
                    }
                }
            }
        }
        assertTrue(found.isEmpty(), "static lookups in context-passing engine code (take them from the context): "
                + found);
    }

    @Test
    void theContextGivesTheRulesOfItsDatabase() {
        assertSame(TrainingRules.DEFAULTS, TrainingRules.of(null), "no database: the code defaults");
        assertSame(TrainingRules.DEFAULTS, new TrainingContext(null, null, null, null).rules());
    }
}

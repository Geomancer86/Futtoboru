package com.rndmodgames.futtoboru;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.rndmodgames.futtoboru.system.SaveGame;

/** TEST-LEAK-HEAP: a finished test class keeps no game world alive. */
class FreshDatabaseExtensionTests {

    static class Holder {
        static SaveGame game = new SaveGame();
        static String note = "kept";
    }

    @Test
    void aFinishedClassLetsGoOfItsWorldOnly() {
        FreshDatabaseExtension.dropWorlds(Holder.class);
        assertNull(Holder.game, "the world is dropped");
        assertEquals("kept", Holder.note, "other fields stay");
    }

    @Test
    void aFinishedClassLeavesNoHeadlessGameRunning() {
        new HeadlessApplication(new ApplicationAdapter() { });
        assertTrue(headlessThreads() > 0, "the game's loop runs");
        FreshDatabaseExtension.stopHeadlessGames();
        assertEquals(0, headlessThreads(), "no loop is left");
    }

    private static long headlessThreads() {
        return Thread.getAllStackTraces().keySet().stream()
                .filter(t -> t.getClass().getName().startsWith(HeadlessApplication.class.getName())).count();
    }

    @Test
    void noTestHoldsAWorldInAFinalStaticField() throws IOException {
        Pattern held = Pattern.compile("static final (GameData|SaveGame|DatabaseLoader) \\w+\\s*=");
        Path root = Paths.get("src/test/java");
        assertFalse(Files.notExists(root), "run from futtoboru-core");
        try (Stream<Path> files = Files.walk(root)) {
            List<String> bad = files.filter(p -> p.toString().endsWith(".java")).filter(p -> {
                try {
                    return held.matcher(Files.readString(p)).find();
                } catch (IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            }).map(p -> p.getFileName().toString()).collect(Collectors.toList());
            assertEquals(List.of(), bad, "a final static world cannot be dropped: remove 'final'");
        }
    }

    /** A cache keeps {@code GameData.keyOf(data)}; the data itself would stay alive after every new game or load. */
    @Test
    void noGameCodeKeepsTheGameDataInAStaticField() throws IOException {
        Pattern held = Pattern.compile("static (final |volatile )*([\\w.]+\\.)?GameData \\w+\\s*[;=]");
        try (Stream<Path> files = Files.walk(Paths.get("src/main/java"))) {
            List<String> bad = files.filter(p -> p.toString().endsWith(".java")).filter(p -> {
                try {
                    return held.matcher(Files.readString(p)).find();
                } catch (IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            }).map(p -> p.getFileName().toString()).collect(Collectors.toList());
            assertEquals(List.of("TrainingTuning.java"), bad, "only the one that holds the data in use now");
        }
    }
}

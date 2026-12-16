package com.rndmodgames.futtoboru;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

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
}

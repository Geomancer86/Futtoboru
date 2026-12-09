package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;

/** MATCH-UX-11: the keys overlay lists every key the watch screen binds, and the dock's keys line is gone. */
class KeysOverlayTest {

    private static final Path VIEW = Path.of("src", "main", "java", "com", "rndmodgames", "futtoboru", "match", "watch",
            "MatchWatchView.java");

    /** the label a libGDX key name has in the overlay's table */
    private static final Map<String, String> LABELS = Map.of("NUM_1", "1", "NUM_2", "2", "NUM_4", "4", "ESCAPE", "Esc",
            "SPACE", "Space");

    @Test
    void theOverlayListsEveryBoundKeyAndEveryRowHasItsWords() throws IOException {
        String source = Files.readString(VIEW, StandardCharsets.UTF_8);
        String shown = String.join("\n", KeysOverlay.lines(k -> k));
        Matcher m = Pattern.compile("case Input\\.Keys\\.(\\w+):").matcher(source);
        int found = 0;
        while (m.find()) {
            found++;
            String label = LABELS.getOrDefault(m.group(1), m.group(1));
            assertTrue(shown.contains(label), "bound key " + m.group(1) + " is missing from the keys overlay");
        }
        assertTrue(found >= 10, "the key switch was read");
        assertTrue(shown.contains("F1") && shown.contains("?"), "the overlay's own keys are listed");
        for (KeysOverlay.Binding b : KeysOverlay.BINDINGS) {
            LanguageBundleKeysTest.assertKeyInAllBundles(b.wordsKey());
        }
        LanguageBundleKeysTest.assertKeyInAllBundles(KeysOverlay.TITLE_KEY);
    }

    @Test
    void theKeysLineOfTheDockIsGone() throws IOException {
        String source = Files.readString(VIEW, StandardCharsets.UTF_8);
        assertFalse(source.contains("keysHint"), "the dock no longer carries a keys line");
        assertFalse(source.contains("uxd9a_keys_hint"), "the dock no longer words a keys line");
    }
}

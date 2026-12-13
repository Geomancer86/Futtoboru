package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

/** REV-MATCH65: ECS is the default engine (D53); no English line on the watch screen calls it a beta or says the instant result is the default. */
class EngineNoteWordsTest {

    @Test
    void theEnglishEngineNoteDoesNotCallEcsABetaOrTheInstantResultTheDefault() throws IOException {
        for (String bundle : new String[] { "BaseBundle_en_uk", "BaseBundle_en_us" }) {
            for (String line : Files.readAllLines(
                    Path.of("src/main/resources/mods/language/" + bundle + ".properties"), StandardCharsets.UTF_8)) {
                if (line.startsWith("watch_engine_note=") || line.startsWith("watch_engine_tip=")
                        || line.startsWith("watch_match_beta_note=") || line.startsWith("watch_match=")
                        || line.startsWith("follow_watch=")) {
                    String value = line.substring(line.indexOf('=') + 1);
                    assertFalse(value.contains("beta") || value.contains("game's default"), bundle + ": " + line);
                }
            }
        }
    }
}

package com.rndmodgames.futtoboru;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

class DumpStampTest {

    @Test
    void lineNamesEngineSaveCommitDateAndSettings() {
        String l = DumpStamp.line("cal-x", Map.of("seed", 1965L, "pairs", 100));
        assertTrue(l.startsWith("# cal-x | engine " + EcsMatchEngine.engineVersion()), l);
        assertTrue(l.contains("| save " + SaveCodec.SAVE_VERSION), l);
        assertTrue(l.matches(".*\\| commit ([0-9a-f]{4,40}|unknown) \\|.*"), l);
        assertTrue(l.contains("| date " + LocalDate.now()), l);
        assertTrue(l.endsWith("settings pairs=100, seed=1965"), l);
    }

    @Test
    void writeStampsTheFirstLine(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("sub").resolve("r.txt");
        DumpStamp.write(f, "body");
        String[] lines = Files.readString(f).split("\n");
        assertTrue(lines[0].startsWith("# DumpStampTest | engine "), lines[0]);
        assertEquals("body", lines[1]);
    }
}

package com.rndmodgames.futtoboru.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** L-01: log rotation, crash file content and the once-only crash notice. */
class CrashLogTest {

    @TempDir
    Path tmp;

    @Test
    void rotationKeepsTenFiles() {
        File folder = tmp.toFile();
        LogFile log = new LogFile(folder, "futtoboru", 20, LogFile.FILES);
        for (int i = 0; i < 40; i++) {
            log.write("line number " + i + "\n");
        }
        log.close();
        assertEquals(10, folder.listFiles((d, n) -> n.startsWith("futtoboru")).length);
        assertTrue(log.file(0).isFile());
        assertFalse(log.file(10).exists());
        assertEquals(200, LogFile.RECENT);
    }

    @Test
    void crashFileHasStackVersionSeedDateScreenAndLastLines() throws Exception {
        File folder = tmp.toFile();
        LogFile log = new LogFile(folder, "futtoboru", LogFile.MAX_BYTES, LogFile.FILES);
        log.write("INFO", "Test", "before the crash", null);
        CrashReport.Context ctx = new CrashReport.Context("v9.9-test", "1888", "1888-09-08T00:00", "MATCH_PREVIEW");
        File file = CrashReport.record(log, folder, "game", new IllegalStateException("boom"), new Date(), ctx);
        assertNotNull(file);
        assertTrue(file.getName().startsWith("crash-") && file.getName().endsWith(".txt"));
        String text = Files.readString(file.toPath());
        assertTrue(text.contains("IllegalStateException: boom"));
        assertTrue(text.contains("CrashLogTest"), "stack frames");
        assertTrue(text.contains("v9.9-test"));
        assertTrue(text.contains("Seed: 1888"));
        assertTrue(text.contains("Game date: 1888-09-08T00:00"));
        assertTrue(text.contains("Screen: MATCH_PREVIEW"));
        assertTrue(text.contains("before the crash"));
        log.close();
    }

    @Test
    void crashNoticeShowsOnce() throws Exception {
        File folder = tmp.toFile();
        assertNull(CrashReport.pending(folder));
        File crash = new File(folder, "crash-20260101-120000.txt");
        Files.writeString(crash.toPath(), "x");
        assertEquals(crash, CrashReport.pending(folder));
        CrashReport.markSeen(folder, crash);
        assertNull(CrashReport.pending(folder));
        File newer = new File(folder, "crash-20260102-120000.txt");
        Files.writeString(newer.toPath(), "y");
        assertEquals(newer, CrashReport.pending(folder));
    }
}

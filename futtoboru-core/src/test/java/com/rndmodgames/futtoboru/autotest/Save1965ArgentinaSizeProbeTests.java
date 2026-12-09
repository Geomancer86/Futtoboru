package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter.OutputType;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.system.save.SaveJob;

/**
 * FIX-SAVESIZE65 (D31, playtest PLAYTEST_1965_838a062e #5 "Save Game hangs"): a 1965 Argentina career (Boca Juniors,
 * Argentina only, instant result) played day by day about four months from its start, then saved the way the Save
 * button does ({@link SaveLoadSystem#startSave}: prepare on this thread, the encode on the save worker). It prints the
 * save's size by top-level section and by its biggest fields ({@code SAVE65} lines), (info only, D87: size is no goal), asserts
 * that the work ran on the save worker while this thread was back at once, and that the
 * file loads again, timing the load's worker half and its render-thread build. {@code -Dsave65.days=N} plays another length. Minutes: the slow tier.
 */
@Tag("slow")
class Save1965ArgentinaSizeProbeTests extends BaseTest {

    static final int DAYS = Integer.getInteger("save65.days", 122);

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    @Test
    void aFourMonth1965ArgentinaSaveIsSmallAndWrittenOnTheWorker() throws Exception {
        Career1965 run = Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), PlayerBot.onEcs());
        LocalDate start = run.today();
        long t0 = System.nanoTime();
        run.playTo(start.plusDays(DAYS - 1L));
        assertTrue(run.problems.isEmpty(), run.problems.toString());
        System.out.println("SAVE65 played " + start + " to " + run.today() + " (" + run.days + " days) in "
                + (System.nanoTime() - t0) / 1_000_000_000L + " s; snapshots "
                + run.game.getPlayerAttributeSnapshots().size());

        // the part of a save on the render thread: the prepare (fill-ups and pruning), timed on its own first
        long q0 = System.nanoTime();
        SaveCodec.prepare(run.game);
        System.out.println("SAVE65 prepare (render thread) " + (System.nanoTime() - q0) / 1_000_000 + " ms");
        // the text as the save writes it (prepared, pruned), for the breakdown
        String text = SaveCodec.encodeCompact(run.game, "probe65", LocalDateTime.of(2000, 1, 1, 0, 0));
        long raw = text.getBytes(StandardCharsets.UTF_8).length;
        long gz = SaveLoadSystem.saveBytes(text).length;
        System.out.println("SAVE65 text " + SaveSizeProbe.mb(raw) + " MB, file " + SaveSizeProbe.mb(gz) + " MB");
        System.out.println("SAVE65 sections " + sections(text));
        for (Map.Entry<String, Long> e : SaveSizeProbe.sections(text)) {
            System.out.println("SAVE65   " + e.getKey() + " " + SaveSizeProbe.mb(e.getValue()) + " MB");
        }
        // D87: save size is no goal (info only); only a freeze is a bug

        // the Save button's path: back at once on this thread, the encode on the worker
        String name = "probe65-" + System.nanoTime();
        long p0 = System.nanoTime();
        SaveJob job = SaveLoadSystem.startSave(run.game, name);
        long returnedMs = (System.nanoTime() - p0) / 1_000_000;
        assertTrue(job.await(SaveJob.DAY_WAIT_MILLIS), "the save finished within the day's wait");
        long doneMs = (System.nanoTime() - p0) / 1_000_000;
        File file = job.file();
        try {
            System.out.println("SAVE65 startSave returned in " + returnedMs + " ms, written in " + doneMs + " ms, file "
                    + SaveSizeProbe.mb(file == null ? 0 : file.length()) + " MB");
            assertNull(job.error(), String.valueOf(job.error()));
            assertNotNull(file);
            assertEquals("futtoboru-save", job.threadName());
            assertNotEquals(Thread.currentThread().getName(), job.threadName());
            assertTrue(returnedMs < 5_000, "the render thread was held " + returnedMs + " ms before the worker took over");
            // the Load button's path: the read and parse on the loading worker, the build on the render thread
            long l0 = System.nanoTime();
            SaveLoadSystem.PendingLoad pending = SaveLoadSystem.readSave(file);
            long readMs = (System.nanoTime() - l0) / 1_000_000;
            long l1 = System.nanoTime();
            LoadResult back = SaveLoadSystem.finishLoad(pending);
            long buildMs = (System.nanoTime() - l1) / 1_000_000;
            System.out.println("SAVE65 load: read+parse (worker) " + readMs + " ms, build (render thread) " + buildMs
                    + " ms");
            assertTrue(back.isLoaded(), String.valueOf(back));
            SaveCodec.rebind(run.game);
        } finally {
            if (file != null) {
                file.delete();
            }
        }
    }

    /** top-level parts of a save (the tables and the game's own fields), compact bytes, biggest first */
    static String sections(String text) {
        JsonValue root = new JsonReader().parse(text);
        Map<String, Long> parts = new TreeMap<>();
        for (JsonValue v = root.child; v != null; v = v.next) {
            if ("game".equals(v.name)) {
                for (JsonValue g = v.child; g != null; g = g.next) {
                    parts.put("game." + g.name, (long) g.toJson(OutputType.json).length());
                }
            } else {
                parts.put(v.name, (long) v.toJson(OutputType.json).length());
            }
        }
        StringBuilder sb = new StringBuilder();
        SaveSizeProbe.top(parts, 15).forEach(
                e -> sb.append(e.getKey()).append(' ').append(SaveSizeProbe.mb(e.getValue())).append(" MB, "));
        return sb.toString();
    }
}

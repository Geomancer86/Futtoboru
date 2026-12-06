package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter.OutputType;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * SAVE-02: the save stays small across the seasons of 1.0. A seeded game (seed 1888) is played headless, the way the
 * soak does, through {@link #SEASONS} rollovers (to the end of 1891-92); at each the save is encoded as the player's
 * save writes it (pruned, {@link SavePruning}) and its size noted with its biggest parts. With
 * {@code -Dsave.probe.unpruned=true} the same seed is played again never pruned, for the before/after numbers. The
 * sizes print as {@code SAVE-SIZE} lines; the last pruned save's file (gzipped,
 * SAVE-DIET) must stay under {@link #FILE_CEILING_BYTES}, its JSON text against {@link #CEILING_BYTES} is info only.
 * A season ends on the played season's turn (FIX-SAVESIZE). A few minutes: the slow tier on Jenkins.
 */
@Tag("slow")
@Tag("season")
class SaveSizeProbeTests extends BaseTest {

    /** Rollovers played: 1889 to 1892, the four seasons of 1.0 (1888-89 to 1891-92). */
    static final int SEASONS = Integer.getInteger("save.probe.seasons", 4);
    static final int DAY_BUDGET = 800;
    /**
     * SAVE-02's mark for the pretty-printed JSON text after four seasons; FIX-SAVESIZE: info only (the file is the
     * budget since SAVE-DIET, 7c76fa5b7; size numbers are never a gate, D55).
     */
    static final long CEILING_BYTES = 30L * 1024 * 1024;
    /**
     * {@code placeholder} (D30), SAVE-DIET: the most a save file may weigh on disk after four seasons (the JSON text
     * gzipped, as {@link SaveLoadSystem#saveBytes} writes it), with room for season 3's Scottish and Irish leagues.
     */
    static final long FILE_CEILING_BYTES = 20L * 1024 * 1024;

    /**
     * ECS-SAVE: the ECS world's probe plays this many seasons ({@code -Dsave.probe.ecs.seasons}); 0 (the default) skips
     * it, as an ECS season takes minutes. The instant probe's numbers stand for every season it does not play.
     */
    static final int ECS_SEASONS = Integer.getInteger("save.probe.ecs.seasons", 0);

    @Test
    void saveStaysUnderTheCeilingAcrossSeasons() {
        List<Long> pruned = play(true, false, SEASONS);
        long file = LAST_FILE.get();
        if (Boolean.getBoolean("save.probe.unpruned")) {
            play(false, false, SEASONS); // the same seed never pruned, for the before/after numbers
        }
        long last = pruned.get(pruned.size() - 1);
        // FIX-SAVESIZE: the JSON text is no budget since SAVE-DIET (7c76fa5b7: the file on disk is, the text only lives
        // in memory while saving or loading) and size numbers are info only (D55): the text and the heap it takes
        // print as SAVE-SIZE lines; the file stays the one ceiling
        if (last >= CEILING_BYTES) {
            System.out.println("SAVE-SIZE info: the text after " + SEASONS + " seasons is " + mb(last) + " MB, over the "
                    + mb(CEILING_BYTES) + " MB mark of SAVE-02 (no gate since SAVE-DIET, D55)");
        }
        assertTrue(file < FILE_CEILING_BYTES, "the save file after " + SEASONS + " seasons weighs " + mb(file) + " MB");
    }

    /** SAVE-DIET: the file bytes of the last save {@link #play} encoded on this thread. */
    private static final ThreadLocal<Long> LAST_FILE = ThreadLocal.withInitial(() -> 0L);
    /** SAVE-DIET: the file bytes of the save before it. */
    private static final ThreadLocal<Long> PREVIOUS_FILE = ThreadLocal.withInitial(() -> 0L);

    /**
     * ECS-SAVE: the same seed in a world that plays every match on the ECS engine (every match stores its event log);
     * the save, pruned as the player's is, stays under the ceiling, extrapolated to {@link #SEASONS} seasons from the
     * growth of the last season played. With {@code -Dsave.probe.unpruned=true} the unpruned save is printed too.
     */
    @Test
    void anEcsWorldSaveStaysUnderTheCeiling() {
        org.junit.jupiter.api.Assumptions.assumeTrue(ECS_SEASONS > 0, "-Dsave.probe.ecs.seasons=N plays it");
        List<Long> pruned = play(true, true, ECS_SEASONS);
        long last = pruned.get(pruned.size() - 1);
        long growth = last - pruned.get(pruned.size() - 2);
        long projected = last + Math.max(0, SEASONS - ECS_SEASONS) * growth; // the last season's growth: an upper bound
        long file = LAST_FILE.get();
        long fileProjected = file + Math.max(0, SEASONS - ECS_SEASONS) * Math.max(0, file - PREVIOUS_FILE.get());
        System.out.println("SAVE-SIZE ecs projected after " + SEASONS + " seasons: " + mb(projected) + " MB text, "
                + mb(fileProjected) + " MB file");
        // SAVE-DIET: the budget is the file on disk; the JSON text only lives in memory while saving or loading
        assertTrue(fileProjected < FILE_CEILING_BYTES, "the ECS save file after " + SEASONS + " seasons would weigh "
                + mb(fileProjected) + " MB");
    }

    /**
     * @param pruning saved as the player's save is, else never pruned
     * @param ecs     the world plays every match on the ECS engine
     * @return the save's size at each rollover (for an ECS world, the new game's first)
     */
    static List<Long> play(boolean pruning, boolean ecs, int seasons) {
        Futtoboru app = new Futtoboru(SeasonMemo.SEED);
        SaveGame game = NewGameFixture.newGameInSession(app);
        if (ecs) {
            game.getWorld().put(WorldOptions.MATCH_ENGINE, MatchEngine.ECS);
        }
        String label = (ecs ? "ecs " : "") + (pruning ? "pruned" : "unpruned");
        List<Long> sizes = new ArrayList<>();
        long started = System.nanoTime();
        if (ecs) { // the new game's save, so a single season gives a growth
            String first = SaveCodec.encode(game, "probe", LocalDateTime.of(2000, 1, 1, 0, 0));
            sizes.add(bytes(first));
            LAST_FILE.set((long) SaveLoadSystem.saveBytes(first).length);
            System.out.println("SAVE-SIZE " + label + " new game: " + mb(sizes.get(0)) + " MB");
        }
        int firstSeason = game.getGameStartDate().getYear(); // 1888-89 starts in spring 1888, before its season turns
        for (int season = 1; season <= seasons; season++) {
            // FIX-SAVESIZE: a season ends when the played season turns (England's 1 May rollover), not at the first
            // league's rollover: every league's (Scotland, Ireland) counts on the authority manager
            int day = 0;
            while (playedSeason(game) < firstSeason + season) {
                assertTrue(++day <= DAY_BUDGET, "season " + season + " did not roll over (now " + game.getGameDate() + ")");
                NewGameFixture.play(app, game, 1, true);
            }
            int snapshotsBefore = game.getPlayerAttributeSnapshots().size();
            int menGone = snapshotsOfMenGone(game);
            Supplier<String> encode = () -> SaveCodec.encode(game, "probe", LocalDateTime.of(2000, 1, 1, 0, 0));
            String text = pruning ? encode.get() : SavePruning.withoutPruning(encode);
            sizes.add(bytes(text));
            long file = SaveLoadSystem.saveBytes(text).length;
            PREVIOUS_FILE.set(LAST_FILE.get());
            LAST_FILE.set(file);
            System.out.println("SAVE-SIZE " + label + " season " + season + " rollover "
                    + game.getGameDate().toLocalDate() + ": " + mb(bytes(text)) + " MB; file " + mb(file)
                    + " MB; match logs " + matchLogs(text)
                    + "; compact " + mb(compact(text)) + " MB; biggest " + biggest(text) + "; in clubs "
                    + clubParts(text) + "; in matches " + tableParts(text, "matches") + "; in persons "
                    + tableParts(text, "persons") + "; in players " + tableParts(text, "players") + "; snapshots "
                    + snapshotsBefore + " -> " + game.getPlayerAttributeSnapshots().size() + " (" + menGone
                    + " of men no page shows) for " + snapshotMen(game) + " men, in the world "
                    + SavePruning.menShown(game).size() + "; "
                    + (System.nanoTime() - started) / 1_000_000_000L + " s");
            if (ecs && Boolean.getBoolean("save.probe.unpruned")) {
                String raw = SavePruning.withoutPruning(encode);
                System.out.println("SAVE-SIZE ecs unpruned season " + season + ": " + mb(bytes(raw)) + " MB; match logs "
                        + matchLogs(raw));
            }
        }
        if (pruning && !ecs) {
            measureSaving(game);
        }
        return sizes;
    }

    /**
     * SAVE-ENCODE: the heap and time of saving the last world, the way before (compact text parsed back into a tree,
     * the tree pretty-printed, the text gzipped into bytes) and now (compact JSON streamed into the file's gzip).
     * "live" is the heap still in use after a full GC at the fullest moment (above the world itself), "pools" the
     * heap pools' peak with garbage, "allocated" what the thread allocated. Info only (D55).
     */
    static void measureSaving(SaveGame game) {
        LocalDateTime at = LocalDateTime.of(2000, 1, 1, 0, 0);
        java.io.File file;
        try {
            file = java.nio.file.Files.createTempFile("save-encode", ".fsave").toFile();
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        file.deleteOnExit();
        SaveCodec.encodeCompact(game, "probe", at); // prunes the live game once, so both ways write the same world
        Runnable before = () -> {
            String compact = SaveCodec.encodeCompact(game, "probe", at);
            JsonValue tree = new JsonReader().parse(compact);
            Heap.sample();
            String pretty = tree.prettyPrint(OutputType.json, 100);
            Heap.sample(); // the compact text, the tree and the pretty text at once, as encode held them
            tree = null;
            compact = null;
            byte[] bytes = SaveLoadSystem.saveBytes(pretty);
            Heap.sample();
            Heap.keep(pretty.length() + bytes.length);
        };
        Runnable now = () -> {
            try {
                SaveLoadSystem.writeSaveFile(file, out -> SaveCodec.encodeTo(game, "probe", at, new Heap.Sampling(out)));
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        };
        long t0 = System.nanoTime();
        Heap.SAMPLING = false;
        before.run();
        long t1 = System.nanoTime();
        now.run();
        long t2 = System.nanoTime();
        System.out.println("SAVE-ENCODE save time at " + game.getGameDate().toLocalDate() + ": before "
                + (t1 - t0) / 1_000_000 + " ms, now " + (t2 - t1) / 1_000_000 + " ms; file now " + mb(file.length())
                + " MB");
        System.out.println("SAVE-ENCODE heap before: " + Heap.measure(before));
        System.out.println("SAVE-ENCODE heap now: " + Heap.measure(now));
    }

    /** SAVE-ENCODE: heap readings for {@link #measureSaving}. */
    static final class Heap {
        static volatile boolean SAMPLING;
        static long base;
        static long maxLive;
        static long kept;

        static long usedAfterGc() {
            System.gc();
            System.gc();
            java.lang.management.MemoryUsage u = java.lang.management.ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
            return u.getUsed();
        }

        static void sample() {
            if (SAMPLING) {
                maxLive = Math.max(maxLive, usedAfterGc() - base);
            }
        }

        static void keep(long n) {
            kept += n;
        }

        static String measure(Runnable save) {
            List<java.lang.management.MemoryPoolMXBean> pools = java.lang.management.ManagementFactory.getMemoryPoolMXBeans()
                    .stream().filter(p -> p.getType() == java.lang.management.MemoryType.HEAP).toList();
            com.sun.management.ThreadMXBean threads = (com.sun.management.ThreadMXBean) java.lang.management.ManagementFactory
                    .getThreadMXBean();
            // live: GC at the fullest moments
            base = usedAfterGc();
            maxLive = 0;
            SAMPLING = true;
            save.run();
            SAMPLING = false;
            long live = maxLive;
            // pools and allocation: one plain run
            usedAfterGc();
            pools.forEach(java.lang.management.MemoryPoolMXBean::resetPeakUsage);
            long allocatedBefore = threads.getCurrentThreadAllocatedBytes();
            save.run();
            long allocated = threads.getCurrentThreadAllocatedBytes() - allocatedBefore;
            long peak = pools.stream().mapToLong(p -> p.getPeakUsage().getUsed()).sum();
            return "live " + mb(live) + " MB above the world (" + mb(base) + " MB), pools peak " + mb(peak)
                    + " MB, allocated " + mb(allocated) + " MB";
        }

        /** Samples the live heap every 8 M characters the save streams. */
        static final class Sampling extends java.io.FilterWriter {
            private long chars;

            Sampling(java.io.Writer out) {
                super(out);
            }

            private void count(int n) {
                long before = chars;
                chars += n;
                if (before >> 23 != chars >> 23) {
                    sample();
                }
            }

            @Override
            public void write(int c) throws java.io.IOException {
                super.write(c);
                count(1);
            }

            @Override
            public void write(char[] cbuf, int off, int len) throws java.io.IOException {
                super.write(cbuf, off, len);
                count(len);
            }

            @Override
            public void write(String str, int off, int len) throws java.io.IOException {
                super.write(str, off, len);
                count(len);
            }

            @Override
            public void flush() throws java.io.IOException {
                sample();
                super.flush();
            }
        }
    }

    /** FIX-SAVESIZE: the season the game date is played in (1888 for 1888-89, turning on 1 May). */
    static int playedSeason(SaveGame game) {
        return com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar.playedSeasonOf(game.getGameDate().toLocalDate());
    }

    /** FIX-SAVESIZE: the snapshots held for men no page shows any more (before the save drops them). */
    static int snapshotsOfMenGone(SaveGame game) {
        java.util.Set<Long> shown = SavePruning.menShown(game);
        return (int) game.getPlayerAttributeSnapshots().stream()
                .filter(s -> s != null && s.getPlayerId() != null && !shown.contains(s.getPlayerId())).count();
    }

    /** FIX-SAVESIZE: the men the snapshots are of. */
    static long snapshotMen(SaveGame game) {
        return game.getPlayerAttributeSnapshots().stream().filter(s -> s != null).map(s -> s.getPlayerId()).distinct()
                .count();
    }

    /** ECS-SAVE: the match fields only the ECS engine writes, summed over the save (compact JSON bytes) and their share. */
    static String matchLogs(String text) {
        JsonValue root = new JsonReader().parse(text);
        long[] sums = new long[4];
        int[] counts = new int[1];
        sumFields(root, sums, counts);
        long all = text.getBytes(StandardCharsets.UTF_8).length;
        return counts[0] + " event logs " + mb(sums[0]) + " MB (" + (all == 0 ? 0 : sums[0] * 100 / all)
                + " %), engine snapshots " + mb(sums[1]) + " MB, team stats + ratings "
                + mb(sums[3]) + " MB";
    }

    private static void sumFields(JsonValue v, long[] sums, int[] counts) {
        for (JsonValue c = v.child; c != null; c = c.next) {
            if (c.isString() && c.name != null) {
                switch (c.name) {
                    case "eventLog" -> {
                        sums[0] += c.asString().length();
                        counts[0]++;
                    }
                    case "engineSnapshot" -> sums[1] += c.asString().length();
                    case "stats", "ratings" -> sums[3] += c.asString().length();
                    default -> {
                    }
                }
            } else if (c.child != null) {
                sumFields(c, sums, counts);
            }
        }
    }

    static long bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8).length;
    }

    static String mb(long bytes) {
        return String.format(java.util.Locale.ROOT, "%.2f", bytes / (1024.0 * 1024.0));
    }

    /** The five biggest parts of a save (top-level tables and the game's own fields), compact JSON bytes. */
    static String biggest(String text) {
        JsonValue root = new JsonReader().parse(text);
        Map<Long, String> parts = new TreeMap<>(java.util.Collections.reverseOrder());
        for (JsonValue v = root.child; v != null; v = v.next) {
            if ("game".equals(v.name)) {
                for (JsonValue g = v.child; g != null; g = g.next) {
                    parts.put(size(g) * 1000 + parts.size(), "game." + g.name);
                }
            } else {
                parts.put(size(v) * 1000 + parts.size(), v.name);
            }
        }
        StringBuilder sb = new StringBuilder();
        int n = 0;
        for (Map.Entry<Long, String> e : parts.entrySet()) {
            if (n++ == 6) {
                break;
            }
            sb.append(e.getValue()).append(' ').append(mb(e.getKey() / 1000)).append(" MB, ");
        }
        return sb.toString();
    }

    /** SAVE-DIET: the save as compact JSON, bytes. */
    static long compact(String text) {
        return bytes(new JsonReader().parse(text).toJson(OutputType.json));
    }

    /** SAVE-DIET: the five biggest fields of a table, summed over its rows, compact JSON bytes. */
    static String tableParts(String text, String table) {
        JsonValue rows = new JsonReader().parse(text).get(table);
        Map<String, Long> fields = new java.util.HashMap<>();
        for (JsonValue c = rows != null ? rows.child : null; c != null; c = c.next) {
            for (JsonValue f = c.child; f != null; f = f.next) {
                fields.merge(f.name, size(f), Long::sum);
            }
        }
        StringBuilder sb = new StringBuilder();
        fields.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed()).limit(5)
                .forEach(e -> sb.append(e.getKey()).append(' ').append(mb(e.getValue())).append(" MB, "));
        return sb.toString();
    }

    /** SAVE-03: the three biggest fields of the clubs table, summed over the clubs, compact JSON bytes. */
    static String clubParts(String text) {
        JsonValue clubs = new JsonReader().parse(text).get("clubs");
        Map<String, Long> fields = new java.util.HashMap<>();
        for (JsonValue c = clubs != null ? clubs.child : null; c != null; c = c.next) {
            for (JsonValue f = c.child; f != null; f = f.next) {
                fields.merge(f.name, size(f), Long::sum);
            }
        }
        StringBuilder sb = new StringBuilder();
        fields.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed()).limit(3)
                .forEach(e -> sb.append(e.getKey()).append(' ').append(mb(e.getValue())).append(" MB, "));
        return sb.toString();
    }

    private static long size(JsonValue v) {
        return v.toJson(OutputType.json).length();
    }
}

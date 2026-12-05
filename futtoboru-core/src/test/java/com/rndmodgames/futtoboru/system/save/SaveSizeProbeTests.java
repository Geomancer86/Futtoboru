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
 * sizes print as {@code SAVE-SIZE} lines; the last pruned save must stay under {@link #CEILING_BYTES} as JSON text and,
 * as its file is written (gzipped, SAVE-DIET), under {@link #FILE_CEILING_BYTES}. About a minute: the slow tier on
 * Jenkins.
 */
@Tag("slow")
@Tag("season")
class SaveSizeProbeTests extends BaseTest {

    /** Rollovers played: 1889 to 1892, the four seasons of 1.0 (1888-89 to 1891-92). */
    static final int SEASONS = Integer.getInteger("save.probe.seasons", 4);
    static final int DAY_BUDGET = 800;
    /** {@code placeholder} (D30): the most a save may weigh after four seasons, pretty-printed JSON bytes. */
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
        assertTrue(last < CEILING_BYTES, "the save after " + SEASONS + " seasons weighs " + mb(last) + " MB");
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
        for (int season = 1; season <= seasons; season++) {
            int before = app.getGameEngine().getAuthorityManager().getSeasonRollovers();
            int day = 0;
            while (app.getGameEngine().getAuthorityManager().getSeasonRollovers() == before) {
                assertTrue(++day <= DAY_BUDGET, "season " + season + " did not roll over (now " + game.getGameDate() + ")");
                NewGameFixture.play(app, game, 1, true);
            }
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
                    + tableParts(text, "persons") + "; in players " + tableParts(text, "players") + "; "
                    + (System.nanoTime() - started) / 1_000_000_000L + " s");
            if (ecs && Boolean.getBoolean("save.probe.unpruned")) {
                String raw = SavePruning.withoutPruning(encode);
                System.out.println("SAVE-SIZE ecs unpruned season " + season + ": " + mb(bytes(raw)) + " MB; match logs "
                        + matchLogs(raw));
            }
        }
        return sizes;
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

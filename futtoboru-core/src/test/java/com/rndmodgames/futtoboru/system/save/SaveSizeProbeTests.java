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
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SAVE-02: the save stays small across the seasons of 1.0. A seeded game (seed 1888) is played headless, the way the
 * soak does, through {@link #SEASONS} rollovers (to the end of 1891-92); at each the save is encoded as the player's
 * save writes it (pruned, {@link SavePruning}) and its size noted with its biggest parts. With
 * {@code -Dsave.probe.unpruned=true} the same seed is played again never pruned, for the before/after numbers. The
 * sizes print as {@code SAVE-SIZE} lines; the last pruned save must stay under {@link #CEILING_BYTES}. About a minute:
 * the slow tier on Jenkins.
 */
@Tag("slow")
@Tag("season")
class SaveSizeProbeTests extends BaseTest {

    /** Rollovers played: 1889 to 1892, the four seasons of 1.0 (1888-89 to 1891-92). */
    static final int SEASONS = Integer.getInteger("save.probe.seasons", 4);
    static final int DAY_BUDGET = 800;
    /** {@code placeholder} (D30): the most a save may weigh after four seasons, pretty-printed JSON bytes. */
    static final long CEILING_BYTES = 30L * 1024 * 1024;

    @Test
    void saveStaysUnderTheCeilingAcrossSeasons() {
        List<Long> pruned = play(true);
        if (Boolean.getBoolean("save.probe.unpruned")) {
            play(false); // the same seed never pruned, for the before/after numbers
        }
        long last = pruned.get(pruned.size() - 1);
        assertTrue(last < CEILING_BYTES, "the save after " + SEASONS + " seasons weighs " + mb(last) + " MB");
    }

    /** @return the save's size at each rollover; {@code pruning}: saved as the player's save is, else never pruned */
    static List<Long> play(boolean pruning) {
        Futtoboru app = new Futtoboru(SeasonMemo.SEED);
        SaveGame game = NewGameFixture.newGameInSession(app);
        List<Long> sizes = new ArrayList<>();
        for (int season = 1; season <= SEASONS; season++) {
            int before = app.getGameEngine().getAuthorityManager().getSeasonRollovers();
            int day = 0;
            while (app.getGameEngine().getAuthorityManager().getSeasonRollovers() == before) {
                assertTrue(++day <= DAY_BUDGET, "season " + season + " did not roll over (now " + game.getGameDate() + ")");
                NewGameFixture.play(app, game, 1, true);
            }
            Supplier<String> encode = () -> SaveCodec.encode(game, "probe", LocalDateTime.of(2000, 1, 1, 0, 0));
            String text = pruning ? encode.get() : SavePruning.withoutPruning(encode);
            sizes.add(bytes(text));
            System.out.println("SAVE-SIZE " + (pruning ? "pruned" : "unpruned") + " season " + season + " rollover "
                    + game.getGameDate().toLocalDate() + ": " + mb(bytes(text)) + " MB; biggest " + biggest(text)
                    + "; in clubs " + clubParts(text));
        }
        return sizes;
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

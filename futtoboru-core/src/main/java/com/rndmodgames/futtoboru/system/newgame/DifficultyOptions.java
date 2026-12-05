package com.rndmodgames.futtoboru.system.newgame;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * DIFF-01 (docs/design/DIFFICULTY.md section 5, D67): the difficulty of a career, kept as optional text keys in
 * {@link SaveGame#getWorld()} (no {@code SAVE_VERSION} bump). Absent keys mean Normal, so a Normal career and every older
 * save leave no mark. Lowering mid-save is allowed, raising never (D67); {@link #FLOOR} keeps the easiest level ever
 * played, for the record tags. Nothing reads the level yet (DIFF-02, CAREER-04).
 */
public final class DifficultyOptions {

    /** {@code easy}, {@code hard} or {@code custom}; absent = Normal */
    public static final String DIFFICULTY = "difficulty";
    /** Custom only: {@code id=value;id=value}; absent = the level's own values */
    public static final String MODS = "difficultyMods";
    /** the easiest level ever played; absent = the current level */
    public static final String FLOOR = "difficultyFloor";
    /** RPG pick ids, comma separated (DIFF-04); absent = none */
    public static final String RPG_PICKS = "rpgPicks";

    private DifficultyOptions() {
    }

    /**
     * Writes the difficulty of a new career. Normal (and a null level) leaves no mark and clears any older one;
     * {@code customMods} is kept for Custom only.
     */
    public static void record(SaveGame game, Difficulty level, Map<String, Double> customMods) {
        if (game == null) {
            return;
        }
        Map<String, String> world = game.getWorld();
        world.remove(DIFFICULTY);
        world.remove(MODS);
        world.remove(FLOOR);
        if (level == null || !level.nonDefault()) {
            return;
        }
        world.put(DIFFICULTY, level.id());
        if (level == Difficulty.CUSTOM && customMods != null && !customMods.isEmpty()) {
            world.put(MODS, encodeMods(customMods));
        }
    }

    /** the game's level (Normal for a null game or an older save) */
    public static Difficulty level(SaveGame game) {
        return game == null ? Difficulty.DEFAULT : Difficulty.parse(game.getWorld().get(DIFFICULTY));
    }

    /** the easiest level ever played in this career (the current level when none was kept) */
    public static Difficulty floor(SaveGame game) {
        if (game == null) {
            return Difficulty.DEFAULT;
        }
        String floor = game.getWorld().get(FLOOR);
        return floor == null ? level(game) : Difficulty.parse(floor);
    }

    /** the hand-set rows of a Custom career, by row id (empty otherwise) */
    public static Map<String, Double> customMods(SaveGame game) {
        return game == null ? new TreeMap<>() : decodeMods(game.getWorld().get(MODS));
    }

    /** the RPG pick ids of the career (none for an older save) */
    public static List<String> rpgPicks(SaveGame game) {
        List<String> out = new ArrayList<>();
        String picks = game == null ? null : game.getWorld().get(RPG_PICKS);
        if (picks != null) {
            for (String p : picks.split(",")) {
                if (!p.isBlank()) {
                    out.add(p.trim());
                }
            }
        }
        return out;
    }

    /** writes the RPG picks (none leaves no mark); picks are fixed once chosen, so only New Career calls this */
    public static void recordRpgPicks(SaveGame game, List<String> picks) {
        if (game == null) {
            return;
        }
        if (picks == null || picks.isEmpty()) {
            game.getWorld().remove(RPG_PICKS);
        } else {
            game.getWorld().put(RPG_PICKS, String.join(",", picks));
        }
    }

    /** true when the game may step to {@code target}: only an easier level than the current one (D67) */
    public static boolean canLowerTo(SaveGame game, Difficulty target) {
        return game != null && target != null && target.easierThan(level(game));
    }

    /**
     * D67: lowers the career to an easier level. A raise or the same level is refused (false, nothing changes). The
     * floor keeps the easiest level ever played; Normal leaves no {@link #DIFFICULTY} mark. The hand-set Custom rows
     * are dropped when the level leaves Custom.
     *
     * @return true when the level changed
     */
    public static boolean lowerTo(SaveGame game, Difficulty target) {
        if (!canLowerTo(game, target)) {
            return false;
        }
        Difficulty easiest = target.easierThan(floor(game)) ? target : floor(game);
        Map<String, String> world = game.getWorld();
        if (target.nonDefault()) {
            world.put(DIFFICULTY, target.id());
        } else {
            world.remove(DIFFICULTY);
        }
        if (target != Difficulty.CUSTOM) {
            world.remove(MODS);
        }
        if (easiest == target) {
            world.remove(FLOOR); // absent = the current level
        } else {
            world.put(FLOOR, easiest.id());
        }
        return true;
    }

    /** {@code id=value;id=value}, ids in order */
    public static String encodeMods(Map<String, Double> mods) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Double> e : new TreeMap<>(mods).entrySet()) {
            if (sb.length() > 0) {
                sb.append(';');
            }
            sb.append(e.getKey()).append('=').append(e.getValue());
        }
        return sb.toString();
    }

    /** the rows of {@link #encodeMods}; a bad piece is skipped */
    public static Map<String, Double> decodeMods(String text) {
        Map<String, Double> out = new TreeMap<>();
        if (text == null) {
            return out;
        }
        for (String piece : text.split(";")) {
            int eq = piece.indexOf('=');
            if (eq > 0) {
                try {
                    out.put(piece.substring(0, eq).trim(), Double.valueOf(piece.substring(eq + 1).trim()));
                } catch (NumberFormatException e) {
                    // skipped
                }
            }
        }
        return out;
    }
}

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
    /** DIFF-03: the level the career began on, kept once it is lowered ("made easier"); absent = never lowered */
    public static final String START = "difficultyStart";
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
        world.remove(START);
        if (level == null || !level.nonDefault()) {
            return;
        }
        world.put(DIFFICULTY, level.id());
        if (level == Difficulty.CUSTOM && customMods != null) {
            Map<String, Double> valid = validMods(customMods); // DIFF-03: a value outside its bounds is refused
            if (!valid.isEmpty()) {
                world.put(MODS, encodeMods(valid));
            }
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
        return game == null ? new TreeMap<>() : validMods(decodeMods(game.getWorld().get(MODS)));
    }

    /**
     * DIFF-03: the rows of {@code mods} that name a known row and lie inside its bounds (the rest are refused). The
     * dismissal bar of the patience row travels with it as {@code committee.patience.bar}.
     */
    public static Map<String, Double> validMods(Map<String, Double> mods) {
        Map<String, Double> out = new TreeMap<>();
        if (mods == null) {
            return out;
        }
        for (Map.Entry<String, Double> e : mods.entrySet()) {
            if (e.getValue() == null) {
                continue;
            }
            if (DifficultyDial.BAR_KEY.equals(e.getKey())) {
                double a = DifficultyMods.policy(DifficultyDial.PATIENCE, Difficulty.EASY, 0);
                double b = DifficultyMods.policy(DifficultyDial.PATIENCE, Difficulty.HARD, 0);
                if (e.getValue() >= Math.min(a, b) && e.getValue() <= Math.max(a, b)) {
                    out.put(e.getKey(), e.getValue());
                }
                continue;
            }
            DifficultyMods.Row row = DifficultyMods.row(e.getKey());
            if (row != null && row.inBounds(e.getValue())) {
                out.put(e.getKey(), e.getValue());
            }
        }
        return out;
    }

    /** DIFF-03: sets row {@code id} of a Custom pick map to its {@code index}-th pick (0 = easiest); false when refused */
    public static boolean pick(Map<String, Double> mods, String id, int index) {
        DifficultyMods.Row row = DifficultyMods.row(id);
        if (mods == null || row == null || index < 0 || index >= row.picks().length) {
            return false;
        }
        double v = row.picks()[index];
        if (index == row.normalIndex()) {
            mods.remove(id); // Normal is the default of a Custom row
            if (DifficultyDial.PATIENCE.equals(id)) {
                mods.remove(DifficultyDial.BAR_KEY);
            }
        } else {
            mods.put(id, v);
            if (DifficultyDial.PATIENCE.equals(id)) {
                Difficulty at = v == row.easy() ? Difficulty.EASY : v == row.hard() ? Difficulty.HARD : Difficulty.NORMAL;
                mods.put(DifficultyDial.BAR_KEY, DifficultyMods.policy(id, at, v));
            }
        }
        return true;
    }

    /** DIFF-03: the level the career began on when it was lowered since, else null (never lowered) */
    public static Difficulty startLevel(SaveGame game) {
        String start = game == null ? null : game.getWorld().get(START);
        return start == null ? null : Difficulty.parse(start);
    }

    /** DIFF-03: true when the career was lowered since it began ("made easier"): shown on lists and the record */
    public static boolean madeEasier(SaveGame game) {
        return startLevel(game) != null;
    }

    /**
     * DIFF-03: a Custom career's row moves one pick towards Easy (never the other way, never past its Easy value).
     *
     * @return true when the row changed
     */
    public static boolean easeRow(SaveGame game, String id) {
        if (!canEaseRow(game, id)) {
            return false;
        }
        DifficultyMods.Row row = DifficultyMods.row(id);
        Map<String, Double> mods = customMods(game);
        pick(mods, id, row.pickIndex(mods.getOrDefault(id, row.normal())) - 1);
        Map<String, String> world = game.getWorld();
        world.putIfAbsent(START, Difficulty.CUSTOM.id());
        if (mods.isEmpty()) {
            world.remove(MODS);
        } else {
            world.put(MODS, encodeMods(mods));
        }
        return true;
    }

    /** DIFF-03: true when the Custom row can still be eased (it is not at its Easy value) */
    public static boolean canEaseRow(SaveGame game, String id) {
        DifficultyMods.Row row = DifficultyMods.row(id);
        return game != null && row != null && level(game) == Difficulty.CUSTOM
                && row.pickIndex(customMods(game).getOrDefault(id, row.normal())) > 0;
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
        game.getWorld().putIfAbsent(START, level(game).id());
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

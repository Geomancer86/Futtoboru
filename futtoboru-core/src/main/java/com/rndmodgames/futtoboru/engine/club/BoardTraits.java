package com.rndmodgames.futtoboru.engine.club;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.BoardBook;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * GP-09a (Council FUT-05): the chairman's and the AI manager's traits. Every club gets one of each at career start
 * (and on loading an older save), drawn by name from the era's weights ({@code gamedata/core/club/board_traits.json},
 * placeholder D30): {@code fork("board-trait:<group>:<club>")}, so the same seed gives the same board on every run.
 * The chairman's trait shapes his asks ({@link BoardAsks}) and the transfer budget
 * ({@link com.rndmodgames.futtoboru.engine.finances.TransferBudget}); the manager's trait shapes how an AI manager
 * answers. No country or era literals: the data is dated.
 */
public final class BoardTraits {

    public static final String CHAIRMAN_GROUP = "chairman-weight";
    public static final String MANAGER_GROUP = "manager-weight";
    /** the chairman traits, in draw order */
    public static final List<String> CHAIRMAN = List.of("thrifty", "ambitious", "patient", "meddling");
    /** the AI manager traits, in draw order */
    public static final List<String> MANAGER = List.of("youth-minded", "cautious", "attacking", "wheeler-dealer");

    private BoardTraits() {
    }

    /** the number of {@code group/key} in force in the football year {@code season}, or {@code fallback} */
    public static double number(GameData data, String group, String key, int season, double fallback) {
        if (data == null) {
            return fallback;
        }
        DataRecord best = null;
        for (DataRecord r : data.records("stature_tuning", null)) {
            if (group.equals(r.str("group", null)) && key.equals(r.str("key", null)) && r.decimal("value") != null
                    && r.integer("from") != null && season >= r.integer("from")
                    && (r.integer("to") == null || season <= r.integer("to"))
                    && (best == null || r.integer("from") > best.integer("from"))) {
                best = r;
            }
        }
        return best != null ? best.decimal("value").doubleValue() : fallback;
    }

    /** @return the era's weight of each trait of the group (1 each when the data names none) */
    public static Map<String, Double> weights(GameData data, String group, List<String> traits, int season) {
        Map<String, Double> out = new LinkedHashMap<>();
        for (String t : traits) {
            out.put(t, Math.max(0, number(data, group, t, season, 1)));
        }
        return out;
    }

    /** a named, weighted draw: the same stream and weights always give the same trait */
    public static String draw(Map<String, Double> weights, RandomSource stream) {
        double total = 0;
        for (double w : weights.values()) {
            total += w;
        }
        String last = null;
        if (total <= 0) {
            return weights.keySet().iterator().next();
        }
        double r = stream.nextDouble() * total;
        for (Map.Entry<String, Double> e : weights.entrySet()) {
            last = e.getKey();
            r -= e.getValue();
            if (r < 0) {
                return last;
            }
        }
        return last;
    }

    /** Draws the traits of every club that has none; a club that has them is left alone (loading twice changes nothing). */
    public static void ensureAll(SaveGame game, GameData data, RandomSource root) {
        if (game == null || game.getAllClubs() == null || root == null) {
            return;
        }
        int season = game.getGameDate() != null ? CommitteeManager.footballYear(game.getGameDate()) : 0;
        for (Club club : game.getAllClubs()) {
            if (club != null) {
                ensure(club, data, root, season);
            }
        }
    }

    /** Draws one club's missing traits (FIX-PACKROLL style: a club arriving later never moves the others). */
    public static void ensure(Club club, GameData data, RandomSource root, int season) {
        BoardBook b = club.getBoard();
        if (b == null) {
            b = new BoardBook();
            club.setBoard(b);
        }
        String key = club.getDataId() != null ? club.getDataId() : String.valueOf(club.getId());
        if (b.getChairmanTrait() == null) {
            b.setChairmanTrait(draw(weights(data, CHAIRMAN_GROUP, CHAIRMAN, season),
                    root.fork("board-trait:chairman:" + key)));
        }
        if (b.getManagerTrait() == null) {
            b.setManagerTrait(draw(weights(data, MANAGER_GROUP, MANAGER, season),
                    root.fork("board-trait:manager:" + key)));
        }
    }

    /** @return the club's chairman trait, or null before the draw */
    public static String chairmanOf(Club club) {
        return club != null && club.getBoard() != null ? club.getBoard().getChairmanTrait() : null;
    }

    /** @return the club's AI manager trait, or null before the draw */
    public static String managerOf(Club club) {
        return club != null && club.getBoard() != null ? club.getBoard().getManagerTrait() : null;
    }
}

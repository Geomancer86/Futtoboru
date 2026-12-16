package com.rndmodgames.futtoboru.engine.tactics;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MurkOrder;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.report.TacticLedger;
import com.rndmodgames.futtoboru.engine.simulation.EcsMatchEngineAdapter;
import com.rndmodgames.futtoboru.engine.simulation.MatchSight;
import com.rndmodgames.futtoboru.engine.simulation.MatchWeather;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * ORD-FOG: the order for a murky day ({@link MurkOrder}), one set of rules for every club (D31). The ECS sides adapt
 * to fog, unlit patches and dusk by themselves ({@code SightAdaptation}); before kick-off the secretary says how far:
 * keep it on the ground (the whole shift), play our usual game (most of it held back), or leave it to the captain.
 * <ul>
 *   <li><b>The forecast</b> ({@link #forecast}): how murky the day's fog may get, 0..1, from the weather the match will
 *       be played in (the preview's forecast), in words and stars ({@link #rating}, D46: a forecast is not sure).</li>
 *   <li><b>The cost</b> ({@link #costKey}): what each choice costs this side on this day: a long-ball side loses its
 *       game if it adapts, or its long balls in the murk if it does not.</li>
 *   <li><b>The AI secretary</b> ({@link #aiChoice}): by the side's long game (its identity's tactic, as the engine
 *       reads it) and the forecast; no draw. Given at kick-off ({@link #giveAtKickOff}) on the frozen sheet, the
 *       sheet the engine reads for every club.</li>
 * </ul>
 * Numbers: group {@code murk} of {@code gamedata/core/orders/tuning.json} over the defaults below (placeholders, D30).
 */
public final class MurkOrders {

    /** The tuning group of the numbers. */
    public static final String GROUP = "murk";

    public static final String AI_LEAST = "ai-least", AI_LONG_GAME = "ai-long-game", AI_SHORT_GAME = "ai-short-game",
            AI_THICK = "ai-thick", FORECAST_SPREAD = "forecast-spread";

    private static final Map<String, Double> DEFAULTS = new HashMap<>();
    static {
        DEFAULTS.put(AI_LEAST, 0.25);
        DEFAULTS.put(AI_LONG_GAME, 0.6);
        DEFAULTS.put(AI_SHORT_GAME, 0.3);
        DEFAULTS.put(AI_THICK, 0.85);
        DEFAULTS.put("forecast-cut-1", 0.1);
        DEFAULTS.put("forecast-cut-2", 0.3);
        DEFAULTS.put("forecast-cut-3", 0.55);
        DEFAULTS.put("forecast-cut-4", 0.8);
        DEFAULTS.put(FORECAST_SPREAD, 3.0);
    }

    private static Map<String, Double> cached;
    private static Object cachedFor; // GameData.keyOf: never the data itself

    private MurkOrders() {
    }

    /** The number {@code key}: the game data's over the code default. */
    public static synchronized double rule(String key) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        GameData data = db != null ? db.getGameData() : null;
        if (data == null) {
            return DEFAULTS.get(key);
        }
        if (GameData.keyOf(data) != cachedFor) {
            Map<String, Double> m = new HashMap<>(DEFAULTS);
            for (DataRecord r : data.records("orders_tuning", null)) {
                if (GROUP.equals(r.str("group", null)) && r.decimal("value") != null && r.str("key", null) != null) {
                    m.put(r.str("key"), r.decimal("value").doubleValue());
                }
            }
            cached = m;
            cachedFor = GameData.keyOf(data);
        }
        return cached.get(key);
    }

    /** The four rising murks that cut the forecast's five words. */
    public static double[] forecastCuts() {
        return new double[] { rule("forecast-cut-1"), rule("forecast-cut-2"), rule("forecast-cut-3"),
                rule("forecast-cut-4") };
    }

    // ------------------------------------------------------------------------------------------- the forecast

    /** How murky {@code weather}'s fog may make it, 0..1 (0: clear, or a thin mist the sides play through). */
    public static double forecast(MatchWeather weather) {
        return weather == null ? 0 : MatchSight.fogMurk(weather);
    }

    /** How murky {@code match}'s day may get, from the weather the match will be played in ({@code root}'s draw). */
    public static double forecast(RandomSource root, Match match, Club home) {
        return forecast(TacticLedger.weatherOf(root, match, home));
    }

    /** The forecast in words: clear, a thin mist, murky, thick fog, a pea-souper. */
    public static String wordKey(double murk) {
        return switch (PerceptionStars.band(murk, forecastCuts())) {
            case 1 -> "murk_word_clear";
            case 2 -> "murk_word_mist";
            case 3 -> "murk_word_murky";
            case 4 -> "murk_word_thick";
            default -> "murk_word_pea";
        };
    }

    /** The forecast in stars (more stars: murkier), as sure as a forecast is ({@link #FORECAST_SPREAD}). */
    public static PerceptionStars.Rating rating(double murk) {
        return PerceptionStars.around(murk, forecastCuts(), rule(FORECAST_SPREAD));
    }

    // ------------------------------------------------------------------------------------------- the cost

    /**
     * What {@code order} costs a side whose long game is {@code longGame} (0..1) on a day of forecast murk
     * {@code murk}: a bundle key of the captain's answer.
     */
    public static String costKey(MurkOrder order, double longGame, double murk) {
        switch (MurkOrder.orCaptain(order)) {
            case GROUND:
                if (longGame >= rule(AI_LONG_GAME)) {
                    return "murk_cost_ground_long";
                }
                return longGame <= rule(AI_SHORT_GAME) ? "murk_cost_ground_short" : "murk_cost_ground_some";
            case USUAL:
                if (murk >= rule(AI_THICK)) {
                    return "murk_cost_usual_thick";
                }
                return murk >= rule(AI_LEAST) ? "murk_cost_usual_murky" : "murk_cost_usual_clear";
            default:
                return "murk_cost_captain";
        }
    }

    // ------------------------------------------------------------------------------------------- the AI

    /**
     * The AI secretary's order: nothing to say below {@link #AI_LEAST} of murk; a long-ball side keeps its usual game
     * unless the murk is thick ({@link #AI_THICK}); a side with little long game keeps it on the ground; the rest is
     * left to the captain. No draw.
     */
    public static MurkOrder aiChoice(double longGame, double murk) {
        if (murk < rule(AI_LEAST)) {
            return MurkOrder.CAPTAIN;
        }
        if (longGame >= rule(AI_LONG_GAME)) {
            return murk >= rule(AI_THICK) ? MurkOrder.GROUND : MurkOrder.USUAL;
        }
        if (longGame <= rule(AI_SHORT_GAME)) {
            return MurkOrder.GROUND;
        }
        return MurkOrder.CAPTAIN;
    }

    /** The long game (0..1) of {@code sheet}'s tactic for a match on {@code kickOff}, as the engine reads it. */
    public static double longGame(TeamSheet sheet, LocalDateTime kickOff) {
        return EcsMatchEngineAdapter.longGame(sheet, kickOff);
    }

    /**
     * At kick-off: an AI side's secretary ({@code aiSide}) gives the murk order on its frozen sheet, by its long game
     * and the forecast; the player's sheet keeps the order he gave. Returns the order the side plays.
     */
    public static MurkOrder giveAtKickOff(TeamSheet frozen, boolean aiSide, RandomSource root, Match match,
            Club home) {
        if (frozen == null) {
            return MurkOrder.CAPTAIN;
        }
        if (aiSide) {
            double murk = root == null || match == null ? 0 : forecast(root, match, home);
            frozen.setMurkOrder(murk < rule(AI_LEAST) ? MurkOrder.CAPTAIN
                    : aiChoice(longGame(frozen, match.getMatchDateTime()), murk));
        }
        return frozen.getMurkOrder();
    }
}

package com.rndmodgames.futtoboru.engine.career;

import java.util.Map;
import java.util.function.BiFunction;

import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Difficulty;
import com.rndmodgames.futtoboru.system.newgame.DifficultyMods;
import com.rndmodgames.futtoboru.system.newgame.DifficultyOptions;

/**
 * CAREER-04a (docs/design/DIFFICULTY.md sections 2.2, 3.1): the learning numbers of a level, read from the
 * {@code difficulty.json} rows so Easy and Hard (DIFF-02) need only data. Only the player's own man reads his level;
 * every other man (AI secretaries, staff, delegates) always learns by the Normal numbers (D31, DIFFICULTY.md section 4).
 *
 * @param handShare   the secretary's share of a letter he handed over himself ("Delegate this one"), 0..1
 * @param policyShare his share of a letter answered under a standing desk policy, 0..1
 * @param rate        the speed of learning ({@code level_mod})
 * @param seasonCap   the most points a skill may learn in a season
 */
public record CraftRates(double handShare, double policyShare, double rate, int seasonCap) {

    public static final String DELEGATED = "learn.delegated";
    /** the policy value of {@link #DELEGATED} (its {@code policyNormal} field), as a pseudo row id */
    public static final String DELEGATED_POLICY = "learn.delegated.policy";
    public static final String RATE = "learn.rate";
    public static final String SEASON_CAP = "learn.season-cap";

    /** used only when the data file is missing a row (placeholders, D30: DIFFICULTY.md section 2.2) */
    static final CraftRates FALLBACK = new CraftRates(0.35, 0.20, 1.0, 3);

    /**
     * The numbers of a level from a row lookup (the data file, or a test's fixture).
     *
     * @param value a row id and a level to its value (percent for the shares), or null when the row is missing
     */
    public static CraftRates from(Difficulty level, BiFunction<String, Difficulty, Double> value) {
        return new CraftRates(share(value.apply(DELEGATED, level), FALLBACK.handShare),
                share(value.apply(DELEGATED_POLICY, level), FALLBACK.policyShare),
                orElse(value.apply(RATE, level), FALLBACK.rate),
                (int) Math.round(orElse(value.apply(SEASON_CAP, level), FALLBACK.seasonCap)));
    }

    /** the numbers of a level from {@code difficulty.json}, with a Custom career's hand-set rows on top */
    public static CraftRates of(Difficulty level, Map<String, Double> custom) {
        return from(level, (id, l) -> {
            if (custom != null && custom.containsKey(id)) {
                return custom.get(id);
            }
            if (DELEGATED_POLICY.equals(id)) {
                double v = DifficultyMods.policy(DELEGATED, l, Double.NaN);
                return Double.isNaN(v) ? null : v;
            }
            DifficultyMods.Row row = DifficultyMods.row(id);
            return row != null ? row.value(l) : null;
        });
    }

    /** the Normal numbers: every man but the player's own */
    public static CraftRates normal() {
        return of(Difficulty.NORMAL, null);
    }

    /** the numbers {@code man} learns by: the career's level for the player's own man, Normal for anyone else */
    public static CraftRates forMan(SaveGame game, Person man) {
        if (game != null && man != null && man == game.getOwner()) {
            CraftRates r = of(DifficultyOptions.level(game), DifficultyOptions.customMods(game));
            double thick = com.rndmodgames.futtoboru.system.newgame.RpgPicks.rateFactor(man); // DIFF-04: Thick skin
            return thick == 1 ? r : new CraftRates(r.handShare(), r.policyShare(), r.rate() * thick, r.seasonCap());
        }
        return normal();
    }

    private static double share(Double percent, double fallback) {
        return percent == null ? fallback : Math.max(0, Math.min(1, percent / 100.0));
    }

    private static double orElse(Double v, double fallback) {
        return v == null ? fallback : v;
    }
}

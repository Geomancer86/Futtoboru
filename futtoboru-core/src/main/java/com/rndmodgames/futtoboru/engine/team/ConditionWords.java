package com.rndmodgames.futtoboru.engine.team;

import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;

/**
 * PT-C02c: a man's condition (0..100, G-09) in one word: fresh, fit, tired or jaded. Words by default; the figure only
 * when the "Show figures" setting is on (R-FUT-D19). Pure: the screens show the word (and colour it).
 *
 * <p>The bands are {@code placeholder} (D30): fresh at the era plan's settled level and above, tired under the
 * instant result's pivot (70, where a side starts to feel it), jaded where a hard week leaves a man.
 */
public final class ConditionWords {

    /** placeholder (D30): at or above this a man is fresh */
    public static final double FRESH_FROM = 85;
    /** placeholder (D30): at or above this a man is fit (the result's pivot, training rules condition-pivot) */
    public static final double FIT_FROM = 70;
    /** placeholder (D30): at or above this a man is tired; below it, jaded */
    public static final double TIRED_FROM = 55;
    /**
     * STARS-02 (D46): the four cuts of the condition's stars: fresh five, fit four, tired three, jaded two, and one
     * star under 40 (the jaded word holds one and two stars).
     */
    public static final double[] STAR_CUTS = { 40, TIRED_FROM, FIT_FROM, FRESH_FROM };

    /** The four words, best first. */
    public enum Word {
        FRESH("condition_fresh"),
        FIT("condition_fit"),
        TIRED("condition_tired"),
        JADED("condition_jaded");

        private final String key;

        Word(String key) {
            this.key = key;
        }

        /** the bundle key of the word */
        public String key() {
            return key;
        }
    }

    private ConditionWords() {
    }

    /** @return the word for a condition 0..100 */
    public static Word of(double condition) {
        if (condition >= FRESH_FROM) {
            return Word.FRESH;
        }
        if (condition >= FIT_FROM) {
            return Word.FIT;
        }
        if (condition >= TIRED_FROM) {
            return Word.TIRED;
        }
        return Word.JADED;
    }

    /** @return the word for a man (the training start value before his condition was first counted) */
    public static Word of(Player p) {
        return of(conditionOf(p));
    }

    /** @return the man's condition 0..100 by the loaded game data's training rules (RF-02: one lookup, here) */
    public static double conditionOf(Player p) {
        return Training.conditionOf(p, TrainingRules.of(DatabaseLoader.getInstance()));
    }

    /** @return the figure shown beside the word when "Show figures" is on: the condition rounded, 0..100 */
    public static int figure(double condition) {
        return (int) Math.round(Math.max(0, Math.min(100, condition)));
    }
}

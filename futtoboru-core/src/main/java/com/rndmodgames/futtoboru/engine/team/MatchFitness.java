package com.rndmodgames.futtoboru.engine.team;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * RES-02: match fitness, the part of condition that only games give. A man who played a match (first or second
 * eleven) in the last {@link #SHARP_DAYS} days is match fit; after that he loses {@link #RUST_PER_DAY} a day down to
 * {@link #FLOOR}. A man short of match fitness pays more condition for his next match ({@link #matchCostFactor}), so
 * minutes in the second eleven keep the men outside the first eleven ready for it. Days are counted inside the season
 * only (from 1 September; nothing in the summer), and a man who has never played is taken as fit (no history yet).
 * All numbers are <b>placeholder</b> (D30).
 */
public final class MatchFitness {

    /** placeholder (D30): a man stays match fit this many days after a game */
    public static final int SHARP_DAYS = 10;
    /** placeholder (D30): match fitness lost a day after {@link #SHARP_DAYS} */
    public static final double RUST_PER_DAY = 2.5;
    /** placeholder (D30): the lowest match fitness */
    public static final double FLOOR = 40;
    /** placeholder (D30): at the floor, a match costs a man this much more condition (x 1 + this) */
    public static final double RUST_COST = 1.0;
    /** D46: the cuts of the match-fitness stars (0..100) */
    public static final double[] CUTS = { 55, 70, 85, 97 };
    /** the words of match fitness, 1..5 stars */
    static final String[] WORDS = { "match_fitness_1", "match_fitness_2", "match_fitness_3", "match_fitness_4",
            "match_fitness_5" };

    private MatchFitness() {
    }

    /** 1 September of the season {@code day} falls in, or null in the summer (May to August: no football counted). */
    public static LocalDate seasonStart(LocalDate day) {
        if (SeasonWindow.isCloseSeason(day)) { // ARG-PLAY-2
            return null;
        }
        return SeasonWindow.leagueMonthsStart(day);
    }

    /**
     * Days without a game on {@code day}, counted inside the season: from his last game, or from the season's start
     * when his last game was before it. A man with no game on record counts 0 (no history yet).
     */
    public static long daysWithoutGame(Player p, LocalDate day) {
        if (p == null || day == null || p.getLastGameOn() == null) {
            return 0;
        }
        LocalDate start = seasonStart(day);
        if (start == null) {
            return 0;
        }
        LocalDate last = p.getLastGameOn().toLocalDate();
        LocalDate from = last.isBefore(start) ? start : last;
        return Math.max(0, ChronoUnit.DAYS.between(from, day));
    }

    /** His match fitness on {@code day}, 0..100 (100 = played lately). */
    public static double of(Player p, LocalDate day) {
        long days = daysWithoutGame(p, day);
        if (days <= SHARP_DAYS) {
            return 100;
        }
        return Math.max(FLOOR, 100 - RUST_PER_DAY * (days - SHARP_DAYS));
    }

    /** The condition a match costs him, as a factor of the usual cost (1 when match fit, up to 1 + RUST_COST). */
    public static double matchCostFactor(Player p, LocalDate day) {
        double rust = (100 - of(p, day)) / (100 - FLOOR);
        return 1 + RUST_COST * Math.max(0, Math.min(1, rust));
    }

    /** He played a match on {@code day}. */
    public static void played(Player p, LocalDate day) {
        if (p != null && day != null) {
            p.setLastGameOn(day.atStartOfDay());
        }
    }

    /** the bundle key of the word for a match fitness of 0..100 */
    public static String wordKey(double value) {
        return WORDS[PerceptionStars.band(value, CUTS) - 1];
    }

    /** D46: match fitness as exact stars on its words' cuts */
    public static PerceptionStars.Rating stars(double value) {
        return PerceptionStars.onScale(value, CUTS);
    }
}

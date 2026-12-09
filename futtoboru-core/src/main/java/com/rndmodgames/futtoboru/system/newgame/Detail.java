package com.rndmodgames.futtoboru.system.newgame;

import java.util.Locale;
import java.util.Map;

import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * LD-01 (docs/design/LEAGUE_DETAIL.md section 3.1, D73): how much of a league level the world simulates, one of six
 * words from Full (every match on the career's engine) down to Off (not in the world), with 1-5 stars of how much is
 * simulated (D46; Off has none). The second dial, playable, needs {@link #QUICK} or {@link #FULL}
 * ({@link #canBePlayable()}).
 *
 * <p>{@link #parse} reads the words and the old names a data file may still hold: {@code L2} = Full, {@code L1} =
 * Squads, {@code L0} = Scores (the foreign manifest of WORLD_1965 section 5.3) and {@code digest} = Scores
 * (COMPETITIONS_V2 section 3). Nothing in play reads it yet.
 */
public enum Detail {

    /** every match on the career's engine, every D31 system */
    FULL("full", 5),
    /** as Full, but a match nobody watches uses the instant result; no match logs */
    QUICK("quick", 4),
    /** seeded table from squad strength; men saved, no letters, a wealth band */
    SQUADS("squads", 3),
    /** a pure function of seed + league + year (today's ForeignLeagues) */
    SCORES("scores", 2),
    /** no season runs; clubs exist as names */
    NAMES("names", 1),
    /** not in the world; its history rows stay readable */
    OFF("off", 0);

    /** the old names (lower case) and the word each reads as */
    private static final Map<String, Detail> ALIASES = Map.of("l2", FULL, "l1", SQUADS, "l0", SCORES, "digest", SCORES);

    private final String id;
    private final int stars;

    Detail(String id, int stars) {
        this.id = id;
        this.stars = stars;
    }

    /** @return the data id ({@code full}, {@code quick}, ...) */
    public String id() {
        return id;
    }

    /** @return 0..5 stars of how much is simulated (Off 0) */
    public int stars() {
        return stars;
    }

    /** @return the stars as a rating everyone sees alike (the data, not an observer) */
    public PerceptionStars.Rating rating() {
        return PerceptionStars.whole(stars);
    }

    /** @return the bundle key of the word: {@code league_detail_full} ... */
    public String wordKey() {
        return "league_detail_" + id;
    }

    /** @return the bundle key of the one "why" line: {@code league_detail_full_why} ... */
    public String whyKey() {
        return wordKey() + "_why";
    }

    /** @return true when a level at this detail may be managed (playable needs Quick or Full) */
    public boolean canBePlayable() {
        return this == FULL || this == QUICK;
    }

    /** @return the detail of a word or an old name ({@code L0}, {@code L1}, {@code L2}, {@code digest}), any case; null when unknown */
    public static Detail parse(String text) {
        if (text == null) {
            return null;
        }
        String key = text.trim().toLowerCase(Locale.ROOT);
        for (Detail d : values()) {
            if (d.id.equals(key)) {
                return d;
            }
        }
        return ALIASES.get(key);
    }

    /** @return true when the text is an old name, not one of the six words */
    public static boolean isAlias(String text) {
        return text != null && ALIASES.containsKey(text.trim().toLowerCase(Locale.ROOT));
    }
}

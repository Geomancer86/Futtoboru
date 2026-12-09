package com.rndmodgames.futtoboru.engine.schedule;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.fans.Derbies;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SCHED-TAGS (playtest QoL): the standing "at a glance" marks a fixture can carry on the schedule, the calendar and the
 * home next-match widget, so the player spots the big matches. One shared, head-less classifier (no libGDX) used by
 * every screen that shows it; display only, it changes nothing in the game.
 *
 * <p>DERBY is a fixture between two listed local rivals ({@link Derbies}, RIV-01: {@code rivals} in {@code clubs.json},
 * which is the same-locality signal the data holds). CUP is a cup-competition tie ({@link Match#CUP_MATCH}): not a
 * league game, a friendly, or a divisional test match. A fixture may be both (a local derby drawn in the FA Cup), so a
 * fixture's tags are a (possibly empty) list, DERBY before CUP.
 *
 * <p>CONT-07: CONTINENTAL is a tie of a cross-border club competition ({@link Match#isContinental()}, stamped on the
 * fixture when it is made); it takes the place of CUP, so a European Cup tie never reads as a domestic cup tie.
 */
public final class FixtureTags {

    /** A mark a fixture can carry, with its word (a bundle key) and theme colour token for the badge. */
    public enum Tag {
        DERBY("fixture_tag_derby", "category.derby"),
        CUP("fixture_tag_cup", "category.cup"),
        CONTINENTAL("fixture_tag_continental", "category.continental");

        private final String wordKey;
        private final String colorToken;

        Tag(String wordKey, String colorToken) {
            this.wordKey = wordKey;
            this.colorToken = colorToken;
        }

        /** @return the bundle key of the badge word ("Derby", "Cup") */
        public String wordKey() {
            return wordKey;
        }

        /** @return the theme colour token of the badge swatch and word */
        public String colorToken() {
            return colorToken;
        }
    }

    private FixtureTags() {
    }

    /**
     * True for a domestic cup-competition tie: match type {@link Match#CUP_MATCH}, not a league game, friendly, test
     * match or continental tie (CONT-07).
     */
    public static boolean isCup(Match match) {
        return match != null && match.getMatchType() != null && match.getMatchType() == Match.CUP_MATCH
                && !match.isTestMatch() && !match.isContinental();
    }

    /** CONT-07: true for a tie of a continental club competition (European Cup, Cup Winners' Cup, Libertadores). */
    public static boolean isContinental(Match match) {
        return match != null && match.isContinental();
    }

    /**
     * True when the fixture is a derby: its two clubs (looked up in the save) are listed rivals. Clubs without a data
     * id (hand-built in tests, generated sides) can hold no rivals, so they are no derby and the database is not read.
     */
    public static boolean isDerby(SaveGame game, Match match) {
        if (game == null || match == null) {
            return false;
        }
        Club home = game.getClubById(match.getHomeClubId());
        Club away = game.getClubById(match.getAwayClubId());
        if (home == null || away == null || home.getDataId() == null || away.getDataId() == null) {
            return false;
        }
        return Derbies.isDerby(home, away);
    }

    /** As {@link #isDerby(SaveGame, Match)}, looking the clubs up in the database (screens without a save). */
    public static boolean isDerby(Match match) {
        return Derbies.isDerby(match);
    }

    /**
     * CONT-08: true for a continental tie, the match's own kind first, else the kind of its competition in the save
     * (a tie made before its kind was stamped).
     */
    public static boolean isContinental(SaveGame game, Match match) {
        return isContinental(match) || (match != null && game != null
                && com.rndmodgames.futtoboru.engine.temporal.ContinentalCalendar.competitionOf(game,
                        match.getCompetitionId()) != null);
    }

    /** The fixture's tags (DERBY, then CUP or CONTINENTAL), reading the clubs from the save. Never null. */
    public static List<Tag> of(SaveGame game, Match match) {
        boolean continental = isContinental(game, match);
        return build(isDerby(game, match), isCup(match) && !continental, continental);
    }

    /** The fixture's tags, looking the clubs up in the database (screens without a save). Never null. */
    public static List<Tag> of(Match match) {
        return build(isDerby(match), isCup(match), isContinental(match));
    }

    private static List<Tag> build(boolean derby, boolean cup, boolean continental) {
        List<Tag> tags = new ArrayList<>(2);
        if (derby) {
            tags.add(Tag.DERBY);
        }
        if (cup) {
            tags.add(Tag.CUP);
        }
        if (continental) {
            tags.add(Tag.CONTINENTAL);
        }
        return tags;
    }
}

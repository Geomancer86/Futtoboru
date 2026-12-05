package com.rndmodgames.futtoboru.engine.records;

import com.rndmodgames.futtoboru.data.CareerRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * AN-02: the secretary's career record. Each call counts one event for the player's club only (an AI club's secretary
 * has no record to show): a season served, a cup won, a man signed, a dismissal.
 */
public final class Career {

    private Career() {
    }

    private static boolean mine(SaveGame game, Club club) {
        return game != null && club != null && club.getId() != null && game.getCurrentClub() != null
                && club.getId().equals(game.getCurrentClub().getId());
    }

    /** A season at the club ended with the annual meeting. */
    public static void seasonServed(SaveGame game, Club club) {
        if (mine(game, club)) {
            CareerRecord c = game.careerRecord();
            c.setSeasons(c.getSeasons() + 1);
            if (com.rndmodgames.futtoboru.system.newgame.RpgPicks.fifthSeason(c.getSeasons())) {
                com.rndmodgames.futtoboru.system.newgame.RpgPicks.milestone(game, "seasons"); // DIFF-04
            }
        }
    }

    /** The club won a cup. */
    public static void cupWon(SaveGame game, Club club) {
        if (mine(game, club)) {
            CareerRecord c = game.careerRecord();
            c.setCups(c.getCups() + 1);
            com.rndmodgames.futtoboru.system.newgame.RpgPicks.milestone(game, "cup"); // DIFF-04
        }
    }

    /** A man joined the club (his signing, the committee's or the proposal's). */
    public static void manSigned(SaveGame game, Club club) {
        if (mine(game, club)) {
            CareerRecord c = game.careerRecord();
            c.setMenSigned(c.getMenSigned() + 1);
        }
    }

    /** The club let him go (a dismissal, or no terms at the meeting): each club is named once. */
    public static void dismissed(SaveGame game, Club club) {
        if (mine(game, club)) {
            CareerRecord c = game.careerRecord();
            if (!c.getDismissedBy().contains(club.getId())) {
                c.getDismissedBy().add(club.getId());
            }
        }
    }
}

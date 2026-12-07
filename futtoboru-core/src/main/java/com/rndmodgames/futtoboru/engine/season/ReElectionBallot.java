package com.rndmodgames.futtoboru.engine.season;

import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ER66-07: the player's club as a voting member at the League's annual meeting (from the post-war seasons). The
 * secretary may back one candidate by letter; his vote then goes to that club first and the rest of his choices are
 * drawn as the committee's would be. No answer: the committee votes as every other member does (said in the letter).
 */
public final class ReElectionBallot {

    /** The seasons from which the member's ballot letter is sent (the post-war League, ER66). */
    public static final int FROM_SEASON_YEAR = 1946;

    private ReElectionBallot() {
    }

    /** @return the vote whose ballot letter this is, or null */
    public static ReElection voteOfLetter(SaveGame game, Message letter) {
        if (game == null || letter == null || letter.getId() == null) {
            return null;
        }
        for (League league : Leagues.all(game)) {
            if (league == null || league.getEditions() == null) {
                continue;
            }
            for (CompetitionEdition e : league.getEditions()) {
                ReElection vote = e != null ? e.getReElection() : null;
                if (vote != null && letter.getId().equals(vote.getOwnBallotLetterId())) {
                    return vote;
                }
            }
        }
        return null;
    }

    /** @return true while the letter waits for the secretary's choice */
    public static boolean canAnswer(SaveGame game, Message letter) {
        ReElection vote = voteOfLetter(game, letter);
        return vote != null && !vote.isHeld() && !vote.isOwnBallotDone();
    }

    /** @return true when the letter needs nothing more */
    public static boolean answered(SaveGame game, Message letter) {
        return !canAnswer(game, letter);
    }

    /**
     * Backs a candidate ({@code clubId}) or, with null, leaves the vote to the committee. Final.
     *
     * @return true when recorded
     */
    public static boolean answer(SaveGame game, Message letter, Long clubId) {
        if (!canAnswer(game, letter)) {
            return false;
        }
        ReElection vote = voteOfLetter(game, letter);
        if (clubId != null && !vote.candidates().contains(clubId)) {
            return false;
        }
        vote.setOwnBackedId(clubId);
        vote.setOwnBallotDone(true);
        return true;
    }
}

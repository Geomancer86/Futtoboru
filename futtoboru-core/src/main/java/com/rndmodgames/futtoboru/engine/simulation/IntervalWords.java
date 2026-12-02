package com.rndmodgames.futtoboru.engine.simulation;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.IntervalWord;
import com.rndmodgames.futtoboru.data.StandingOrder;
import com.rndmodgames.futtoboru.data.TeamSheet;

/**
 * MATCH-02: who says which word at the change of ends, pure and without draws (D31: one function for every club).
 * The secretary's side says the word he chose at the interval, or else his captain applies the standing order on the
 * sheet ({@link StandingOrder#resolve}); an AI side's captain reads the score ({@link #aiWord}): behind, he throws men
 * forward; ahead, he keeps it tight; level, he says nothing (the two meet halfway, so the goals a game stay inside the
 * CAL-00 bands). The rule is a <b>placeholder</b> (D30).
 */
public final class IntervalWords {

    private IntervalWords() {
    }

    /** Every side an AI captain (the calibration sample with AI words on). */
    public static final IntervalHook AI = hook(null, null);

    /**
     * The word an AI captain says at the change.
     *
     * @param goalsFor     his side's goals at half time
     * @param goalsAgainst the other side's
     * @return the word, or null (nothing said: level)
     */
    public static IntervalWord aiWord(int goalsFor, int goalsAgainst) {
        int lead = goalsFor - goalsAgainst;
        if (lead < 0) {
            return IntervalWord.ATTACK;
        }
        return lead > 0 ? IntervalWord.TIGHT : null;
    }

    /**
     * The word one side carries into the second half.
     *
     * @param state        the match at the change of ends
     * @param home         the home side, else the away side
     * @param playerClubId the secretary's club (null: every side is an AI side)
     * @param said         the word the secretary chose at the interval for his side, null to leave it to the standing
     *                     order
     */
    public static IntervalWord wordFor(HalfTime state, boolean home, Long playerClubId, IntervalWord said) {
        int goalsFor = home ? state.homeGoals() : state.awayGoals();
        int goalsAgainst = home ? state.awayGoals() : state.homeGoals();
        Club club = home ? state.fixture().home() : state.fixture().away();
        if (playerClubId != null && club != null && playerClubId.equals(club.getId())) {
            if (said != null) {
                return said;
            }
            TeamSheet sheet = home ? state.fixture().homeSheet() : state.fixture().awaySheet();
            return sheet != null ? sheet.getStandingOrder().resolve(goalsFor, goalsAgainst) : null;
        }
        return aiWord(goalsFor, goalsAgainst);
    }

    /**
     * The hook of the game's instant result: both sides' words by {@link #wordFor}.
     *
     * @param playerClubId the secretary's club, null when he has none (all sides AI)
     * @param said         the word he chose at the interval, null for his standing order
     */
    public static IntervalHook hook(Long playerClubId, IntervalWord said) {
        return state -> new IntervalDecisions(wordFor(state, true, playerClubId, said),
                wordFor(state, false, playerClubId, said));
    }

    /**
     * MATCH-02: did the word work, for the captain's full-time line. Keep it tight works when nothing was let in after
     * the change; Go at them when the side won the second half; Steady on when it did not lose it.
     *
     * @return true / false, or null when there is nothing to say (no word, Say nothing)
     */
    public static Boolean worked(IntervalWord word, int secondFor, int secondAgainst) {
        if (word == null) {
            return null;
        }
        return switch (word) {
            case TIGHT -> secondAgainst == 0;
            case ATTACK -> secondFor > secondAgainst;
            case STEADY -> secondFor >= secondAgainst;
            case SILENT -> null;
        };
    }
}

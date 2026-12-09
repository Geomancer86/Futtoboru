package com.rndmodgames.futtoboru.system.newgame;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.engine.season.FoundingRule;

/**
 * ALL-01f2: which clubs of the New career club step are asked to found the Football Alliance (ALLIANCE.md §3, Q1 A).
 * The club set comes from the founding rule's invitation list (game data or {@code rules/football-alliance.json}), never
 * from a list here. An era-true hint, not a promise: the invitation still follows the rule in the running game.
 */
public final class CombinationClubs {

    /** bundle key of the short tag */
    public static final String TAG_KEY = "newcareer_club_combination_tag";
    /** bundle key of the one-line "why" */
    public static final String WHY_KEY = "newcareer_club_combination_why";

    private CombinationClubs() {
    }

    /**
     * @param clubDataId the club's data id (may be null)
     * @param seasonStart the day the career starts (may be null)
     * @param rule the Alliance founding rule (may be null: no founding)
     * @return true when the club is on the invitation list and the career starts before the founding day
     */
    public static boolean isCombinationClub(String clubDataId, LocalDate seasonStart, FoundingRule rule) {
        return clubDataId != null && seasonStart != null && rule != null && seasonStart.isBefore(rule.from())
                && rule.invitations().contains(clubDataId);
    }
}

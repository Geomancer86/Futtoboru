package com.rndmodgames.futtoboru.system.data;

/**
 * GD-PACK (VAL-03): a cup edition's entry rule from the season pack ({@code format}): how many qualifying rounds, the
 * clubs of the first round proper, and who skips the qualifying rounds.
 *
 * @param qualifyingRounds rounds before the first round proper (0-10)
 * @param properClubs clubs in the first round proper (a power of two)
 * @param exemptRule how the exempt are found ({@code previous-run}: those that reached {@code exemptRound} last season)
 * @param exemptRound the round whose reaching exempts a club, e.g. {@code R2}
 * @param plusLeague the League's clubs are exempt too
 * @param exemptCount how many clubs are exempt
 * @param confidence the grade of the exempt rule (a {@code placeholder} is D30)
 */
public record CupFormat(int qualifyingRounds, int properClubs, String exemptRule, String exemptRound,
        boolean plusLeague, int exemptCount, String confidence) {
}

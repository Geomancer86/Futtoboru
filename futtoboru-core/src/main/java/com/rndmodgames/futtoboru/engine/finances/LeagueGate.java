package com.rndmodgames.futtoboru.engine.finances;

import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.fans.Supporters;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ALL-01e: the crowd a league match draws, by its league. A Football League match sells the ground (1.0); a match of
 * the league below it (the Alliance) draws {@link #ALLIANCE_CROWD} of that, still more than a friendly (economy.json
 * {@code friendlyCrowd} 0.2-0.6, capped at the club's local following). The same share for every club and every
 * path that counts a gate: the day's ticket sale ({@code MatchScheduler}), the gate book's forecast
 * ({@link GateBook#forecast}), the reported crowd ({@code MatchSimulator}) and the committee's means
 * ({@code StartingTerms.meansOf}).
 */
public final class LeagueGate {

    /**
     * Share of a League match's sale an Alliance match draws (placeholder, D30: no Alliance average found; Newton
     * Heath's 1889-90 Alliance home gates were 1,000-5,000 against a League average near 5,500, ALLIANCE.md §1).
     */
    public static final double ALLIANCE_CROWD = 0.7;

    private LeagueGate() {
    }

    /** @return the share of a full sale {@code match} draws: {@link #ALLIANCE_CROWD} for another league's match, else 1.0 */
    public static double crowdFactor(SaveGame game, Match match) {
        // FAN-02: the home crowd's mood scales every match's sale, in a modest band
        double mood = match != null && game != null && match.getHomeClubId() != null
                ? Supporters.crowdFactor(game.getClubById(match.getHomeClubId())) : 1.0;
        if (match == null || match.getMatchType() == null || match.getMatchType() != Match.LEAGUE_MATCH) {
            return mood;
        }
        return mood * (isOtherLeague(game, Leagues.ofMatchCompetition(game, match.getCompetitionId()))
                ? ALLIANCE_CROWD : 1.0);
    }

    /** @return the share a home league match of a club in {@code league} draws (the committee's means) */
    public static double crowdFactor(SaveGame game, League league) {
        return isOtherLeague(game, league) ? ALLIANCE_CROWD : 1.0;
    }

    private static boolean isOtherLeague(SaveGame game, League league) {
        return league != null && !Leagues.isTopOf(game, league, Leagues.legacyPyramid());
    }
}

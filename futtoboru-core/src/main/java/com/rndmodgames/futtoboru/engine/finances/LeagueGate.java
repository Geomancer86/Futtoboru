package com.rndmodgames.futtoboru.engine.finances;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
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
        double lift = nationalStageLift(game, match);
        double members = membersShare(game, match);
        if (members > 0) {
            return mood * members * lift; // CAL-GATE65b: the club's own pull, not the ground's share
        }
        return mood * lift * (isOtherLeague(game, Leagues.ofMatchCompetition(game, match.getCompetitionId()))
                ? ALLIANCE_CROWD : 1.0);
    }

    /** NAC67-31 (placeholder, D30): a national stage draws this much more than the club's own Regional crowd */
    public static final double NATIONAL_STAGE_LIFT = 1.5;

    /**
     * NAC67-31: the lift on a home match of a competition that is not the club's own league, for a club whose own is a
     * regional league or none (an interior club in the Nacional): the whole country comes to see it. 1.0 otherwise. The
     * ground's capacity still caps the gate; no sourced gate passes through here.
     */
    static double nationalStageLift(SaveGame game, Match match) {
        Club home = game != null && match.getHomeClubId() != null ? game.getClubById(match.getHomeClubId()) : null;
        if (home == null || match.getCompetitionId() == null) {
            return 1.0;
        }
        League own = home.getCurrentLeague() != null ? home.getCurrentLeague() : Leagues.of(game, home); // the league that lists it (an Alliance member is in a league)
        if (own != null && com.rndmodgames.futtoboru.engine.temporal.FriendlyReach.regionOf(home) == null) {
            return 1.0; // a club of a national league: its own crowd stands
        }
        if (own != null && (match.getCompetitionId().equals(Leagues.competitionIdOf(game, own))
                || match.getCompetitionId().equals(own.getId()))) {
            return 1.0; // its own regional league
        }
        return NATIONAL_STAGE_LIFT;
    }

    /**
     * CAL-GATE65b: from a season whose economy row carries a League crowd curve ({@code economy.json}
     * {@code leagueCrowdScale}, {@code leagueCrowdPull}, {@code leagueCrowdLevels}; 1965-66 on), a League match draws
     * the crowd of the home club's own members' money ({@link Club#getSubscriptions()}: the bigger the following, the
     * bigger the gate) and its division's level, not a share of its ground. Returned as the factor on the day's sale
     * that makes the week's expected sale ({@link GateBook#SELLING_DAYS} days drawn evenly between the day's minimum
     * and maximum) come to that crowd; the ground still caps it. 0 (no curve, no members' money, no ground): the
     * older rule stands, so the 1888 era moves no number.
     */
    static double membersShare(SaveGame game, Match match) {
        Club home = game != null && match.getHomeClubId() != null ? game.getClubById(match.getHomeClubId()) : null;
        if (home == null || home.getSubscriptions() == null || home.getStadium() == null
                || home.getStadium().getCapacity() == null || home.getStadium().getCapacity() <= 0
                || match.getMatchDateTime() == null) {
            return 0;
        }
        ClubEconomy economy = ClubEconomies.of(game, home, match.getMatchDateTime().toLocalDate());
        League league = Leagues.ofMatchCompetition(game, match.getCompetitionId());
        double crowd = economy.leagueCrowd(home.getSubscriptions(),
                Leagues.effectiveLevelOf(game, league != null ? league : Leagues.of(game, home)));
        if (crowd <= 0) {
            return 0;
        }
        return crowd / expectedSale(home.getStadium().getCapacity());
    }

    /**
     * ECO88-01: the crowd a League match's sale brings at a full share on a ground of {@code capacity}: {@link
     * GateBook#SELLING_DAYS} days drawn evenly between the day's least ({@link #SALE_MIN_PER_DAY}) and most (a seventh of
     * the ground), as {@code MatchScheduler} sells; never above the ground. The committee's means reckon the League gate
     * on it ({@code StartingTerms}), so they plan on the crowd the books take (about 58% of a 10,000 ground).
     */
    public static double expectedSale(int capacity) {
        return Math.min(capacity, GateBook.SELLING_DAYS / 2.0 * (SALE_MIN_PER_DAY + capacity / 7.0));
    }

    /** the least a League match sells a day at a full share ({@code MatchScheduler}, {@link GateBook#forecast}) */
    static final int SALE_MIN_PER_DAY = 20;

    /** @return the share a home league match of a club in {@code league} draws (the committee's means) */
    public static double crowdFactor(SaveGame game, League league) {
        return isOtherLeague(game, league) ? ALLIANCE_CROWD : 1.0;
    }

    private static boolean isOtherLeague(SaveGame game, League league) {
        return league != null && !Leagues.isTopOf(game, league, Leagues.legacyPyramid());
    }
}

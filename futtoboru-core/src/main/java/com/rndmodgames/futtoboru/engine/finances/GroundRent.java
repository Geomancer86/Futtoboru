package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.StartingTerms;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ALL-01e (D31): a tenant's ground rent is what its gates can bear. A landlord let a ground for a rent its football
 * tenant could pay out of the season's takings; most rents in the data are game estimates (grounds.json), and one of
 * them (Olive Grove, £200 a year) is more than a club outside the League takes at its friendlies (capped at its local
 * following, economy.json), which left a frugal club with no paid men in debt for good (FIX-AIMONEY). So the rent a
 * club pays is the data rent, at most {@link #RENT_SHARE} of what its ground can be expected to take in a season:
 * its league home games (an Alliance match at {@link LeagueGate#ALLIANCE_CROWD}), {@link #FRIENDLY_HOME_DATES} home
 * friendlies at its friendly crowd, each at {@link StartingTerms#MEAN_FILL}, plus its members' subscriptions. The cap
 * never binds a League club in the data (its League gates are far above its rent); it binds a big ground outside the
 * League, until it joins a league. The same rule for every club (D31).
 */
public final class GroundRent {

    /** the most of its expected takings a club pays in rent (placeholder, D30) */
    public static final double RENT_SHARE = 0.4;
    /** the home friendlies a season the rent is reckoned on (placeholder, D30: about one Saturday in three) */
    public static final int FRIENDLY_HOME_DATES = 12;

    private static final double PENCE_PER_POUND = 240.0;

    private GroundRent() {
    }

    /** @return the rent the club pays a year for its ground on {@code day}: none for an owner or a free ground */
    public static BigDecimal annual(SaveGame game, Club club, LocalDate day) {
        Stadium ground = club != null ? club.getStadium() : null;
        if (ground == null || ground.isOwned() || ground.getAnnualRent() == null
                || ground.getAnnualRent().signum() <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal bearable = bearable(game, club, day);
        return bearable != null ? ground.getAnnualRent().min(bearable) : ground.getAnnualRent();
    }

    /** @return {@link #RENT_SHARE} of the season's expected takings, or null without a ground size or a day */
    static BigDecimal bearable(SaveGame game, Club club, LocalDate day) {
        BigDecimal takings = expectedTakings(game, club, day);
        return takings == null ? null
                : takings.multiply(BigDecimal.valueOf(RENT_SHARE)).setScale(2, RoundingMode.HALF_UP);
    }

    /** @return what the club's ground can be expected to take in a season (pounds), or null without a size or day */
    static BigDecimal expectedTakings(SaveGame game, Club club, LocalDate day) {
        if (club == null || day == null || club.getStadium() == null || club.getStadium().getCapacity() == null) {
            return null;
        }
        int capacity = club.getStadium().getCapacity();
        ClubEconomy economy = ClubEconomies.of(game, club, day);
        double crowd = 1.0;
        int homeGames = 0;
        League league = Leagues.of(game, club);
        if (league != null && league.getLeagueClubs() != null) {
            homeGames = Math.max(0, league.getLeagueClubs().size() - 1);
            crowd = LeagueGate.crowdFactor(game, league);
        } else if (!Leagues.formed(game, Leagues.legacyPyramid())) { // the League not formed yet: the data season's clubs
            java.util.Collection<String> clubs = DatabaseLoader.getInstance()
                    .getSeasonLeagueClubs(ContractCalendar.seasonOf(club, day));
            homeGames = club.getDataId() != null && clubs.contains(club.getDataId()) ? clubs.size() - 1 : 0;
        }
        double friendlyCrowd = capacity * economy.getFriendlyCrowd();
        if (economy.getFriendlyCrowdMax() > 0) {
            friendlyCrowd = Math.min(friendlyCrowd, economy.getFriendlyCrowdMax());
        }
        double pence = homeGames * capacity * crowd * StartingTerms.MEAN_FILL * GatePrice.leaguePence(club, economy, day)
                + FRIENDLY_HOME_DATES * friendlyCrowd * StartingTerms.MEAN_FILL
                        * economy.admissionPence(com.rndmodgames.futtoboru.data.Match.FRIENDLY_MATCH);
        BigDecimal subscriptions = economy.getSubscriptions() != null ? economy.getSubscriptions() : BigDecimal.ZERO;
        return BigDecimal.valueOf(pence / PENCE_PER_POUND).add(subscriptions).setScale(2, RoundingMode.HALF_UP);
    }
}

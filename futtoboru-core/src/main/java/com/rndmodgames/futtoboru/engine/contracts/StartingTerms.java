package com.rndmodgames.futtoboru.engine.contracts;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;

/**
 * FIX-STOKE: the engagements a club starts the game with fit its means, as its committee would have made them.
 *
 * <p>A squad in the data lists every man who played that season, reserves and lent men included (Stoke's 32: eleven
 * reserves who played the Warwick County cup tie and two Preston men lent for one game, docs/data/history/clubs/
 * stoke.md). A committee paid its first-team squad, not every name in the season's stats: the men beyond the best
 * {@link ContractBand#getSquadSize()} (by ability, ties by id) are on amateur terms (expenses only).
 *
 * <p>A League club pays its professionals no more than {@link #WAGE_SHARE} of what its ground can take: the League
 * home games at {@link #MEAN_FILL} of the capacity (the instant result's gate is 60-90% of it) at the League admission,
 * plus the members' subscriptions, spread over the playing weeks. Above it every professional's wage and summer pay
 * are cut by the same share, never below {@link #MIN_WAGE_SHILLINGS}: a small ground's club paid less than the band
 * sourced at Everton (Stoke's men won a rise to five shillings a week, Albion's earned about ten, docs/data/history/
 * clubs/stoke.md and west-bromwich-albion.md). Placeholder rule (D30): by 1894 over 70% of gross receipts went on
 * wages, outfits and travel (docs/data/history/RECRUITMENT_1888-1900.md 4.4), so wages alone take a little less.
 */
public final class StartingTerms {

    /** share of the expected receipts a committee spends on professionals' wages (placeholder, D30) */
    public static final double WAGE_SHARE = 0.6;
    /** the mean gate as a share of the ground (MatchSimulator: 60-90%) */
    public static final double MEAN_FILL = 0.75;
    /** the lowest season wage a cut leaves a professional (Stoke's five shillings) */
    public static final int MIN_WAGE_SHILLINGS = 5;

    private static final BigDecimal PENCE_PER_POUND = BigDecimal.valueOf(240);

    private StartingTerms() {
    }

    /**
     * Fits a loaded club's engagements to its means: reserves beyond the band's squad size go on amateur terms, then
     * a League club's professional wages are cut to what its gates carry.
     *
     * @param homeGames the League home games of its season (0 for a club outside the League: no wage cut)
     * @return the club's playing-season wage bill afterwards (pounds a week)
     */
    public static BigDecimal fit(Club club, ContractBand band, ClubEconomy economy, int homeGames) {
        if (club == null || band == null) {
            return BigDecimal.ZERO;
        }
        reservesOnExpenses(club, band);
        if (homeGames > 0 && economy != null && club.getStadium() != null && club.getStadium().getCapacity() != null) {
            cutToMeans(club, weeklyMeans(club.getStadium().getCapacity(), economy, homeGames));
        }
        return ContractTerms.wageBill(club, false);
    }

    /** The men beyond the band's squad size (the weakest) on amateur terms. */
    static void reservesOnExpenses(Club club, ContractBand band) {
        List<Player> ranked = new ArrayList<>(club.getPlayers());
        if (ranked.size() <= band.getSquadSize()) {
            return;
        }
        ranked.sort(Comparator.comparingDouble((Player p) -> -ContractTerms.ability(p))
                .thenComparing(Player::getId, Comparator.nullsLast(Comparator.naturalOrder())));
        for (Player p : ranked.subList(band.getSquadSize(), ranked.size())) {
            PlayerContract c = club.getContractForPlayer(p.getId());
            if (c == null || c.isAmateur()) {
                continue;
            }
            c.setContractType(ContractType.AMATEUR);
            c.setWeeklyWage(BigDecimal.ZERO);
            c.setSummerWage(BigDecimal.ZERO);
            c.setWeeklyExpenses(band.getAmateurExpenses());
        }
    }

    /** What a club may pay its professionals a playing week: {@link #WAGE_SHARE} of its expected receipts */
    static BigDecimal weeklyMeans(int capacity, ClubEconomy economy, int homeGames) {
        BigDecimal gates = BigDecimal.valueOf(homeGames * capacity * MEAN_FILL * economy.getLeagueAdmissionPence())
                .divide(PENCE_PER_POUND, 4, RoundingMode.HALF_UP);
        BigDecimal receipts = gates.add(economy.getSubscriptions());
        return receipts.multiply(BigDecimal.valueOf(WAGE_SHARE))
                .divide(BigDecimal.valueOf(ContractCalendar.SEASON_WEEKS), 2, RoundingMode.HALF_UP);
    }

    /** Every professional's wage and summer pay times the share that brings their bill within {@code means}. */
    static void cutToMeans(Club club, BigDecimal means) {
        BigDecimal pros = BigDecimal.ZERO;
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c != null && !c.isAmateur() && c.getWeeklyWage() != null) {
                pros = pros.add(c.getWeeklyWage());
            }
        }
        BigDecimal amateurs = ContractTerms.wageBill(club, false).subtract(pros);
        BigDecimal room = means.subtract(amateurs);
        if (pros.signum() <= 0 || pros.compareTo(room) <= 0) {
            return;
        }
        double share = Math.max(0, room.doubleValue()) / pros.doubleValue();
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c == null || c.isAmateur() || c.getWeeklyWage() == null || c.getWeeklyWage().signum() <= 0) {
                continue;
            }
            int wage = Math.max(MIN_WAGE_SHILLINGS,
                    (int) Math.round(ContractBand.shillings(c.getWeeklyWage()) * share));
            c.setWeeklyWage(ContractBand.ofShillings(wage));
            if (c.getSummerWage() != null && c.getSummerWage().signum() > 0) {
                int summer = Math.max(1, (int) Math.round(ContractBand.shillings(c.getSummerWage()) * share));
                c.setSummerWage(ContractBand.ofShillings(Math.min(summer, wage - 1))); // summer pay stays lower
            }
        }
    }
}

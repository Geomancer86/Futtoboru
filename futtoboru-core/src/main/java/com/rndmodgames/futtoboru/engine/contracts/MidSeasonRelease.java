package com.rndmodgames.futtoboru.engine.contracts;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.finances.BudgetManager;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateSources;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SQD-01: a club lets a man go outside the 16-30 April window. The engagement ends and the club pays him up to the
 * end of the month (D30: placeholder rule; a week's pay at least, the summer pay in the close season, an amateur's
 * expenses are not a wage). He leaves the squad and the books ({@link ContractManager#leave}) and joins the men any
 * club may approach: the free agents and his old region's candidates, under the usual registration rules (R-07: his
 * pending registration lapses; any club that signs him later as a professional needs the FA Council's consent for a
 * second registration in the season, an amateur needs none: {@code recruitment/rules.json}). No club goes under {@link #MIN_MEN} men.
 * <p>
 * The player's club asks first ({@link #payUpPence}, {@link CandidateSources#canAfford}, BUG-06). An AI club at debt
 * level 2 or 3 releases its least-picked man by the same {@link #release} (D31), at most one man a month.
 */
public final class MidSeasonRelease {

    /** a club never goes under this many men */
    public static final int MIN_MEN = 11;
    /** an AI club in this much debt (BudgetManager.debtLevel) lets a man go */
    public static final int AI_DEBT_LEVEL = 2;
    private static final BigDecimal PENCE_A_POUND = BigDecimal.valueOf(240);
    private static final int DAYS_A_WEEK = 7;

    private MidSeasonRelease() {
    }

    /**
     * @return what he is paid on the day he is released, in pence of his club's money (ECO-11: his terms are in it):
     *         the weeks left in the month (a week at least) of his wage, the summer pay in the close season; 0 for an
     *         amateur
     */
    public static int payUpPence(PlayerContract c, LocalDate today) {
        return payUpPence(null, c, today);
    }

    /**
     * PLAY65-01: the same at a club: its close season on its own country's calendar, and a club paid the year round
     * ({@link ContractTerms#yearRoundPay}, a pack's stated wage bill) pays the playing wage in every month
     *
     * @param club his club (null = the career's calendar, summer pay in the close season)
     */
    public static int payUpPence(Club club, PlayerContract c, LocalDate today) {
        if (c == null || today == null || c.isAmateur()) {
            return 0;
        }
        boolean close = club != null ? ContractCalendar.isCloseSeason(club, today) : ContractCalendar.isCloseSeason(today);
        boolean summer = close && c.hasSummerPay() && !ContractTerms.yearRoundPay(club);
        BigDecimal wage = summer ? c.getSummerWage() : c.getWeeklyWage();
        int daysLeft = today.lengthOfMonth() - today.getDayOfMonth() + 1;
        int weeks = Math.max(1, (daysLeft + DAYS_A_WEEK - 1) / DAYS_A_WEEK);
        return wage.multiply(BigDecimal.valueOf(weeks)).multiply(PENCE_A_POUND).setScale(0, RoundingMode.HALF_UP).intValue();
    }

    /** @return the bundle key saying why he cannot be released now, or null when he can (money is asked separately) */
    public static String whyNot(Club club, Player p) {
        if (club == null || p == null || !ContractManager.containsSame(club.getPlayers(), p)) {
            return "release_not_ours";
        }
        if (club.getContractForPlayer(ContractManager.idOf(p)) == null) {
            return "release_no_contract";
        }
        if (club.getContractForPlayer(ContractManager.idOf(p)).isOnLoan()) {
            return "trf07_release_on_loan"; // TRF-07: a lent man goes back to his club at the season's end
        }
        if (club.getPlayers().size() <= MIN_MEN) {
            return "release_short_squad";
        }
        return null;
    }

    /**
     * Lets him go: books the pay-up, ends the engagement, puts him among the men any club may approach.
     *
     * @param checkMeans the player's club: refused when it cannot pay ({@link CandidateSources#canAfford}); an AI
     *        club in debt pays regardless
     * @return true when he was released
     */
    public static boolean release(SaveGame game, Club club, Player p, LocalDateTime now, boolean checkMeans) {
        if (game == null || now == null || whyNot(club, p) != null) {
            return false;
        }
        PlayerContract c = club.getContractForPlayer(ContractManager.idOf(p));
        int pence = payUpPence(club, c, now.toLocalDate());
        // ECO-11: the pay-up is in the club's own money; the means check reads engine pence
        BigDecimal booked = Shortlists.pounds(pence);
        if (checkMeans && !CandidateSources.canAfford(club,
                com.rndmodgames.futtoboru.engine.finances.BookMoney.enginePence(club, pence))) {
            return false;
        }
        Shortlists.pay(club, booked, now, com.rndmodgames.futtoboru.data.ClubExpenses::setAdministrativeExpenses);
        ContractManager.leave(game, club, p, c);
        if (club.getTeamSheet() != null) {
            TeamSheets.standing(club); // the standing sheet forgets him
        }
        CandidatePools.addReleased(game, club, p, now);
        return true;
    }

    /** @return how many games of the club's this season he was in the eleven for */
    public static int picks(Club club, Player p, LocalDate today) {
        if (club == null || p == null || p.getId() == null || club.getPlayedMatches() == null) {
            return 0;
        }
        LocalDate from = SeasonWindow.startOf(today, java.time.Month.AUGUST); // ARG-PLAY-2
        int n = 0;
        for (Match m : club.getPlayedMatches()) {
            if (m == null || m.getMatchDateTime() == null || m.getMatchDateTime().toLocalDate().isBefore(from)) {
                continue;
            }
            boolean home = club.getId() != null && club.getId().equals(m.getHomeClubId());
            TeamSheet sheet = home ? m.getHomeSheet() : m.getAwaySheet();
            if (sheet != null && sheet.slotOf(p.getId()) >= 0) {
                n++;
            }
        }
        return n;
    }

    /**
     * @return the man an AI club lets go: the fewest picks this season (ties: the last in the squad), one whose going
     *         leaves a side that can still be fielded; null when none
     */
    public static Player leastPicked(Club club, LocalDate today) {
        Player best = null;
        int bestPicks = Integer.MAX_VALUE;
        for (Player p : club.getPlayers()) {
            if (p == null || whyNot(club, p) != null) {
                continue;
            }
            List<Player> rest = new ArrayList<>(club.getPlayers());
            ContractManager.removeSame(rest, p);
            if (!com.rndmodgames.futtoboru.engine.team.ClubShape.canField(com.rndmodgames.futtoboru.engine.team.ClubShape.of(club), rest)) {
                continue;
            }
            int n = picks(club, p, today);
            if (n <= bestPicks) { // <= : the later man in the squad wins a tie
                best = p;
                bestPicks = n;
            }
        }
        return best;
    }

    /**
     * D31, daily: on the first Monday of a month every AI club in debt (level {@link #AI_DEBT_LEVEL} or more) with
     * more men than its band's minimum lets its least-picked man go.
     *
     * @return how many men were released
     */
    public static int aiDaily(SaveGame game, int season, LocalDateTime now) {
        LocalDate day = now.toLocalDate();
        if (day.getDayOfWeek() != DayOfWeek.MONDAY || day.getDayOfMonth() > DAYS_A_WEEK) {
            return 0;
        }
        int released = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (Shortlists.isHuman(game, club) || BudgetManager.debtLevel(club) < AI_DEBT_LEVEL || club.getPlayers()
                    .size() <= Math.max(MIN_MEN, ContractManager.bandOf(game, club, season).getMinimumSquad())) {
                continue;
            }
            Player p = leastPicked(club, day);
            if (p != null && release(game, club, p, now, false)) {
                released++;
            }
        }
        return released;
    }
}

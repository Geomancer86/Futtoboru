package com.rndmodgames.futtoboru.engine.committee;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.club.ClubStature;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.finances.GateBook;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * PRESS-01 (D60 P5): the motion for a friendly against a famous side. The committee pays the visitors a guarantee
 * (placeholder, {@link com.rndmodgames.futtoboru.engine.messages.PressRules}) and the famous club comes to the
 * club's ground on the first free Saturday after the notice. "Famous" is a club of greater stature
 * ({@link ClubStature}) than the club's own; the best known of those who are free is asked. Nothing is drawn, so an
 * AI club's motion (D31) is the same as the player's.
 */
public final class FamousFriendlies {

    /** the Saturdays looked at after the notice */
    static final int WEEKS_LOOKED_AT = 8;

    private FamousFriendlies() {
    }

    /** The visitors and the day. */
    public record Plan(Club opponent, LocalDate date) {
    }

    /** @return the famous side that can come and the Saturday, or null when none can */
    public static Plan plan(SaveGame game, Club club, LocalDateTime now, int noticeDays) {
        if (game == null || club == null || club.getId() == null || now == null || club.getStadium() == null) {
            return null;
        }
        double own = ClubStature.points(club);
        LocalDate day = now.toLocalDate().plusDays(noticeDays);
        while (day.getDayOfWeek() != DayOfWeek.SATURDAY) {
            day = day.plusDays(1);
        }
        for (int week = 0; week < WEEKS_LOOKED_AT; week++, day = day.plusDays(7)) {
            if (ContractCalendar.isCloseSeason(day) || busy(club, day)) {
                continue;
            }
            Club best = null;
            for (Club other : ContractManager.uniqueClubs(game)) {
                if (other.getId() == null || other.getId().equals(club.getId()) || other.getStadium() == null
                        || other.getPlayers() == null || other.getPlayers().size() < 11
                        || ClubStature.points(other) <= own || busy(other, day)) {
                    continue;
                }
                if (best == null || famousFirst().compare(other, best) < 0) {
                    best = other;
                }
            }
            if (best != null) {
                return new Plan(best, day);
            }
        }
        return null;
    }

    private static Comparator<Club> famousFirst() {
        return Comparator.comparingDouble((Club c) -> -ClubStature.points(c))
                .thenComparing(c -> c.getName() != null ? c.getName() : "")
                .thenComparingLong(c -> c.getId() != null ? c.getId() : 0L);
    }

    private static boolean busy(Club club, LocalDate day) {
        for (Match m : club.getScheduledMatches()) {
            if (m != null && m.getMatchDateTime() != null && m.getMatchDateTime().toLocalDate().equals(day)) {
                return true;
            }
        }
        for (Match m : club.getProposedMatches()) {
            if (m != null && m.getMatchDateTime() != null && m.getMatchDateTime().toLocalDate().equals(day)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Pays the guarantee and fixes the friendly at the club's ground (accepted; both clubs' lists).
     *
     * @return the match, or null when no famous side can come
     */
    public static Match arrange(SaveGame game, Club club, LocalDateTime now, int noticeDays, int guaranteePence) {
        Plan plan = plan(game, club, now, noticeDays);
        if (plan == null) {
            return null;
        }
        // ECO-06: the guarantee in the club's own money, as its balance is
        BigDecimal cost = com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club, Shortlists.pounds(guaranteePence));
        BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
        if (balance.compareTo(cost) < 0) {
            return null;
        }
        Match match = new Match();
        match.setId(game.getIdAllocator().nextId());
        match.setMatchType(Match.FRIENDLY_MATCH);
        match.setHomeClubId(club.getId());
        match.setAwayClubId(plan.opponent().getId());
        match.setProposeDateTime(now);
        match.setGuaranteePence(guaranteePence);
        match.setMatchDateTime(plan.date().atTime(15, 0));
        match.setIsProposed(false);
        match.setIsAccepted(true);
        GateBook.fix(game, match);
        club.getScheduledMatches().add(match);
        plan.opponent().getScheduledMatches().add(match);
        ClubExpenses e = new ClubExpenses(club.getId(), now, now, Shortlists.ONE_OFF);
        e.setOtherExpenses(cost);
        e.calculateTotal();
        club.addExpense(e);
        club.setClubBalance(balance.subtract(cost));
        club.setSeasonExpenditure(club.getSeasonExpenditure().add(cost));
        club.setMonthExpenditure(club.getMonthExpenditure().add(cost));
        return match;
    }

    /**
     * A famous friendly called off (a competition match took its day): the guarantee is handed back, its record
     * struck from the books so the balance, the season's and the month's expenditure are as before it was paid.
     */
    public static void refundGuarantee(Match match, Club host) {
        if (match == null || host == null || match.getGuaranteePence() == null || match.getGuaranteePence() <= 0
                || !host.getId().equals(match.getHomeClubId())) {
            return;
        }
        BigDecimal pounds = Shortlists.pounds(match.getGuaranteePence());
        BigDecimal cost = com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(host, pounds); // ECO-06: as it was booked
        match.setGuaranteePence(null);
        boolean struck = host.getExpensesHistory() != null && host.getExpensesHistory().removeIf(e ->
                Shortlists.ONE_OFF.equals(e.getPeriodType()) && match.getProposeDateTime() != null
                        && match.getProposeDateTime().equals(e.getPeriodStart()) && e.getOtherExpenses() != null
                        && e.getOtherExpenses().compareTo(cost) == 0 && e.getTag() == null);
        if (struck) {
            BigDecimal balance = host.getClubBalance() != null ? host.getClubBalance() : BigDecimal.ZERO;
            host.setClubBalance(balance.add(cost));
            host.setSeasonExpenditure(host.getSeasonExpenditure().subtract(cost));
            host.setMonthExpenditure(host.getMonthExpenditure().subtract(cost));
        } else {
            // already rolled into a month by a save: handed back as income
            Shortlists.receive(host, pounds, match.getMatchDateTime() != null ? match.getMatchDateTime() : LocalDateTime.now());
        }
    }
}

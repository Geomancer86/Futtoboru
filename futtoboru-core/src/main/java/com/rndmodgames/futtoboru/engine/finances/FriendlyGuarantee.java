package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * G-13: the visitors of a friendly (the player's club or an AI club) are paid by the home club: their guarantee or
 * their share of the gate, the larger ({@code ClubEconomy.visitorsTake}, by the visitors' standing, economy.json).
 * Booked once, when the match is recorded ({@code MatchResultRecorder}): the amount is kept on the match
 * ({@link Match#getGuarantee}), both clubs' balances and period totals move (an expense of the home club, income of
 * the visitors), and each club's gate entry of the match shows it.
 */
public final class FriendlyGuarantee {

    private FriendlyGuarantee() {
    }

    /**
     * Pays the visitors of a played friendly once.
     *
     * @return the amount paid, or null when nothing was booked (not a friendly, or already booked)
     */
    public static BigDecimal book(SaveGame game, Match match, Club home, Club away) {
        if (!FriendlyArranger.isFriendly(match) || match.getGuarantee() != null || home == null || away == null
                || match.getMatchDateTime() == null) {
            return null;
        }
        // FC-01a: the terms of the offer letter when there are any, else the visitors' economy figures
        BigDecimal amount = expected(game, match, home, away);
        match.setGuarantee(amount);
        com.rndmodgames.futtoboru.engine.grounds.Floodlights.bookNight(match, home); // ECO-14: a floodlit night, once
        if (amount.signum() <= 0) {
            return amount;
        }
        // ECO-06: the match keeps engine pounds; each club books them in its own money
        BigDecimal paid = BookMoney.toBooks(home, amount);
        BigDecimal got = BookMoney.toBooks(away, amount);
        home.setClubBalance(home.getClubBalance().subtract(paid));
        home.setSeasonExpenditure(home.getSeasonExpenditure().add(paid));
        home.setMonthExpenditure(home.getMonthExpenditure().add(paid));
        away.setClubBalance(away.getClubBalance().add(got));
        away.setSeasonIncome(away.getSeasonIncome().add(got));
        away.setMonthIncome(away.getMonthIncome().add(got));
        entryOf(match, home).setGuarantee(entryOf(match, home).getGuarantee().subtract(paid));
        entryOf(match, away).setGuarantee(entryOf(match, away).getGuarantee().add(got));
        Log.info(Log.ENGINE_SCHEDULING, "FriendlyGuarantee", logLine(match, home, away, paid, got));
        return amount;
    }

    /** NATARG-20: the log line names each club's sum in its own money (never pounds for a peso club). */
    static String logLine(Match match, Club home, Club away, BigDecimal paid, BigDecimal got) {
        return home.getName() + " pay " + BookMoney.text(home, paid) + " to " + away.getName() + " (who book "
                + BookMoney.text(away, got) + ") for the friendly " + match.getId();
    }

    /**
     * What the visitors of this friendly take from the gate as it stands (pounds): the offer letter's terms, else the
     * visitors' economy figures. The same figure {@link #book} pays, so the live panel shows it before it is booked.
     */
    public static BigDecimal expected(SaveGame game, Match match, Club home, Club away) {
        BigDecimal gate = match.getMatchRevenue();
        return match.getFriendlyTerms() != null ? match.getFriendlyTerms().take(gate)
                : ClubEconomies.of(game, away, match.getMatchDateTime().toLocalDate()).visitorsTake(gate, home, away);
    }

    /** The club's gate entry of the match (made when it sold no tickets for it). */
    private static MatchIncome entryOf(Match match, Club club) {
        for (MatchIncome income : club.getMatchIncomes()) {
            if (income != null && match.getId() != null && match.getId().equals(income.getMatchId())) {
                return income;
            }
        }
        LocalDateTime date = match.getMatchDateTime();
        MatchIncome income = new MatchIncome(match.getId(), club.getId(), BigDecimal.ZERO, 0, date,
                match.getMatchType());
        club.addMatchIncome(income);
        return income;
    }

    /** What the club took as visitors from matches on or after {@code from} (the Finances screen's "received"). */
    public static BigDecimal received(Club club, LocalDateTime from) {
        return sum(club, from, true);
    }

    /** What the club paid as home club for matches on or after {@code from}, as a positive amount ("paid"). */
    public static BigDecimal paid(Club club, LocalDateTime from) {
        return sum(club, from, false);
    }

    private static BigDecimal sum(Club club, LocalDateTime from, boolean received) {
        BigDecimal total = BigDecimal.ZERO;
        if (club == null || club.getMatchIncomes() == null) {
            return total;
        }
        for (MatchIncome income : club.getMatchIncomes()) {
            if (income == null || income.getMatchDate() == null || income.getMatchDate().isBefore(from)) {
                continue;
            }
            BigDecimal g = income.getGuarantee();
            if (received && g.signum() > 0) {
                total = total.add(g);
            } else if (!received && g.signum() < 0) {
                total = total.add(g.negate());
            }
        }
        return total;
    }
}

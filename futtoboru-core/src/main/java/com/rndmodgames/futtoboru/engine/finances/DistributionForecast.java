package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;

/**
 * POL-09 (D46): what the pools and television money of the League will be at season end, so the secretary can see it
 * coming before {@link LeagueDistributions#pay} books it. Only in eras where a distribution is in force for the club's
 * league, and only until this season's payment is in the books. The estimate is the last payment the club's books
 * hold under {@link LeagueDistributions#TAG} (in the club's own money, all of that day's records), else the share the
 * data's records give (a placeholder, D30). AI clubs are paid by the same {@code pay} and have no budget screen that
 * reads a forecast, so this reader serves the player's Finances screen only.
 */
public final class DistributionForecast {

    /**
     * The forecast: {@code books} in the club's own money; {@code lastYear} false = the data's share (placeholder);
     * {@code due} the day of the payment when known.
     */
    public record Forecast(BigDecimal books, boolean lastYear, LocalDate due) {
    }

    private DistributionForecast() {
    }

    /**
     * @param competitionId the data id of the club's league
     * @param season the season being played (start year)
     * @param seasonStart the first day of this season's books
     * @param due the day the League pays when known (the edition's end), else null
     * @param clubsFound the number of member clubs in the league, for records that name no member count
     * @return the forecast, or null when no distribution is in force or this season's is already paid
     */
    public static Forecast of(Club club, String competitionId, int season, LocalDateTime seasonStart, LocalDate due,
            List<LeagueDistributions.Distribution> series, int clubsFound) {
        if (club == null || competitionId == null || seasonStart == null) {
            return null;
        }
        List<LeagueDistributions.Distribution> inForce = LeagueDistributions.inForce(series, competitionId, season);
        BigDecimal shares = BigDecimal.ZERO;
        for (LeagueDistributions.Distribution d : inForce) {
            shares = shares.add(d.share(clubsFound));
        }
        if (shares.signum() <= 0) {
            return null;
        }
        LocalDateTime last = null;
        for (ClubExpenses e : club.getExpensesHistory()) {
            if (e == null || !LeagueDistributions.TAG.equals(e.getTag()) || e.getPeriodStart() == null) {
                continue;
            }
            if (!e.getPeriodStart().isBefore(seasonStart)) {
                return null; // this season's money is paid
            }
            if (last == null || e.getPeriodStart().isAfter(last)) {
                last = e.getPeriodStart();
            }
        }
        if (last == null) {
            return new Forecast(BookMoney.toBooks(club, shares), false, due);
        }
        BigDecimal sum = BigDecimal.ZERO;
        for (ClubExpenses e : club.getExpensesHistory()) {
            if (e != null && LeagueDistributions.TAG.equals(e.getTag()) && last.equals(e.getPeriodStart())) {
                sum = sum.add(e.getOtherIncome());
            }
        }
        return new Forecast(sum, true, due != null ? due : last.toLocalDate().plusYears(1));
    }
}

package com.rndmodgames.futtoboru.engine.contracts;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.MonthDay;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.recruitment.TransferMarkets;

/**
 * ARGD-07 (D87, RES-ARG-PASE): the <i>libre</i> of a statute such as Ley 20.160 (Argentina, sanctioned 15 February
 * 1973, Boletin Oficial 23 February 1973), read from the club's market row, no country in the code:
 * <ul>
 * <li>{@code libreBy} (MM-DD): an engagement ending at a rollover must be registered (the club's terms sent) by the
 * first such day after it; one that is not leaves the man <b>libre</b>: free to sign for any club (Arts. 13, 17).
 * A man the club did not retain is not registered either: he is libre, as a man let go always was.</li>
 * <li>{@code libreCompensation}: a retained, registered man who refuses the terms stays held by the club's option,
 * but a rival may take him by paying this many times the annual pay the club offered (the right of first refusal
 * the club keeps by its offer; Art. 17). His renewed engagement is open to offers at that fixed fee.</li>
 * </ul>
 * Before such a row (every pase row 1931-72, every English row) nothing here applies: under the pase a man whose
 * engagement ends and whom his club retains is held, with no free agency (no rule printed 1965-72; the law is the
 * first printed text). Every club alike (D31). The weeks of an annual pay ({@link #WEEKS_A_YEAR}) are a stand-in.
 */
public final class Libre {

    /** the weeks of the "annual pay" the compensation is reckoned on (placeholder, D30) */
    public static final int WEEKS_A_YEAR = 52;

    private static final int PENCE_A_POUND = 240;

    private Libre() {
    }

    /** @return the registration day for the engagements of {@code club} ending with {@code season}, or null for none */
    public static LocalDate day(Club club, int season) {
        LocalDate after = ContractCalendar.seasonEnd(club, season).toLocalDate().plusDays(1);
        String md = TransferMarkets.forClub(club, after).libreBy();
        if (md == null) {
            return null;
        }
        MonthDay by = MonthDay.parse("--" + md);
        LocalDate d = by.atYear(after.getYear());
        return d.isBefore(after) ? by.atYear(after.getYear() + 1) : d;
    }

    /**
     * @return true when the club registered his engagement by {@code libreDay}: its terms sent on or before it (an
     *         engagement the club settles at the rollover itself, {@code settledOn}, is registered that day)
     */
    public static boolean registered(PlayerContract c, LocalDate libreDay, LocalDate settledOn) {
        if (c == null || libreDay == null || c.getRetain() != PlayerContract.Retain.RETAINED) {
            return false;
        }
        LocalDateTime sent = c.getOfferSentDate();
        LocalDate on = sent != null ? sent.toLocalDate() : settledOn;
        return on != null && !on.isAfter(libreDay);
    }

    /** @return true when {@code c}, ending with {@code season}, leaves him libre under the club's statute */
    public static boolean libre(Club club, PlayerContract c, int season, LocalDate settledOn) {
        if (club == null || c == null) {
            return false;
        }
        LocalDate d = day(club, season);
        return d != null && !registered(c, d, settledOn);
    }

    /**
     * @return the fee (engine pence) a rival pays for a man held by his registered offer: {@code libreCompensation}
     *         times the annual pay of {@code renewed} (the club's offer, in its money), or null when the row has none
     */
    public static Integer compensationPence(Club club, PlayerContract renewed, LocalDate day) {
        if (club == null || renewed == null || day == null || renewed.isAmateur()) {
            return null;
        }
        double times = TransferMarkets.forClub(club, day).libreCompensation();
        if (times <= 0) {
            return null;
        }
        BigDecimal weekly = renewed.getWeeklyWage() != null ? renewed.getWeeklyWage() : BigDecimal.ZERO;
        int weeklyPence = BookMoney.enginePence(club, weekly.multiply(BigDecimal.valueOf(PENCE_A_POUND)).intValue());
        long pounds = Math.max(1, Math.round(weeklyPence * (double) WEEKS_A_YEAR * times / PENCE_A_POUND));
        return (int) Math.min(Integer.MAX_VALUE, pounds * PENCE_A_POUND);
    }

    /**
     * The held man's renewed engagement under the statute: open to offers at the compensation. Nothing without a
     * {@code libreCompensation}.
     *
     * @return true when the compensation was set
     */
    public static boolean afterHeldRenewal(Club club, PlayerContract renewed, LocalDate day) {
        Integer fee = compensationPence(club, renewed, day);
        if (fee == null) {
            return false;
        }
        renewed.setOpenToOffers(true);
        renewed.setTribunalFeePence(fee);
        return true;
    }
}

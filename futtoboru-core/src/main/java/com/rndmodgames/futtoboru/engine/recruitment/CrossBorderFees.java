package com.rndmodgames.futtoboru.engine.recruitment;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.data.recruitment.FeeInstalment;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.finances.Amount;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.finances.FxRates;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ECO-10 (D73, ECONOMY_1965 2.6): how a transfer fee between clubs of different moneys is paid. The fee is set in the
 * seller's money (the quote of TRF-09, {@link TransferMoney#of}: what the seller's letter reads), and recorded in US$
 * at the agreement day's rate (D73 Q4: every cross-border fee is recorded in US$; in the seller's money when the table
 * has no US$ rate that day, before Bretton Woods). Each payment converts the record into each club's money on its own
 * pay day ({@link FxRates}), with the same memo line on both ledgers naming both amounts and the rate's day; so a
 * devaluation between instalments changes what lands (the "devaluation windfall"). From {@link #INSTALMENTS_FROM} a
 * large fee is paid in two halves; where the paying club's country keeps exchange control each payment waits for the
 * central bank's permission ({@link #CONTROLS}). All rules and numbers are placeholders (D30).
 * <p>
 * A fee in one money never comes here (byte for byte as before). AI clubs and the player's go the same way
 * ({@link Poaching#move}, D31).
 */
public final class CrossBorderFees {

    /** the money cross-border fees are recorded in (D73 Q4) */
    public static final String USD = "usd";
    /** large fees are paid in instalments from this day: placeholder (D30) */
    static final LocalDate INSTALMENTS_FROM = LocalDate.of(1946, 1, 1);
    /** a fee of at least this many US$ is paid in two halves: placeholder (D30) */
    static final BigDecimal INSTALMENT_USD = new BigDecimal("20000");
    /** the second half falls due this many days after the first: placeholder (D30) */
    static final int SECOND_AFTER_DAYS = 182;

    static final String KEY = "eco10_";

    /**
     * Exchange control on money leaving a country: the paying club waits {@code days} for permission. Placeholder dates
     * and delays (D30; ECONOMY_1965 2.6, to verify): UK Exchange Control Act 1947 to its abolition in 1979; Argentina
     * from October 1931; Spain from 1939; Brazil from 1953.
     */
    record Control(String country, LocalDate from, LocalDate to, int days, String body) {

        boolean covers(String c, LocalDate day) {
            return country.equals(c) && !day.isBefore(from) && (to == null || day.isBefore(to));
        }
    }

    static final List<Control> CONTROLS = List.of(
            new Control("england", LocalDate.of(1947, 10, 1), LocalDate.of(1979, 10, 24), 14, "uk"),
            new Control("scotland", LocalDate.of(1947, 10, 1), LocalDate.of(1979, 10, 24), 14, "uk"),
            new Control("wales", LocalDate.of(1947, 10, 1), LocalDate.of(1979, 10, 24), 14, "uk"),
            new Control("argentina", LocalDate.of(1931, 10, 10), null, 30, "argentina"),
            new Control("spain", LocalDate.of(1939, 4, 1), null, 21, "spain"),
            new Control("brazil", LocalDate.of(1953, 1, 1), null, 30, "brazil"));

    private CrossBorderFees() {
    }

    /** @return the exchange control the paying club's country keeps on {@code day}, or null */
    static Control control(Club payer, LocalDate day) {
        String country = ContractCalendar.countryOf(payer);
        if (country == null || day == null) {
            return null;
        }
        for (Control c : CONTROLS) {
            if (c.covers(country, day)) {
                return c;
            }
        }
        return null;
    }

    /** @return the days a payment by {@code payer} abroad waits for permission on {@code day} (0 for none) */
    public static int controlDays(Club payer, LocalDate day) {
        Control c = control(payer, day);
        return c == null ? 0 : c.days();
    }

    /** @return the money the fee is recorded in: US$ when both moneys reach it on the day, else the seller's */
    static String recordMoney(String buyerMoney, String sellerMoney, LocalDate day) {
        if (FxRates.rate(sellerMoney, USD, day) != null && FxRates.rate(buyerMoney, USD, day) != null) {
            return USD;
        }
        return sellerMoney;
    }

    /** @return the halves of the record (one part, or two from {@link #INSTALMENTS_FROM} for a large fee) */
    static int parts(String recordMoney, BigDecimal record, LocalDate day) {
        return USD.equals(recordMoney) && !day.isBefore(INSTALMENTS_FROM) && record.compareTo(INSTALMENT_USD) >= 0 ? 2
                : 1;
    }

    /**
     * The fee of approach {@code a} passes at the move: recorded on the approach, cut into its payments, and those due
     * today paid at once (the rest by {@link #daily}).
     */
    public static void settle(SaveGame game, Approach a, Club buyer, Club seller, Player man, LocalDateTime now) {
        LocalDate day = now.toLocalDate();
        TransferMoney.Fee f = TransferMoney.of(buyer, seller, a.getFeePence(), day);
        TransferMoney.stamp(a, f, buyer, seller);
        String rec = recordMoney(f.buyer(), f.seller(), day);
        BigDecimal record = rec.equals(f.seller()) ? f.received()
                : FxRates.table().convert(f.received(), f.seller(), rec, day).setScale(2, RoundingMode.HALF_UP);
        a.setFeeRecordCurrency(rec);
        a.setFeeRecordAmount(record);
        a.setFeeQuoted(f.received());
        a.setFeeAgreed(now);
        int n = parts(rec, record, day);
        int delay = controlDays(buyer, day);
        BigDecimal recLeft = record;
        BigDecimal sellerLeft = f.received();
        BigDecimal buyerLeft = f.original();
        for (int i = 0; i < n; i++) {
            boolean last = i == n - 1;
            BigDecimal share = BigDecimal.ONE.divide(BigDecimal.valueOf(n), MathContext.DECIMAL64);
            BigDecimal r = last ? recLeft : record.multiply(share).setScale(2, RoundingMode.HALF_UP);
            BigDecimal s = last ? sellerLeft : f.received().multiply(share).setScale(2, RoundingMode.HALF_UP);
            BigDecimal b = last ? buyerLeft : f.original().multiply(share).setScale(2, RoundingMode.HALF_UP);
            recLeft = recLeft.subtract(r);
            sellerLeft = sellerLeft.subtract(s);
            buyerLeft = buyerLeft.subtract(b);
            a.getFeeInstalments().add(new FeeInstalment(now.plusDays((long) i * SECOND_AFTER_DAYS + delay), r, s, b,
                    delay));
        }
        payDue(a, buyer, seller, man, now);
    }

    /** The day: every payment of a fee across moneys that falls due is paid, converted on the day. */
    public static void daily(SaveGame game, LocalDateTime now) {
        if (game == null) {
            return;
        }
        for (Approach a : game.getApproaches()) {
            if (a.feeOwing()) {
                payDue(a, game.getClubById(a.getClub()), game.getClubById(a.getOwnClub()),
                        Registrations.findMan(game, a.getPlayer()), now);
            }
        }
    }

    private static void payDue(Approach a, Club buyer, Club seller, Player man, LocalDateTime now) {
        if (buyer == null || seller == null) {
            return;
        }
        List<FeeInstalment> all = a.getFeeInstalments();
        for (int i = 0; i < all.size(); i++) {
            FeeInstalment x = all.get(i);
            if (!x.isPaid() && x.getDue() != null && !x.getDue().toLocalDate().isAfter(now.toLocalDate())) {
                pay(a, x, i + 1, all.size(), buyer, seller, man, now);
            }
        }
    }

    /** One payment: the record converted into each money on the pay day, off the buyer, onto the seller, one memo. */
    static void pay(Approach a, FeeInstalment x, int index, int of, Club buyer, Club seller, Player man,
            LocalDateTime now) {
        LocalDate agreed = a.getFeeAgreed() != null ? a.getFeeAgreed().toLocalDate() : now.toLocalDate();
        LocalDate day = now.toLocalDate();
        String rec = a.getFeeRecordCurrency();
        String buyerMoney = BookMoney.ledgerMoney(buyer);
        String sellerMoney = BookMoney.ledgerMoney(seller);
        BigDecimal got = x.getSellerQuoted().multiply(drift(rec, sellerMoney, agreed, day))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal paid = x.getBuyerQuoted().multiply(drift(rec, buyerMoney, agreed, day))
                .setScale(2, RoundingMode.HALF_UP);
        String memo = memo(a, x, index, of, buyer, seller, man, paid, got, day);
        ClubExpenses out = Shortlists.pay(buyer, paid, now, ClubExpenses::setAdministrativeExpenses);
        if (out != null) {
            out.setMemo(memo);
        }
        ClubExpenses in = Shortlists.receiveBooks(seller, got, now, null);
        if (in != null) {
            in.setMemo(memo);
        }
        x.setPaid(true);
        x.setPaidOn(now);
        x.setBuyerPaid(paid);
        x.setSellerGot(got);
    }

    /**
     * @return how far {@code money} moved against the record money between the agreement and the pay day (1 when they
     *         are one money, or either rate is missing): the record converted on the pay day, kept exact when the
     *         rate has not moved
     */
    static BigDecimal drift(String rec, String money, LocalDate agreed, LocalDate day) {
        if (rec == null || rec.equals(money) || agreed.equals(day)) {
            return BigDecimal.ONE;
        }
        BigDecimal then = FxRates.rate(rec, money, agreed);
        BigDecimal nowRate = FxRates.rate(rec, money, day);
        if (then == null || nowRate == null || then.signum() <= 0) {
            return BigDecimal.ONE;
        }
        return nowRate.divide(then, MathContext.DECIMAL64);
    }

    // ------------------------------------------------------------------------------------------------ words

    /**
     * "Transfer fee for Sivori (instalment 2 of 2): US$ 20,000.00 = L 12,500,000.00 paid by Inter = $4,600,000.00 m$n
     * received by Boca, at the rates of 1 Jun 1967. After 30 days awaiting the central bank's exchange permission."
     * The same line goes on both ledgers.
     */
    static String memo(Approach a, FeeInstalment x, int index, int of, Club buyer, Club seller, Player man,
            BigDecimal paid, BigDecimal got, LocalDate day) {
        String name = man != null ? CandidateSources.name(man.getPerson()) : "";
        String part = of > 1 ? " " + LanguageModLoader.format(KEY + "part", index, of) : "";
        String line = LanguageModLoader.format(KEY + "memo", name, part,
                Money.format(Amount.of(x.getRecord(), a.getFeeRecordCurrency()), day),
                Money.format(Amount.of(paid, BookMoney.ledgerMoney(buyer)), day), buyer.getName(),
                Money.format(Amount.of(got, BookMoney.ledgerMoney(seller)), day), seller.getName(),
                GameFormat.mediumDate(day));
        if (x.getControlDays() > 0) {
            Control c = control(buyer, a.getFeeAgreed() != null ? a.getFeeAgreed().toLocalDate() : day);
            line += " " + LanguageModLoader.format(KEY + "memo_control", x.getControlDays(),
                    LanguageModLoader.getValue(KEY + "control_" + (c != null ? c.body() : "uk")));
        }
        return line;
    }

    /**
     * The terms line of a letter about a fee across moneys: instalments and exchange control, or null when it is paid
     * at once in full (and for a fee in one money).
     */
    public static String termsLine(Club buyer, Club seller, int pence, LocalDate day) {
        if (!TransferMoney.crossed(buyer, seller) || day == null) {
            return null;
        }
        TransferMoney.Fee f = TransferMoney.of(buyer, seller, pence, day);
        String rec = recordMoney(f.buyer(), f.seller(), day);
        BigDecimal record = rec.equals(f.seller()) ? f.received()
                : FxRates.table().convert(f.received(), f.seller(), rec, day);
        int n = parts(rec, record, day);
        Control c = control(buyer, day);
        String out = null;
        if (USD.equals(rec)) {
            out = LanguageModLoader.format(KEY + "recorded",
                    Money.format(Amount.of(record.setScale(2, RoundingMode.HALF_UP), rec), day));
        }
        if (n > 1) {
            out = join(out, LanguageModLoader.format(KEY + "terms_parts", n, SECOND_AFTER_DAYS / 30));
        }
        if (c != null) {
            out = join(out, LanguageModLoader.format(KEY + "terms_control", c.days(),
                    LanguageModLoader.getValue(KEY + "control_" + c.body())));
        }
        return out;
    }

    private static String join(String a, String b) {
        return a == null ? b : a + " " + b;
    }
}

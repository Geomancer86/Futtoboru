package com.rndmodgames.futtoboru.engine.recruitment;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.engine.finances.Amount;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.finances.ForeignMoney;
import com.rndmodgames.futtoboru.engine.finances.FxRates;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRF-09 (D73, TRANSFERS_ABROAD 2.3): a transfer fee between clubs that keep their books in different moneys. The fee
 * is drawn in engine pounds as before; the buyer offers and books it in its own book money
 * ({@link BookMoney#toBooks}), and the seller receives that sum converted into its own at {@link FxRates}'s rate on
 * the day (when the table lacks either money: the two books' era rates crossed). The fee in the buyer's money, its
 * money, the seller's money and the rate are kept on the transfer record ({@link Approach}), so a later rate never
 * rewrites history. A fee cap is tested in the money of the market that sets it ({@link #overCap}).
 * <p>
 * A fee between clubs of one money never comes here: the old pence path books it, byte for byte as before. The
 * player's club and the AI's go through the same move ({@link Poaching#move}), D31.
 */
public final class TransferMoney {

    /** the rate's scale (seller's units per buyer's unit) */
    private static final int RATE_SCALE = 8;

    /**
     * One fee across moneys.
     *
     * @param pence    the fee in engine pence, as drawn and offered
     * @param buyer    the buyer's book money
     * @param original the fee in the buyer's money, as it books it
     * @param seller   the seller's book money
     * @param received the fee in the seller's money, as it books it
     * @param rate     the seller's units per buyer's unit on {@code day}
     * @param day      the day of the rate
     */
    public record Fee(int pence, String buyer, BigDecimal original, String seller, BigDecimal received,
            BigDecimal rate, LocalDate day) {

        /** @return true when the fee crosses moneys */
        public boolean crossed() {
            return !buyer.equals(seller);
        }

        /** @return the fee in {@code money}: the buyer's figure, the seller's, else null */
        public BigDecimal in(String money) {
            if (buyer.equals(money)) {
                return original;
            }
            return seller.equals(money) ? received : null;
        }
    }

    private TransferMoney() {
    }

    /** @return true when the two clubs keep their books in different moneys (a fee between them is converted) */
    public static boolean crossed(Club buyer, Club seller) {
        return buyer != null && seller != null
                && !BookMoney.ledgerMoney(buyer).equals(BookMoney.ledgerMoney(seller));
    }

    /**
     * ECO-11 terms across moneys: {@code pence} of {@code from}'s money in {@code to}'s, whole pence (through pounds,
     * {@link BookMoney#convert}); the very same number when both keep one money
     */
    public static int pence(Club from, Club to, int pence) {
        if (!crossed(from, to)) {
            return pence;
        }
        return Signings.pence(BookMoney.convert(from, to, Shortlists.pounds(pence)));
    }

    /** {@link #pence} for a weekly wage in shillings (at least one); the same number in one money */
    public static int shillings(Club from, Club to, int shillings) {
        if (!crossed(from, to)) {
            return shillings;
        }
        return Math.max(1, (int) Math.round(pence(from, to, shillings * 12) / 12.0));
    }

    /** {@code amount} of {@code from}'s money in {@code to}'s; the very same object in one money */
    public static BigDecimal convert(Club from, Club to, BigDecimal amount) {
        return amount == null || !crossed(from, to) ? amount : BookMoney.convert(from, to, amount);
    }

    /** @return {@code pence} offered by {@code buyer} to {@code seller}, in both books' moneys at the rate of {@code day} */
    public static Fee of(Club buyer, Club seller, int pence, LocalDate day) {
        String from = BookMoney.ledgerMoney(buyer);
        String to = BookMoney.ledgerMoney(seller);
        BigDecimal original = BookMoney.toBooks(buyer, Shortlists.pounds(pence)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal rate = from.equals(to) ? BigDecimal.ONE : rate(buyer, seller, from, to, day);
        BigDecimal received = original.multiply(rate).setScale(2, RoundingMode.HALF_UP);
        return new Fee(pence, from, original, to, received, rate, day);
    }

    /** the seller's units per buyer's unit: the dated table, else the two books' era rates crossed */
    static BigDecimal rate(Club buyer, Club seller, String from, String to, LocalDate day) {
        BigDecimal fx = day == null ? null : FxRates.rate(from, to, day);
        if (fx != null && fx.signum() > 0) {
            return fx.setScale(RATE_SCALE, RoundingMode.HALF_UP);
        }
        BigDecimal perBuyer = BookMoney.rate(buyer);
        BigDecimal perSeller = BookMoney.rate(seller);
        return (perSeller == null ? BigDecimal.ONE : perSeller)
                .divide(perBuyer == null ? BigDecimal.ONE : perBuyer, RATE_SCALE, RoundingMode.HALF_UP);
    }

    /** Keeps the conversion on the transfer record (TRANSFERS_ABROAD "Saves"). */
    public static void stamp(Approach a, Fee f, Club buyer, Club seller) {
        if (a == null || f == null || !f.crossed()) {
            return;
        }
        a.setFromCountry(country(seller));
        a.setToCountry(country(buyer));
        a.setFeeCurrency(f.buyer());
        a.setFeeOriginal(f.original());
        a.setFeeReceivedCurrency(f.seller());
        a.setFeeRate(f.rate());
    }

    /** The fee passes: off the buyer's books in its money, onto the seller's in its own, each with its record. */
    public static void book(Club buyer, Club seller, Fee f, LocalDateTime now) {
        Shortlists.pay(buyer, f.original(), now, ClubExpenses::setAdministrativeExpenses); // as Shortlists.book
        Shortlists.receiveBooks(seller, f.received(), now, null);
    }

    /** @return true when the fee, read in {@code capMoney} (the cap owner's), is above {@code cap} in that money */
    public static boolean overCap(Fee f, String capMoney, BigDecimal cap) {
        if (f == null || cap == null || cap.signum() <= 0) {
            return false;
        }
        BigDecimal fee = f.in(capMoney);
        return fee != null && fee.compareTo(cap) > 0;
    }

    // ------------------------------------------------------------------------------------------------ words

    /**
     * ARG67R-07: a fee between two clubs of one money, in that money (a pase between two Argentine clubs reads in m$n,
     * never "£2,034" in the paper); the old pence text for pounds
     */
    private static String oneMoneyText(Club club, int pence) {
        if (club != null && !Amount.GBP.equals(BookMoney.ledgerMoney(club))) {
            return BookMoney.text(club, com.rndmodgames.futtoboru.engine.recruitment.Shortlists.pounds(pence));
        }
        return Signings.money(pence);
    }

    /** @return the fee as the seller reads it: in its own money across moneys, else exactly as before */
    public static String sellerText(Club buyer, Club seller, int pence, LocalDate day) {
        if (!crossed(buyer, seller)) {
            return oneMoneyText(seller, pence);
        }
        Fee f = of(buyer, seller, pence, day);
        return Money.format(Amount.of(f.received(), f.seller()), day);
    }

    /** POL-07: the fee {@code buyer} offers as a pair, ours (the buyer's money) and theirs (the seller's); null in one money */
    public static ForeignMoney buyerPair(Club buyer, Club seller, int pence, LocalDate day) {
        if (!crossed(buyer, seller)) {
            return null;
        }
        Fee f = of(buyer, seller, pence, day);
        return ForeignMoney.of(Amount.of(f.original(), f.buyer()), Amount.of(f.received(), f.seller()), day);
    }

    /** POL-07: the same fee as the seller's pair, ours (the seller's money) and theirs (the buyer's); null in one money */
    public static ForeignMoney sellerPair(Club buyer, Club seller, int pence, LocalDate day) {
        if (!crossed(buyer, seller)) {
            return null;
        }
        Fee f = of(buyer, seller, pence, day);
        return ForeignMoney.of(Amount.of(f.received(), f.seller()), Amount.of(f.original(), f.buyer()), day);
    }

    /** TRF-18: {@code pence} offered by {@code buyer} as the buyer reads it: in its own money (the old pence text in one money) */
    public static String buyerText(Club buyer, Club seller, int pence, LocalDate day) {
        if (!crossed(buyer, seller)) {
            return oneMoneyText(buyer, pence);
        }
        Fee f = of(buyer, seller, pence, day);
        return Money.format(Amount.of(f.original(), f.buyer()), day);
    }

    /**
     * TRF-18: "Their club reads it as $11,450.00 m$n, at £1 = $480.00 m$n on 1 Oct 1965." The fee in the seller's
     * money and the rate, for the buyer's hover; null in one money.
     */
    public static String buyerTip(Club buyer, Club seller, int pence, LocalDate day) {
        if (!crossed(buyer, seller)) {
            return null;
        }
        Fee f = of(buyer, seller, pence, day);
        return LanguageModLoader.format("trf18_fee_original", Money.format(Amount.of(f.received(), f.seller()), day),
                seller.getName(), rateText(f), day != null ? GameFormat.mediumDate(day) : "");
    }

    /**
     * "Offered as $11,450.00 m$n by Boca, at £1 = $480.00 m$n on 1 Oct 1965." The original fee and the rate, for a fee
     * across moneys; null for one money.
     */
    public static String whyLine(Club buyer, Club seller, int pence, LocalDate day) {
        if (!crossed(buyer, seller)) {
            return null;
        }
        Fee f = of(buyer, seller, pence, day);
        return LanguageModLoader.format("trf09_fee_original", Money.format(Amount.of(f.original(), f.buyer()), day),
                buyer.getName(), rateText(f), day != null ? GameFormat.mediumDate(day) : "");
    }

    /** "£1 = $480.00 m$n": one unit of the stronger money in the weaker */
    static String rateText(Fee f) {
        if (f.rate().compareTo(BigDecimal.ONE) >= 0) {
            return Money.format(Amount.of(BigDecimal.ONE, f.buyer()), f.day()) + " = "
                    + Money.format(Amount.of(f.rate().setScale(2, RoundingMode.HALF_UP), f.seller()), f.day());
        }
        BigDecimal back = BigDecimal.ONE.divide(f.rate(), 2, RoundingMode.HALF_UP);
        return Money.format(Amount.of(BigDecimal.ONE, f.seller()), f.day()) + " = "
                + Money.format(Amount.of(back, f.buyer()), f.day());
    }

    private static String country(Club c) {
        return c != null && c.getCountry() != null ? c.getCountry().getDataId() : null;
    }
}

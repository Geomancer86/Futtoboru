package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Currency;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.data.recruitment.FeeInstalment;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.engine.finances.FxRates;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ECO-10 (D73, ECONOMY_1965 2.6): a fee across moneys is set in the seller's money, recorded in US$, and each payment
 * is converted on its own day with one memo on both ledgers. Italy buys from Argentina (both memos agree at the day's
 * rate); the second instalment after the March 1967 peso devaluation lands at the new rate (the seller's windfall);
 * Argentina's exchange control holds a payment; a fee in one money is untouched. AI clubs; the player's go the same
 * way (D31).
 */
class CrossBorderFeesTests extends BaseTest {

    private static final LocalDate OCT_1966 = LocalDate.of(1966, 10, 1);

    private final SaveGame g = new SaveGame();

    private Club club(String name, String country, String money, String symbol, String perPound) {
        Club c = new Club();
        c.setId(g.getIdAllocator().nextId());
        c.setDataId(name);
        c.setName(name);
        Country k = new Country();
        k.setDataId(country);
        k.setCurrency(new Currency(symbol, money, new BigDecimal(perPound), BigDecimal.ONE));
        c.setCountry(k);
        c.setBookCurrency(money);
        c.setClubBalance(new BigDecimal("100000000"));
        g.getAllClubs().add(c);
        return c;
    }

    private Club italian(String name) {
        return club(name, "italy", "itl", "L", "1750");
    }

    private Club argentine(String name) {
        return club(name, "argentina", "ars-mn", "$", "644");
    }

    /** {@code to} buys a man of {@code from} for {@code pence} on {@code day}; the approach is returned */
    private Approach move(Club from, Club to, int pence, LocalDate day) {
        g.setContractsSeason(day.getYear());
        Player p = new Player();
        p.setId(g.getIdAllocator().nextId());
        Person person = new Person();
        person.setId(p.getId());
        person.setName("Omar");
        person.setLastname("Sivo");
        person.setBirthDate(LocalDateTime.of(1940, 1, 1, 0, 0));
        p.setPerson(person);
        from.getPlayers().add(p);
        LocalDateTime now = day.atTime(4, 0);
        Approach a = new Approach(to.getId(), from.getId(), p.getId(), 20 * 12 * 12, now.minusDays(3), now);
        a.setFeePence(pence);
        a.setStatus(Approach.LEFT);
        g.getApproaches().add(a);
        Poaching.move(g, from, to, p, new Registration(p.getId(), to.getId(), day.getYear(), now), now);
        return a;
    }

    private static List<String> memos(Club c) {
        return c.getExpensesHistory().stream().map(ClubExpenses::getMemo).filter(m -> m != null).collect(Collectors.toList());
    }

    private static void near(BigDecimal want, BigDecimal got, String what) {
        assertTrue(want.subtract(got).abs().compareTo(new BigDecimal("0.05")) <= 0, what + ": want " + want + ", got " + got);
    }

    @Test
    void italyBuysFromArgentinaAndBothLedgersAgreeAtTheDaysRate() {
        Club inter = italian("Inter");
        Club boca = argentine("Boca");
        assertEquals(0, CrossBorderFees.controlDays(inter, OCT_1966), "Italy keeps no exchange control here");
        Approach a = move(boca, inter, 1000 * 240, OCT_1966);

        assertEquals(CrossBorderFees.USD, a.getFeeRecordCurrency(), "D73 Q4: recorded in US$");
        assertEquals(1, a.getFeeInstalments().size(), "a small fee is paid at once");
        FeeInstalment x = a.getFeeInstalments().get(0);
        assertTrue(x.isPaid());
        // set in the seller's money (what Boca's letter read), the US$ record at the day's rate
        TransferMoney.Fee f = TransferMoney.of(inter, boca, 1000 * 240, OCT_1966);
        assertEquals(0, f.received().compareTo(a.getFeeQuoted()));
        assertEquals(0, f.received().compareTo(x.getSellerGot()), "the seller gets its quote");
        assertEquals(0, f.original().compareTo(x.getBuyerPaid()), "the buyer pays it in lire at the day's rate");
        BigDecimal pesosPerUsd = FxRates.rate("usd", "ars-mn", OCT_1966);
        BigDecimal lirePerUsd = FxRates.rate("usd", "itl", OCT_1966);
        near(a.getFeeRecordAmount(), x.getSellerGot().divide(pesosPerUsd, MathContext.DECIMAL64), "pesos = the US$");
        near(a.getFeeRecordAmount(), x.getBuyerPaid().divide(lirePerUsd, MathContext.DECIMAL64), "lire = the US$");

        List<String> buyerMemos = memos(inter);
        List<String> sellerMemos = memos(boca);
        assertEquals(1, buyerMemos.size());
        assertEquals(buyerMemos, sellerMemos, "one memo on both ledgers");
        String memo = buyerMemos.get(0);
        assertTrue(memo.contains("Omar Sivo") && memo.contains("Inter") && memo.contains("Boca"), memo);
        assertTrue(memo.contains("m$n"), memo);
        assertFalse(memo.contains("eco10_") || memo.contains("instalment"), memo);
        assertFalse(a.feeOwing());
    }

    @Test
    void anInstalmentAfterADevaluationLandsAtTheNewRate() {
        Club inter = italian("Inter");
        Club boca = argentine("Boca");
        Approach a = move(boca, inter, 10000 * 240, OCT_1966);
        assertEquals(2, a.getFeeInstalments().size(), "a large fee in two halves");
        FeeInstalment first = a.getFeeInstalments().get(0);
        FeeInstalment second = a.getFeeInstalments().get(1);
        assertTrue(first.isPaid() && !second.isPaid());
        assertEquals(LocalDate.of(1967, 4, 1), second.getDue().toLocalDate());
        assertEquals(0, a.getFeeRecordAmount().compareTo(first.getRecord().add(second.getRecord())));

        // the approach outlives the prune while the fee is owed (the daily step pays nothing before the day)
        Poaching.daily(g, LocalDateTime.of(1966, 12, 15, 4, 0), RandomSource.seeded(1L));
        assertTrue(g.getApproaches().contains(a));
        CrossBorderFees.daily(g, second.getDue().minusDays(1));
        assertFalse(second.isPaid(), "not before its day");
        CrossBorderFees.daily(g, second.getDue());
        assertTrue(second.isPaid());

        // the peso fell from 230 to 350 a dollar on 13 Mar 1967: the same US$ buy more pesos (Boca's windfall)
        BigDecimal before = FxRates.rate("usd", "ars-mn", OCT_1966);
        BigDecimal after = FxRates.rate("usd", "ars-mn", LocalDate.of(1967, 4, 1));
        assertTrue(after.compareTo(before) > 0);
        BigDecimal want = second.getSellerQuoted().multiply(after.divide(before, MathContext.DECIMAL64))
                .setScale(2, RoundingMode.HALF_UP);
        assertEquals(0, want.compareTo(second.getSellerGot()), "landed at the new rate");
        assertTrue(second.getSellerGot().compareTo(second.getSellerQuoted()) > 0, "more pesos than quoted");
        assertEquals(0, second.getBuyerQuoted().compareTo(second.getBuyerPaid()), "the lira held: Inter pays the same");
        near(second.getRecord(), second.getSellerGot().divide(after, MathContext.DECIMAL64), "still the US$ half");

        List<String> memos = memos(boca);
        assertEquals(2, memos.size());
        assertEquals(memos, memos(inter), "both ledgers carry both memos");
        assertTrue(memos.get(1).contains("instalment 2 of 2"), memos.get(1));
        String terms = CrossBorderFees.termsLine(inter, boca, 10000 * 240, OCT_1966);
        assertNotNull(terms);
        assertTrue(terms.contains("2 instalments"), terms);
    }

    @Test
    void argentinasExchangeControlHoldsThePayment() {
        Club inter = italian("Inter");
        Club boca = argentine("Boca");
        assertEquals(30, CrossBorderFees.controlDays(boca, OCT_1966));
        Approach a = move(inter, boca, 1000 * 240, OCT_1966);
        FeeInstalment x = a.getFeeInstalments().get(0);
        assertFalse(x.isPaid(), "the money waits for the central bank");
        assertTrue(memos(inter).isEmpty() && memos(boca).isEmpty());
        assertEquals(OCT_1966.plusDays(30), x.getDue().toLocalDate());

        CrossBorderFees.daily(g, OCT_1966.plusDays(29).atTime(4, 0));
        assertFalse(x.isPaid());
        CrossBorderFees.daily(g, OCT_1966.plusDays(30).atTime(4, 0));
        assertTrue(x.isPaid());
        String memo = memos(inter).get(0);
        assertEquals(memo, memos(boca).get(0));
        assertTrue(memo.contains("30 days") && memo.contains("central bank"), memo);
        String terms = CrossBorderFees.termsLine(boca, inter, 1000 * 240, OCT_1966);
        assertTrue(terms != null && terms.contains("30 days"), terms);
        assertNull(CrossBorderFees.termsLine(inter, argentine("River"), 0, null));
    }

    @Test
    void aDomesticFeeIsUnchanged() {
        Club boca = argentine("Boca");
        Club river = argentine("River");
        BigDecimal riverBefore = river.getClubBalance();
        Approach a = move(boca, river, 1000 * 240, OCT_1966);
        assertNull(a.getFeeRecordCurrency());
        assertTrue(a.getFeeInstalments().isEmpty());
        assertTrue(memos(boca).isEmpty() && memos(river).isEmpty());
        assertNull(CrossBorderFees.termsLine(river, boca, 1000 * 240, OCT_1966));
        assertTrue(river.getClubBalance().compareTo(riverBefore) < 0, "the old path booked it");
    }
}

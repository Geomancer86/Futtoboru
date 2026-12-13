package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Currency;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.engine.finances.Amount;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.finances.FxRates;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * TRF-09 (D73, TRANSFERS_ABROAD 2.3): a fee between an Argentine club (books in pesos m$n) and an English one (pounds):
 * the buyer books the fee in its money, the seller receives it in its own at the day's rate, and the transfer record
 * keeps the original, its money and the rate; a fee cap is read in its owner's money; a £ to £ fee is untouched. The
 * clubs are AI clubs: the player's go the same way (D31).
 */
class TransferMoneyTests extends BaseTest {

    private static final LocalDate OCT_1965 = LocalDate.of(1965, 10, 1);
    private static final LocalDate OCT_1966 = LocalDate.of(1966, 10, 1);
    private static final LocalDate JUN_1908 = LocalDate.of(1908, 6, 1);
    private static final BigDecimal PESOS_A_POUND = new BigDecimal("11.45"); // countries.json, the book rate

    private static Club english(SaveGame g, String name) {
        Club c = new Club();
        c.setId(g.getIdAllocator().nextId());
        c.setDataId(name);
        c.setName(name);
        c.setClubBalance(new BigDecimal("100000"));
        g.getAllClubs().add(c);
        return c;
    }

    private static Club argentine(SaveGame g, String name) {
        Club c = english(g, name);
        Country ar = new Country();
        ar.setDataId("argentina");
        ar.setCurrency(new Currency("$", "m$n", PESOS_A_POUND, new BigDecimal("5.04")));
        c.setCountry(ar);
        c.setBookCurrency("ars-mn");
        c.setClubBalance(new BigDecimal("1000000"));
        return c;
    }

    private static Player man(SaveGame g, Club at) {
        Player p = new Player();
        p.setId(g.getIdAllocator().nextId());
        Person person = new Person();
        person.setId(p.getId());
        person.setName("Omar");
        person.setLastname("Sivori");
        person.setBirthDate(LocalDateTime.of(1940, 1, 1, 0, 0));
        p.setPerson(person);
        at.getPlayers().add(p);
        return p;
    }

    /** {@code to} buys a man of {@code from} for {@code pence} on {@code day}; the approach is returned */
    private static Approach move(SaveGame g, Club from, Club to, int pence, LocalDate day) {
        g.setContractsSeason(day.getYear());
        Player p = man(g, from);
        LocalDateTime now = day.atTime(4, 0);
        Approach a = new Approach(to.getId(), from.getId(), p.getId(), 20 * 12 * 12, now.minusDays(3), now);
        a.setFeePence(pence);
        g.getApproaches().add(a);
        Poaching.move(g, from, to, p, new Registration(p.getId(), to.getId(), day.getYear(), now), now);
        return a;
    }

    private static BigDecimal retainingBooks(Club c, LocalDate day) {
        return BookMoney.toBooks(c, Shortlists.pounds(Registrations.retainingFeePence(day)));
    }

    private static void same(BigDecimal want, BigDecimal got, String what) {
        assertEquals(0, want.compareTo(got), what + ": want " + want + ", got " + got);
    }

    @Test
    void anArgentineClubBuysFromAnEnglishClub() {
        SaveGame g = new SaveGame();
        Club boca = argentine(g, "boca");
        Club everton = english(g, "everton");
        assertTrue(TransferMoney.crossed(boca, everton));
        BigDecimal rate = FxRates.rate("ars-mn", "gbp", OCT_1965);
        assertNotNull(rate, "the table quotes m$n against the pound in 1965");

        Approach a = move(g, everton, boca, 1000 * 240, OCT_1965);
        // ECO-10: Argentina's exchange control holds the payment 30 days (placeholder); the rate has not moved by then
        assertEquals(30, CrossBorderFees.controlDays(boca, OCT_1965));
        assertTrue(a.feeOwing(), "the fee waits for the central bank's permission");
        CrossBorderFees.daily(g, OCT_1965.plusDays(30).atTime(4, 0));
        assertFalse(a.feeOwing());
        BigDecimal original = new BigDecimal("11450.00"); // £1,000 offered in the buyer's money, at its book rate
        BigDecimal received = original.multiply(rate.setScale(8, RoundingMode.HALF_UP)).setScale(2, RoundingMode.HALF_UP);
        // FIX-1211a (D80, re-pin): the buyer registers him by its own country's rules: Argentina has no FA Council
        // retaining fee, so none is booked on either side (it was England's, read by a Boca club)
        BigDecimal retaining = BookMoney.toBooks(boca, Shortlists.pounds(
                Registrations.retainingFeePence(Registrations.countryOf(boca), OCT_1965)));
        assertEquals(0, retaining.signum());
        same(new BigDecimal("1000000").subtract(original).subtract(retaining).subtract(
                BookMoney.toBooks(boca, Shortlists.pounds(TransferTerms.sharePence(boca, OCT_1965, 1000 * 240)))),
                boca.getClubBalance(), "the buyer books the fee in pesos");
        same(new BigDecimal("100000").add(received), everton.getClubBalance(),
                "the seller receives it in pounds at the day's rate");
        assertEquals("argentina", a.getToCountry());
        assertNull(a.getFromCountry(), "an English club of the test has no country object");
        assertEquals("ars-mn", a.getFeeCurrency());
        same(original, a.getFeeOriginal(), "the record keeps the original");
        assertEquals(Amount.GBP, a.getFeeReceivedCurrency());
        same(rate.setScale(8, RoundingMode.HALF_UP), a.getFeeRate(), "and the rate on the day");
        assertEquals(1000 * 240, a.getFeePence(), "the engine fee is unchanged");
    }

    @Test
    void anEnglishClubBuysFromAnArgentineClub() {
        SaveGame g = new SaveGame();
        Club river = argentine(g, "river");
        Club spurs = english(g, "spurs");
        BigDecimal rate = FxRates.rate("gbp", "ars-mn", OCT_1965);
        assertNotNull(rate);
        assertTrue(rate.compareTo(BigDecimal.ONE) > 0, "many pesos to the pound");

        Approach a = move(g, river, spurs, 500 * 240, OCT_1965);
        BigDecimal received = new BigDecimal("500.00").multiply(rate.setScale(8, RoundingMode.HALF_UP))
                .setScale(2, RoundingMode.HALF_UP);
        same(new BigDecimal("100000").subtract(new BigDecimal("500")).subtract(
                Shortlists.pounds(Registrations.retainingFeePence(OCT_1965))).subtract(Shortlists.pounds(
                        TransferTerms.sharePence(spurs, OCT_1965, 500 * 240))), spurs.getClubBalance(), "£500 off the buyer");
        same(new BigDecimal("1000000").add(received).add(retainingBooks(river, OCT_1965)), river.getClubBalance(),
                "pesos onto the seller");
        assertEquals("argentina", a.getFromCountry());
        assertEquals(Amount.GBP, a.getFeeCurrency());
        assertEquals("ars-mn", a.getFeeReceivedCurrency());

        // the letter and the screens read the fee in the seller's money, the original and the rate under it
        String seen = TransferMoney.sellerText(spurs, river, 500 * 240, OCT_1965);
        assertTrue(seen.contains("m$n"), seen);
        String why = TransferMoney.whyLine(spurs, river, 500 * 240, OCT_1965);
        assertNotNull(why);
        assertTrue(why.contains("spurs") && why.contains("£500") && why.contains("m$n"), why);
        String letter = Poaching.feeLetterLines(spurs, river, 500 * 240, OCT_1965);
        assertTrue(letter.contains(seen) && letter.contains(why), letter);
        assertFalse(letter.contains("trf09_"), "bundle lines, not keys");
    }

    @Test
    void theRateIsTakenOnTheDayAndKeptOnTheRecord() {
        SaveGame g = new SaveGame();
        Club boca = argentine(g, "boca");
        Club everton = english(g, "everton");
        TransferMoney.Fee in1965 = TransferMoney.of(everton, boca, 1000 * 240, OCT_1965);
        TransferMoney.Fee in1966 = TransferMoney.of(everton, boca, 1000 * 240, OCT_1966);
        same(FxRates.rate("gbp", "ars-mn", OCT_1965).setScale(8, RoundingMode.HALF_UP), in1965.rate(), "1965 rate");
        same(FxRates.rate("gbp", "ars-mn", OCT_1966).setScale(8, RoundingMode.HALF_UP), in1966.rate(), "1966 rate");
        assertNotEquals(0, in1965.received().compareTo(in1966.received()), "the peso moved: the seller's sum too");
        same(in1965.original(), in1966.original(), "the buyer offers the same pounds");

        Approach a = move(g, boca, everton, 1000 * 240, OCT_1965);
        BigDecimal kept = a.getFeeRate();
        TransferMoney.of(everton, boca, 1000 * 240, OCT_1966); // a later day's rate never rewrites the record
        same(kept, a.getFeeRate(), "the record keeps the day's rate");
        same(in1965.received(), a.getFeeOriginal().multiply(kept).setScale(2, RoundingMode.HALF_UP),
                "the received sum follows from the record");
    }

    @Test
    void aFeeCapIsTestedInItsOwnersMoney() {
        SaveGame g = new SaveGame();
        Club boca = argentine(g, "boca");
        Club everton = english(g, "everton");
        TransferMoney.Fee f = TransferMoney.of(boca, everton, 400 * 240, JUN_1908);
        // the pure test: the fee read in the cap's money
        assertTrue(TransferMoney.overCap(f, Amount.GBP, f.received().subtract(BigDecimal.ONE)));
        assertFalse(TransferMoney.overCap(f, Amount.GBP, f.received()));
        assertTrue(TransferMoney.overCap(f, "ars-mn", f.original().subtract(BigDecimal.ONE)));
        assertFalse(TransferMoney.overCap(f, "ars-mn", f.original()), "a peso cap reads the pesos");
        assertFalse(TransferMoney.overCap(f, "itl", BigDecimal.ONE), "a money neither club keeps sets nothing");
        assertFalse(TransferMoney.overCap(f, Amount.GBP, null));

        // the League's £350 of 1908 (the English seller's market) reads what Everton would receive, in pounds
        assertEquals(350 * 240, TransferFees.capPence(JUN_1908));
        boolean sawOver = false;
        boolean sawUnder = false;
        for (int pounds = 300; pounds <= 420; pounds += 5) {
            TransferMoney.Fee x = TransferMoney.of(boca, everton, pounds * 240, JUN_1908);
            boolean over = x.received().compareTo(new BigDecimal("350")) > 0;
            assertEquals(over, TransferFees.overCap(boca, everton, pounds * 240, JUN_1908), "£" + pounds);
            sawOver |= over;
            sawUnder |= !over;
        }
        assertTrue(sawOver && sawUnder, "the sweep crosses the limit");
        assertFalse(TransferFees.overCap(boca, everton, 1000 * 240, OCT_1965), "no limit in 1965");
    }

    @Test
    void termsCrossIntoTheOtherClubsMoney() {
        SaveGame g = new SaveGame();
        Club boca = argentine(g, "boca");
        Club everton = english(g, "everton");
        assertEquals(2748, TransferMoney.pence(everton, boca, 240), "£1 a week is $11.45 m$n (ECO-11 terms)");
        assertEquals(240, TransferMoney.pence(boca, everton, 2748));
        assertEquals(229, TransferMoney.shillings(everton, boca, 20), "20s a week in pesos' shillings");
        assertEquals(240, TransferMoney.pence(everton, english(g, "spurs"), 240), "one money: the same number");
        assertEquals(20, TransferMoney.shillings(everton, english(g, "spurs"), 20));

        // a man moves from Everton to Boca: his carried summer wage becomes pesos, his new wage is Boca's offer
        g.setContractsSeason(1965);
        Player p = man(g, everton);
        com.rndmodgames.futtoboru.data.PlayerContract old = new com.rndmodgames.futtoboru.data.PlayerContract();
        old.setPlayerId(p.getId());
        old.setClubId(everton.getId());
        old.setWeeklyWage(new BigDecimal("20"));
        old.setSummerWage(new BigDecimal("2"));
        everton.addPlayerContract(old);
        LocalDateTime now = OCT_1965.atTime(4, 0);
        Approach a = new Approach(boca.getId(), everton.getId(), p.getId(), 3000 * 12, now.minusDays(3), now);
        g.getApproaches().add(a);
        Poaching.move(g, everton, boca, p, new Registration(p.getId(), boca.getId(), 1965, now), now);
        com.rndmodgames.futtoboru.data.PlayerContract c = boca.getContractForPlayer(p.getId());
        same(new BigDecimal("150"), c.getWeeklyWage(), "the offer ($150 m$n a week), in Boca's pesos");
        same(new BigDecimal("22.90"), c.getSummerWage(), "£2 carried over as $22.90 m$n");
        // his answer weighs Boca's offer in Everton's money: an offer worth exactly his wage is a match, not a raise
        Approach even = new Approach(boca.getId(), everton.getId(), p.getId(), 2748, now, now);
        assertEquals(Poaching.goes(even, 240, 240), Poaching.goes(even, TransferMoney.pence(boca, everton, 2748), 240));
    }

    @Test
    void aPoundToPoundFeeIsUntouched() {
        SaveGame g = new SaveGame();
        Club from = english(g, "preston-north-end");
        Club to = english(g, "everton");
        assertFalse(TransferMoney.crossed(to, from));
        for (int pounds = 300; pounds <= 420; pounds += 10) {
            assertEquals(TransferFees.overCap(pounds * 240, JUN_1908), TransferFees.overCap(to, from, pounds * 240,
                    JUN_1908), "the day's test, £" + pounds);
        }
        assertEquals(Signings.money(350 * 240), TransferMoney.sellerText(to, from, 350 * 240, JUN_1908));
        assertNull(TransferMoney.whyLine(to, from, 350 * 240, JUN_1908));
        assertEquals(Poaching.feeLetterLines(to, 300 * 240, JUN_1908),
                Poaching.feeLetterLines(to, from, 300 * 240, JUN_1908), "the letter reads as before");

        Approach a = move(g, from, to, 1000 * 240, LocalDate.of(1950, 10, 1));
        BigDecimal retaining = Shortlists.pounds(Registrations.retainingFeePence(LocalDate.of(1950, 10, 1)));
        same(new BigDecimal("100000").subtract(new BigDecimal("1000")).subtract(retaining), to.getClubBalance(),
                "the buyer pays the fee");
        same(new BigDecimal("100000").add(new BigDecimal("1000")).add(retaining), from.getClubBalance(),
                "the seller gets it");
        assertNull(a.getFeeCurrency());
        assertNull(a.getFeeOriginal());
        assertNull(a.getFeeRate());
        assertNull(a.getFeeReceivedCurrency());
    }
}

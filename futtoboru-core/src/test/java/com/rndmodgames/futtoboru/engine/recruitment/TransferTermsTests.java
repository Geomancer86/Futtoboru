package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * TRF-08 (D73, TRANSFERS_ABROAD 5.6) on the shipped markets: no signing-on term before 1901 (nothing changes), the
 * £10 limit from 1901 enforced at send and on the form's step, no limit from 1961; a man who would take the terms
 * refuses when the money on signing falls short of what he expects, and the reason names the sum; the man's share of
 * a transfer fee (5% from 1963) is booked on the buyer's ledger and kept on his new engagement, none before.
 */
class TransferTermsTests extends BaseTest {

    private static final LocalDate Y1888 = LocalDate.of(1888, 10, 1);
    private static final LocalDate Y1905 = LocalDate.of(1905, 10, 1);
    private static final LocalDate Y1950 = LocalDate.of(1950, 10, 1);
    private static final LocalDate Y1965 = LocalDate.of(1965, 10, 1);

    private static Club club(SaveGame g, String dataId) {
        Club c = new Club();
        c.setId(g.getIdAllocator().nextId());
        c.setDataId(dataId);
        c.setName(dataId);
        c.setClubBalance(new BigDecimal("1000"));
        g.getAllClubs().add(c);
        return c;
    }

    private static Player man(SaveGame g) {
        Player p = new Player();
        p.setId(g.getIdAllocator().nextId());
        Person person = new Person();
        person.setId(p.getId());
        person.setName("Sandy");
        person.setLastname("Young");
        person.setBirthDate(LocalDateTime.of(1866, 1, 1, 0, 0));
        p.setPerson(person);
        g.getFreeAgents().add(p);
        return p;
    }

    @Test
    void theTermAndItsLimitFollowTheMarket() {
        SaveGame g = new SaveGame();
        Club c = club(g, "preston-north-end");
        assertFalse(TransferTerms.signingOnTerm(c, Y1888), "no signing-on term before 1901");
        assertNull(TransferTerms.capLine(c, Y1888));
        assertTrue(TransferTerms.signingOnTerm(c, Y1905));
        assertEquals(10 * 240, TransferTerms.capPence(c, Y1905), "£10 from 1901");
        assertTrue(TransferTerms.overCap(c, Y1905, 10 * 240 + 12));
        assertFalse(TransferTerms.overCap(c, Y1905, 10 * 240));
        assertEquals(10 * 240, TransferTerms.clamp(c, Y1905, 20 * 240));
        assertTrue(TransferTerms.signingOnTerm(c, Y1965));
        assertEquals(0, TransferTerms.capPence(c, Y1965), "no limit from 1961");
        assertFalse(TransferTerms.overCap(c, Y1965, 1000 * 240));
        assertFalse(TransferTerms.overCap(c, Y1888, 1000 * 240), "nothing enforced before the term exists");
        assertTrue(TransferTerms.capLine(c, Y1905).contains("£10"), TransferTerms.capLine(c, Y1905));
        assertFalse(TransferTerms.capLine(c, Y1965).startsWith("trf08"), "a bundle line, not a key");

        Offer o = new Offer(c.getId(), 1L, Offer.PROFESSIONAL);
        for (int i = 0; i < 5; i++) {
            Signings.stepSigningOn(o, 100, c, Y1905);
        }
        assertEquals(10 * 240, o.getSigningOnPence(), "the form's step stops at the limit");
        Signings.stepSigningOn(o, 100, c, Y1888);
        assertEquals(10 * 240 + 1200, o.getSigningOnPence(), "no limit before the term");
    }

    @Test
    void anOfferAboveTheLimitIsNotSent() {
        SaveGame g = new SaveGame();
        Club c = club(g, "preston-north-end");
        Player p = man(g);
        Offer o = new Offer(c.getId(), p.getId(), Offer.PROFESSIONAL);
        o.setWeeklyPence(48);
        o.setSigningOnPence(11 * 240);
        LocalDateTime oct1905 = Y1905.atTime(12, 0);
        assertEquals(Signings.SIGNING_ON_OVER_CAP, Signings.send(g, c, o, oct1905, RandomSource.seeded(3L)));
        assertTrue(g.getOffers().isEmpty(), "nothing stored");
    }

    @Test
    void heExpectsWithinTheLimitAndRefusesWhenTheSigningOnFallsShort() {
        SaveGame g = new SaveGame();
        Club c = club(g, "preston-north-end");
        Player p = man(g);
        RandomSource root = RandomSource.seeded(11L);
        int expected = TransferTerms.expectedPence(c, p, Y1905, 40, root);
        assertTrue(expected >= 5 * 240 && expected <= 10 * 240, "half the limit to all of it: " + expected);
        assertEquals(0, expected % 240, "whole pounds");
        assertEquals(expected, TransferTerms.expectedPence(c, p, Y1905, 40, root), "seeded");
        assertEquals(0, TransferTerms.expectedPence(c, p, Y1888, 40, root), "no term in 1888");
        int free = TransferTerms.expectedPence(c, p, Y1965, 400, root);
        assertTrue(free >= 2 * 400 * 12 - 240 && free <= 8 * 400 * 12 + 240, "weeks of his wage with no limit: " + free);

        // a wage far above what he wants: he would sign, but nothing on signing
        Offer o = new Offer(c.getId(), p.getId(), Offer.PROFESSIONAL);
        o.setWeeklyPence(200 * 12);
        Signings.Answer a = Signings.decide(g, c, o, p, Y1905, root);
        assertEquals(Offer.REFUSED, a.status());
        assertEquals(Signings.REASON_SIGNING_ON, a.reason());
        assertEquals(expected, a.signingOnWantedPence());
        o.setStatus(a.status());
        o.setReason(a.reason());
        o.setSigningOnWantedPence(a.signingOnWantedPence());
        String why = Signings.reasonText(o);
        assertTrue(why.contains(Signings.money(expected)), why);
        assertTrue(Signings.status(o).contains(Signings.money(expected)), Signings.status(o));
        // the next form puts the sum he named
        Offer next = Signings.redraft(g, c, p, o, Y1905.atTime(12, 0));
        assertEquals(expected, next.getSigningOnPence());
        assertEquals(o.getWeeklyPence(), next.getWeeklyPence());

        // the sum he expects: he signs
        Offer enough = new Offer(c.getId(), p.getId(), Offer.PROFESSIONAL);
        enough.setWeeklyPence(200 * 12);
        enough.setSigningOnPence(expected);
        assertEquals(Offer.ACCEPTED, Signings.decide(g, c, enough, p, Y1905, root).status());

        // 1888: no term, the same terms are taken
        assertEquals(Offer.ACCEPTED, Signings.decide(g, c, o, p, Y1888, root).status(), "nothing changes in 1888");
    }

    @Test
    void theShareIsBookedForTheBuyerAndTheMan() {
        SaveGame g = new SaveGame();
        Club buyer = club(g, "everton");
        assertEquals(0, TransferTerms.sharePence(buyer, Y1950, 100 * 240), "no share before 1963");
        assertEquals(5 * 240, TransferTerms.sharePence(buyer, Y1965, 100 * 240), "5% from 1963");

        PlayerContract c = new PlayerContract();
        BigDecimal before = buyer.getClubBalance();
        int expenses = buyer.getExpensesHistory() == null ? 0 : buyer.getExpensesHistory().size();
        assertEquals(5 * 240, TransferTerms.book(buyer, man(g), c, 100 * 240, Y1965.atTime(12, 0)));
        assertEquals(0, before.subtract(new BigDecimal("5")).compareTo(buyer.getClubBalance()), "£5 off the buyer");
        assertEquals(expenses + 1, buyer.getExpensesHistory().size(), "a ledger record");
        assertEquals(0, new BigDecimal("5").compareTo(c.getSigningBonus()), "kept on his engagement");
        assertTrue(TransferTerms.shareLine(buyer, Y1965, 100 * 240).contains("£5"));
        assertNull(TransferTerms.shareLine(buyer, Y1950, 100 * 240));
    }

    @Test
    void aMoveForAFeePaysHisShareFrom1963() {
        for (LocalDate day : new LocalDate[] { Y1950, Y1965 }) {
            SaveGame g = new SaveGame();
            g.setContractsSeason(day.getYear());
            Club from = club(g, "preston-north-end");
            Club to = club(g, "everton");
            Player p = man(g);
            from.getPlayers().add(p);
            LocalDateTime now = day.atTime(4, 0);
            Approach a = new Approach(to.getId(), from.getId(), p.getId(), 20 * 12 * 12, now.minusDays(3), now);
            a.setFeePence(1000 * 240);
            g.getApproaches().add(a);
            Registration r = new Registration(p.getId(), to.getId(), day.getYear(), now);
            Poaching.move(g, from, to, p, r, now);
            BigDecimal paid = new BigDecimal("1000").subtract(to.getClubBalance());
            PlayerContract c = to.getContractForPlayer(p.getId());
            if (day == Y1950) {
                assertEquals(0, new BigDecimal("1000").compareTo(paid.subtract(retaining(day))), "the fee only");
                assertTrue(c.getSigningBonus() == null || c.getSigningBonus().signum() == 0);
            } else {
                assertEquals(0, new BigDecimal("1050").compareTo(paid.subtract(retaining(day))), "fee and his £50");
                assertEquals(0, new BigDecimal("50").compareTo(c.getSigningBonus()));
                assertNotEquals(0, from.getClubBalance().compareTo(new BigDecimal("1000")), "the seller got the fee");
            }
        }
    }

    private static BigDecimal retaining(LocalDate day) {
        return Shortlists.pounds(Registrations.retainingFeePence(day));
    }
}

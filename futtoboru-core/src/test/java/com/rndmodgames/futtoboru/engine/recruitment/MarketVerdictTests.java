package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Currency;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.engine.finances.Amount;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.MarketWords;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * TRF-18 (D73, D46): the market's verdicts on a man: the eligibility word from the three gates, the willingness band
 * and word from the chance of his answer, the stars as precise as the observer, and the fee in the buyer's money with
 * the seller's on hover. AI clubs read the same verdicts (D31).
 */
class MarketVerdictTests extends BaseTest {

    private static final LocalDate OCT_1965 = LocalDate.of(1965, 10, 1);

    private final SaveGame game = new SaveGame();

    private static Country country(String id) {
        Country c = new Country();
        c.setDataId(id);
        return c;
    }

    private Club club(String name, String countryId) {
        Club c = new Club();
        c.setId(game.getIdAllocator().nextId());
        c.setDataId(name);
        c.setName(name);
        c.setCountry(country(countryId));
        c.setClubBalance(new BigDecimal("100000"));
        game.getAllClubs().add(c);
        return c;
    }

    private Player man(Club at, String nationality) {
        Player p = new Player();
        p.setId(game.getIdAllocator().nextId());
        Person person = new Person();
        person.setId(p.getId());
        person.setName("Omar");
        person.setLastname("Sivo");
        person.setBirthDate(LocalDateTime.of(1935, 1, 1, 0, 0));
        person.setCountry(country(nationality));
        p.setPerson(person);
        at.getPlayers().add(p);
        PlayerContract c = new PlayerContract();
        c.setId(game.getIdAllocator().nextId());
        c.setPlayerId(p.getId());
        c.setClubId(at.getId());
        c.setContractType(ContractType.PROFESSIONAL);
        c.setWeeklyWage(BigDecimal.valueOf(20));
        c.setSummerWage(BigDecimal.ZERO);
        c.setIsActive(true);
        at.addPlayerContract(c);
        return p;
    }

    @Test
    void theWillingnessBandsCutTheChanceIntoFiveWords() {
        assertEquals(1, MarketVerdict.band(0.0));
        assertEquals(1, MarketVerdict.band(0.149));
        assertEquals(2, MarketVerdict.band(0.15));
        assertEquals(3, MarketVerdict.band(0.3));
        assertEquals(4, MarketVerdict.band(0.5));
        assertEquals(5, MarketVerdict.band(0.7));
        assertEquals(5, MarketVerdict.band(1.0));
        Set<String> words = new HashSet<>();
        for (int b = 1; b <= 5; b++) {
            String w = MarketVerdict.willingnessWord(b);
            assertFalse(w.isBlank() || w.contains("trf18_"), "a word for band " + b + ": " + w);
            words.add(w);
        }
        assertEquals(5, words.size(), "five different words");
        assertEquals("Will not leave home", MarketVerdict.willingnessWord(1));
        assertEquals("Keen", MarketVerdict.willingnessWord(5));
        assertEquals(MarketVerdict.willingnessWord(5), MarketVerdict.willingnessWord(9), "clamped");
    }

    @Test
    void theStarsAgreeWithTheWordAndFollowTheObserver() {
        for (double w : new double[] { 0.05, 0.2, 0.4, 0.6, 0.85 }) {
            MarketVerdict.Verdict v = new MarketVerdict.Verdict(MarketVerdict.Eligibility.HOME, null, w,
                    MarketVerdict.band(w), null);
            PerceptionStars.Rating sure = MarketWords.stars(v, MarketVerdict.spread(MarketVerdict.SURE_MINUTES));
            assertTrue(sure.exact(), "our own man: exact stars");
            assertEquals(MarketVerdict.band(w), Math.round(sure.lo() / 2f), "the stars match the word at " + w);
            PerceptionStars.Rating unseen = MarketWords.stars(v, MarketVerdict.spread(0f));
            assertTrue(unseen.seen() && unseen.lo() <= sure.lo() && unseen.hi() >= sure.hi(),
                    "never seen: a wider range around the same stars at " + w);
        }
        assertEquals(MarketVerdict.SPREAD_UNSEEN, MarketVerdict.spread(0f), 1e-9);
        assertEquals(MarketVerdict.SPREAD_UNSEEN / 2, MarketVerdict.spread(MarketVerdict.SURE_MINUTES / 2), 1e-6);
        assertEquals(0, MarketVerdict.spread(500f), 1e-9);
        assertFalse(MarketWords.stars(new MarketVerdict.Verdict(MarketVerdict.Eligibility.HOME, null, 0.6, 4, null),
                MarketVerdict.SPREAD_UNSEEN).exact());
    }

    @Test
    void eligibilityReadsTheGateThatRefuses() {
        Club arsenal = club("Arsenal", "england");
        Club spurs = club("Spurs", "england");
        Club juve = club("Juventus", "italy");
        Club river = club("River", "argentina");
        Player home = man(arsenal, "england");
        assertEquals(MarketVerdict.Eligibility.HOME,
                MarketVerdict.eligibility(TransferGates.check(home, arsenal, spurs, OCT_1965)));
        // an Italian into England in 1965: two years' residence asked, the entry gate refuses
        TransferGates.Result r = TransferGates.check(man(juve, "italy"), juve, arsenal, OCT_1965);
        assertEquals(MarketVerdict.Eligibility.NOT_ELIGIBLE, MarketVerdict.eligibility(r));
        MarketVerdict.Verdict v = MarketVerdict.target(juve.getPlayers().get(0), juve, arsenal, OCT_1965);
        assertEquals(MarketVerdict.Eligibility.NOT_ELIGIBLE, v.eligibility());
        assertTrue(v.why().contains("residence"), v.why());
        assertEquals("Not eligible", v.eligibilityWord());
        assertFalse(MarketVerdict.eligible(juve.getPlayers().get(0), juve, arsenal, OCT_1965), "AI reads the same");
        // an Argentine to Juventus with a quota place free: may come, the entry gate's line kept
        MarketVerdict.Verdict sivori = MarketVerdict.target(man(river, "argentina"), river, juve, OCT_1965);
        assertEquals(MarketVerdict.Eligibility.MAY_COME, sivori.eligibility());
        assertTrue(sivori.why().contains("foreign players"), sivori.why());
        assertEquals("May come", sivori.eligibilityWord());
        // the gate names map one to one
        assertEquals(MarketVerdict.Eligibility.CANNOT_LEAVE, MarketVerdict.eligibility(new TransferGates.Result(false,
                List.of(new TransferGates.Gate(TransferGates.EXIT, false, "x")))));
        assertEquals(MarketVerdict.Eligibility.BARRED, MarketVerdict.eligibility(new TransferGates.Result(false,
                List.of(new TransferGates.Gate(TransferGates.EXIT, true, "x"),
                        new TransferGates.Gate(TransferGates.CLEARANCE, false, "y")))));
        for (MarketVerdict.Eligibility e : MarketVerdict.Eligibility.values()) {
            String w = MarketVerdict.eligibilityWord(e);
            assertFalse(w.isBlank() || w.contains("trf18_"), e + ": " + w);
        }
    }

    @Test
    void willingnessIsTheAnswerChanceWeighedAbroad() {
        Club river = club("River", "argentina");
        Club juve = club("Juventus", "italy");
        Club boca = club("Boca", "argentina");
        Player omar = man(river, "argentina");
        // at home: the wage chance alone
        MarketVerdict.Verdict home = MarketVerdict.of(omar, river, boca, 2 * 240, 240, OCT_1965);
        assertEquals(Poaching.goes(2 * 240, 240), home.willingness(), 1e-9);
        assertNull(home.willWhy());
        // abroad: no Italian, an ocean away: lower, with the line naming why
        MarketVerdict.Verdict abroad = MarketVerdict.of(omar, river, juve, 2 * 240, 240, OCT_1965);
        ForeignAnswer.Answer fa = ForeignAnswer.of(omar, juve, river, 2 * 240, 240, OCT_1965);
        assertEquals(fa.weigh(Poaching.goes(2 * 240, 240)), abroad.willingness(), 1e-9);
        assertTrue(abroad.willingness() < home.willingness());
        assertNotNull(abroad.willWhy());
        assertTrue(abroad.willWhy().contains("no Italian"), abroad.willWhy());
        assertEquals(MarketVerdict.band(abroad.willingness()), abroad.band());
        // no better wage: he stays put
        MarketVerdict.Verdict matched = MarketVerdict.of(omar, river, juve, 240, 240, OCT_1965);
        assertTrue(MarketVerdict.wontLeave(matched), "matched abroad reads as will not leave: " + matched.willingness());
        assertFalse(MarketVerdict.wontLeave(home));
    }

    @Test
    void anApproachReadsAsItStands() {
        Club arsenal = club("Arsenal", "england");
        Club spurs = club("Spurs", "england");
        Player p = man(arsenal, "england");
        LocalDateTime now = OCT_1965.atStartOfDay();
        Approach a = new Approach(spurs.getId(), arsenal.getId(), p.getId(), 30 * 240, now, now.plusDays(7));
        game.getApproaches().add(a);
        MarketVerdict.Verdict v = MarketVerdict.approach(game, a, OCT_1965);
        assertNotNull(v);
        assertEquals(MarketVerdict.Eligibility.HOME, v.eligibility());
        assertEquals(Poaching.goes(a, Signings.pence(BigDecimal.valueOf(20))), v.willingness(), 1e-9, "the chance resolve() uses");
        a.setCounterPence(28 * 240);
        assertTrue(MarketVerdict.approach(game, a, OCT_1965).willingness() < v.willingness(), "our counter keeps him");
        a.setReleased(true);
        assertEquals(5, MarketVerdict.approach(game, a, OCT_1965).band(), "let go: he goes");
    }

    @Test
    void theFeeReadsInTheBuyersMoneyWithTheSellersOnHover() {
        Club arsenal = club("Arsenal", "england");
        Club spurs = club("Spurs", "england");
        Club boca = club("Boca", "argentina");
        boca.getCountry().setCurrency(new Currency("$", "m$n", new BigDecimal("11.45"), new BigDecimal("5.04")));
        boca.setBookCurrency("ars-mn");
        int pence = 20000 * 240;
        assertEquals(Signings.money(pence), TransferMoney.buyerText(arsenal, spurs, pence, OCT_1965), "one money");
        assertNull(TransferMoney.buyerTip(arsenal, spurs, pence, OCT_1965), "nothing to convert");
        TransferMoney.Fee f = TransferMoney.of(arsenal, boca, pence, OCT_1965);
        assertEquals(Money.format(Amount.of(f.original(), f.buyer()), OCT_1965),
                TransferMoney.buyerText(arsenal, boca, pence, OCT_1965), "our pounds");
        String tip = TransferMoney.buyerTip(arsenal, boca, pence, OCT_1965);
        assertNotNull(tip);
        assertTrue(tip.contains("m$n") && tip.contains("Boca"), tip);
        assertTrue(tip.contains(Money.format(Amount.of(f.received(), f.seller()), OCT_1965)), tip);
        assertFalse(tip.contains("trf18_"), tip);
        assertEquals(0, f.received().compareTo(f.original().multiply(f.rate()).setScale(2, RoundingMode.HALF_UP)));
    }
}

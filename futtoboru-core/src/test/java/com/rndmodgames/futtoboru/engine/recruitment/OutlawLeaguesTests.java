package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.PersonBar;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRF-14 (D73, TRANSFERS_ABROAD 6.2): the 1948 Argentine strike makes a man of an Argentine club more willing to go
 * abroad in its window only; a Colombian club outside FIFA signs a man with no fee and he leaves an outlaw, barred by
 * FIFA (read by the clearance gate); the Pact of Lima amnesty clears the bar; England and FIFA-to-FIFA moves are
 * unchanged. The same move path for AI clubs and the player's (D31).
 */
class OutlawLeaguesTests extends BaseTest {

    private static final LocalDate DEC_1948 = LocalDate.of(1948, 12, 1);
    private static final LocalDate MAY_1950 = LocalDate.of(1950, 5, 1);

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
        c.setClubBalance(new BigDecimal("1000000"));
        game.getAllClubs().add(c);
        return c;
    }

    private Player man(Club at, String nationality) {
        Player p = new Player();
        p.setId(game.getIdAllocator().nextId());
        Person person = new Person();
        person.setId(p.getId());
        person.setName("Adolfo");
        person.setLastname("Pedernera");
        person.setBirthDate(LocalDateTime.of(1919, 11, 15, 0, 0));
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

    private void moveOn(Player p, Club from, Club to, LocalDate day) {
        LocalDateTime now = day.atTime(4, 0);
        Registration r = new Registration(p.getId(), to.getId(), day.getYear(), now);
        r.setProfessional(true);
        r.setFromClub(from.getId());
        Poaching.move(game, from, to, p, r, now);
    }

    @Test
    void theStrikeRaisesWillingnessInItsWindowOnly() {
        Club river = club("River Plate", "argentina");
        Club millonarios = club("Millonarios", "colombia");
        Player p = man(river, "argentina");
        ForeignAnswer.Answer before = ForeignAnswer.of(p, millonarios, river, 480, 240, LocalDate.of(1948, 6, 1));
        ForeignAnswer.Answer during = ForeignAnswer.of(p, millonarios, river, 480, 240, DEC_1948);
        ForeignAnswer.Answer after = ForeignAnswer.of(p, millonarios, river, 480, 240, LocalDate.of(1949, 8, 1));
        assertEquals(before.factor() * OutlawLeagues.STRIKE_PULL, during.factor(), 1e-9, "the strike pulls");
        assertEquals(before.factor(), after.factor(), 1e-9, "over by winter 1949");
        assertTrue(during.weigh(0.4) > before.weigh(0.4));
        assertTrue(during.why().contains("on strike") && !before.why().contains("on strike"), during.why());
        assertTrue(OutlawLeagues.striking(OutlawLeagues.strikeFrom())
                && !OutlawLeagues.striking(OutlawLeagues.strikeTo()));
        // an English club's man in the same weeks: no strike at home
        Club arsenal = club("Arsenal", "england");
        Player gunner = man(arsenal, "england");
        assertEquals(ForeignAnswer.of(gunner, millonarios, arsenal, 480, 240, LocalDate.of(1948, 6, 1)).factor(),
                ForeignAnswer.of(gunner, millonarios, arsenal, 480, 240, DEC_1948).factor(), 1e-9);
        assertEquals(1.0, OutlawLeagues.strikePull(arsenal, DEC_1948), 1e-9);
    }

    @Test
    void anElDoradoMoveNeedsNoFeeAndMakesHimAnOutlaw() {
        Club river = club("River Plate", "argentina");
        Club millonarios = club("Millonarios", "colombia");
        Club genoa = club("Genoa", "italy");
        Player p = man(river, "argentina");
        assertTrue(OutlawLeagues.noFee(river, millonarios, MAY_1950));
        assertNull(Poaching.fee(game, millonarios, river, p, 480, MAY_1950, RandomSource.seeded(7L)),
                "no clearance, no fee");
        assertEquals(3.0, OutlawLeagues.approachScale(millonarios, MAY_1950), 1e-9, "El Dorado looks more");
        assertNotNull(Poaching.fee(game, millonarios, river, p, 480, LocalDate.of(1956, 5, 1),
                RandomSource.seeded(7L)), "back inside FIFA: a fee again");

        assertNotNull(OutlawLeagues.outlawLine(river, millonarios, MAY_1950));
        moveOn(p, river, millonarios, MAY_1950);
        assertTrue(millonarios.getPlayers().contains(p));
        PersonBar bar = OutlawLeagues.outlawBar(p, MAY_1950);
        assertNotNull(bar, "an outlaw from the day he went");
        assertEquals("fifa", bar.getBody());
        assertEquals(MAY_1950, bar.getFrom());
        String why = Bars.whyLine(bar);
        assertTrue(why.contains("FIFA") && why.contains("Colombia") && !why.contains("trf03_"), why);
        // the clearance gate reads the bar: no club inside FIFA may take him, home or abroad
        TransferGates.Result home = TransferGates.check(p, millonarios, river, LocalDate.of(1952, 5, 1));
        assertEquals(TransferGates.CLEARANCE, home.refusal().gate());
        assertTrue(home.why().contains("FIFA"), home.why());
        assertFalse(TransferGates.allowed(p, millonarios, genoa, LocalDate.of(1952, 5, 1)));
        // a second move between El Dorado and a FIFA club lays no second bar
        assertFalse(OutlawLeagues.outlaw(p, river, millonarios, LocalDate.of(1951, 1, 1)));
        assertEquals(1, Bars.of(p).size());
    }

    @Test
    void thePactOfLimaAmnestyClearsTheBars() {
        Club river = club("River Plate", "argentina");
        Club millonarios = club("Millonarios", "colombia");
        Player p = man(river, "argentina");
        game.getAllPlayers().add(p);
        moveOn(p, river, millonarios, MAY_1950);
        LocalDate dayBefore = OutlawLeagues.amnesty().minusDays(1);
        assertEquals(0, OutlawLeagues.amnesty(game, dayBefore), "nothing before the day");
        assertFalse(TransferGates.allowed(p, millonarios, river, dayBefore));
        // read on or after the day the bar no longer stands, even before the day's step has run
        assertTrue(TransferGates.allowed(p, millonarios, river, OutlawLeagues.amnesty()));
        OutlawLeagues.daily(game, OutlawLeagues.amnesty());
        assertEquals(OutlawLeagues.amnesty(), Bars.of(p).get(0).getUntil(), "lifted on the amnesty day");
        assertNull(OutlawLeagues.outlawBar(p, LocalDate.of(1955, 3, 1)));
        assertTrue(TransferGates.allowed(p, millonarios, river, LocalDate.of(1955, 3, 1)));
        // a move to Colombia on or after the amnesty makes no outlaw
        assertFalse(OutlawLeagues.laysBar(river, millonarios, OutlawLeagues.amnesty()));
    }

    @Test
    void englandAndFifaMovesAreUnchanged() {
        Club arsenal = club("Arsenal", "england");
        Club juventus = club("Juventus", "italy");
        Club millonarios = club("Millonarios", "colombia");
        Player p = man(arsenal, "england");
        assertFalse(OutlawLeagues.noFee(arsenal, juventus, MAY_1950), "both inside FIFA");
        assertFalse(OutlawLeagues.noFee(millonarios, arsenal, MAY_1950), "out of Colombia: no El Dorado signing");
        assertEquals(1.0, OutlawLeagues.approachScale(arsenal, MAY_1950), 1e-9);
        assertEquals(1.0, OutlawLeagues.approachScale(millonarios, LocalDate.of(1948, 6, 1)), 1e-9,
                "inside FIFA before 1949");
        assertNull(OutlawLeagues.outlawLine(arsenal, juventus, MAY_1950));
        moveOn(p, arsenal, juventus, MAY_1950);
        assertTrue(Bars.of(p).isEmpty(), "no bar for a move inside FIFA");
        Club spurs = club("Spurs", "england");
        Player q = man(spurs, "england");
        assertFalse(OutlawLeagues.outlaw(q, spurs, arsenal, MAY_1950), "domestic");
        assertTrue(Bars.of(q).isEmpty());
    }

    @Test
    void theEventsHaveTheirWords() {
        for (String id : new String[] { "afa-1948-players-strike", "dimayor-1949-el-dorado", "fifa-1951-pact-of-lima",
                "fifa-1954-lima-amnesty" }) {
            for (String part : new String[] { ".title", ".body" }) {
                String v = LanguageModLoader.getValue("era." + id + part);
                assertTrue(v != null && !v.isBlank() && !v.startsWith("era."), id + part + ": " + v);
            }
        }
    }
}

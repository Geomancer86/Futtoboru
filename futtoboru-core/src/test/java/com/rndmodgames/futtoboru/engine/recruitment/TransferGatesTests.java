package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.PersonBar;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * TRF-10 (D73, TRANSFERS_ABROAD 2.2 and 7): the three gates of a move between countries, one test per country row of
 * the 1965-66 snapshot (data in transfers/markets.json, placeholders), each gate with its why line; a domestic move
 * (one country, the home nations, a free man) asks no gate; the move paths (Poaching's approach and its day,
 * Signings) refuse what a gate refuses, for AI clubs and the player's alike (D31).
 */
class TransferGatesTests extends BaseTest {

    private static final LocalDate OCT_1965 = LocalDate.of(1965, 10, 1);
    private static final LocalDate OCT_1966 = LocalDate.of(1966, 10, 1);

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

    private Player man(Club at, String nationality, int born) {
        Player p = new Player();
        p.setId(game.getIdAllocator().nextId());
        Person person = new Person();
        person.setId(p.getId());
        person.setName("A");
        person.setLastname("Man");
        person.setBirthDate(LocalDateTime.of(born, 1, 1, 0, 0));
        person.setCountry(nationality != null ? country(nationality) : null);
        p.setPerson(person);
        if (at != null) {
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
        }
        return p;
    }

    private static TransferGates.Gate gate(TransferGates.Result r, String which) {
        for (TransferGates.Gate g : r.gates()) {
            if (g.gate().equals(which)) {
                return g;
            }
        }
        throw new AssertionError("no " + which + " gate");
    }

    private static void allLinesWritten(TransferGates.Result r) {
        assertEquals(3, r.gates().size(), "exit, clearance, entry");
        for (String why : r.whyLines()) {
            assertTrue(why != null && !why.isBlank() && !why.contains("trf10_") && !why.contains("{"), why);
        }
    }

    // ------------------------------------------------------------------------------------------------ domestic

    @Test
    void aDomesticMoveAsksNoGate() {
        Club arsenal = club("Arsenal", "england");
        Club spurs = club("Spurs", "england");
        Club celtic = club("Celtic", "scotland");
        Player italian = man(arsenal, "italy", 1940);
        TransferGates.Result same = TransferGates.check(italian, arsenal, spurs, OCT_1966);
        assertTrue(same.domestic() && same.gates().isEmpty() && same.allowed(), "one country: no gate");
        assertTrue(TransferGates.check(italian, arsenal, celtic, OCT_1966).domestic(), "the home nations: one market");
        assertTrue(TransferGates.check(man(null, "italy", 1940), null, spurs, OCT_1966).domestic(),
                "a free man has no club to leave");
        assertNull(TransferGates.refusal(italian, arsenal, spurs, OCT_1966));
    }

    // ------------------------------------------------------------------------------------------------ §7 rows

    @Test
    void englandWantsTwoYearsResidenceButTakesHomeNationsMen() {
        Club juve = club("Juventus", "italy");
        Club arsenal = club("Arsenal", "england");
        TransferGates.Result r = TransferGates.check(man(juve, "italy", 1940), juve, arsenal, OCT_1965);
        allLinesWritten(r);
        assertTrue(gate(r, TransferGates.EXIT).passed(), "Italy lets its men go");
        assertTrue(gate(r, TransferGates.CLEARANCE).passed());
        assertFalse(r.allowed());
        assertEquals(TransferGates.ENTRY, r.refusal().gate());
        assertTrue(r.why().contains("The Football Association") && r.why().contains("2 years' residence"), r.why());
        // a Scot coming home from Italy is not foreign to the FA (home nations)
        TransferGates.Result scot = TransferGates.check(man(juve, "scotland", 1940), juve, arsenal, OCT_1965);
        assertTrue(scot.allowed(), scot.whyLines().toString());
        assertTrue(gate(scot, TransferGates.ENTRY).why().contains("one of its own"));
        // before 1931 the FA registered men from abroad freely
        assertTrue(TransferGates.allowed(man(juve, "italy", 1900), juve, arsenal, LocalDate.of(1925, 10, 1)));
    }

    @Test
    void englandLetsItsMenGoAbroad() {
        Club arsenal = club("Arsenal", "england");
        Club torino = club("Torino", "italy");
        TransferGates.Result r = TransferGates.check(man(arsenal, "scotland", 1940), arsenal, torino,
                LocalDate.of(1961, 7, 1));
        allLinesWritten(r);
        assertTrue(gate(r, TransferGates.EXIT).why().startsWith("The Football Association lets"), r.whyLines().toString());
        assertTrue(gate(r, TransferGates.CLEARANCE).why().contains("through FIFA"));
        assertTrue(r.allowed(), "Law to Torino 1961: no Italian row yet, entry open");
    }

    @Test
    void scotlandRegistersMenFromAbroad() {
        Club boca = club("Boca", "argentina");
        Club celtic = club("Celtic", "scotland");
        TransferGates.Result r = TransferGates.check(man(boca, "argentina", 1940), boca, celtic, OCT_1965);
        allLinesWritten(r);
        assertTrue(r.allowed(), r.whyLines().toString());
        assertTrue(gate(r, TransferGates.ENTRY).why().startsWith("The Scottish FA registers players from abroad"));
        assertTrue(gate(r, TransferGates.EXIT).why().startsWith("The Argentine FA"));
    }

    @Test
    void argentinaExportsToItalyAndTakesNeighbours() {
        Club river = club("River", "argentina");
        Club juve = club("Juventus", "italy");
        TransferGates.Result sivori = TransferGates.check(man(river, "argentina", 1935), river, juve, OCT_1965);
        allLinesWritten(sivori);
        assertTrue(sivori.allowed(), "a quota place free: " + sivori.whyLines());
        assertTrue(gate(sivori, TransferGates.ENTRY).why().contains("allows 2 foreign players a club; Juventus has 0"));
        Club penarol = club("Penarol", "uruguay");
        TransferGates.Result uru = TransferGates.check(man(penarol, "uruguay", 1940), penarol, river, OCT_1965);
        assertTrue(uru.allowed(), "Argentina's entry is open: " + uru.whyLines());
    }

    @Test
    void italyFillsItsQuotaThenClosesInSummer1966() {
        Club river = club("River", "argentina");
        Club inter = club("Inter", "italy");
        man(inter, "spain", 1938);
        man(inter, "brazil", 1938);
        TransferGates.Result full = TransferGates.check(man(river, "argentina", 1940), river, inter, OCT_1965);
        assertFalse(full.allowed());
        assertTrue(full.why().contains("Inter already has 2"), full.why());
        // an oriundo counts as Italian
        Player oriundo = man(river, "argentina", 1940);
        oriundo.getPerson().setParentsOrigin("italy");
        assertTrue(TransferGates.allowed(oriundo, river, inter, OCT_1965));
        // from 1 July 1966 no new foreigner, whatever the books
        Club roma = club("Roma", "italy");
        TransferGates.Result shut = TransferGates.check(man(river, "argentina", 1940), river, roma, OCT_1966);
        assertFalse(shut.allowed());
        assertEquals("The Italian federation registers no new foreign players.", shut.why());
        assertFalse(TransferGates.allowed(oriundo, river, roma, OCT_1966), "Q-ER66-4: local by registered nationality");
        assertTrue(TransferGates.allowed(man(river, "italy", 1940), river, roma, OCT_1966), "an Italian-registered oriundo");
        // Italy's own men leave freely
        assertTrue(gate(TransferGates.check(man(roma, "italy", 1940), roma, river, OCT_1966), TransferGates.EXIT)
                .passed());
    }

    @Test
    void italyShutFor1967To1980ThenOneForeigner() {
        Club river = club("River", "argentina");
        Club roma = club("Roma", "italy");
        Player argentine = man(river, "argentina", 1940);
        assertFalse(TransferGates.eraAllowsForeigners("italy", LocalDate.of(1967, 3, 1)), "the era parameter");
        assertTrue(TransferGates.eraAllowsForeigners("italy", LocalDate.of(1965, 3, 1)));
        assertTrue(TransferGates.eraAllowsForeigners("england", LocalDate.of(1967, 3, 1)), "scoped by country");
        assertFalse(TransferGates.allowed(argentine, river, roma, LocalDate.of(1967, 3, 1)), "Italy 1967 refuses a foreigner");
        assertTrue(TransferGates.allowed(man(river, "italy", 1940), river, roma, LocalDate.of(1967, 3, 1)), "an oriundo registered Italian");
        assertTrue(TransferGates.closedEntryLine(roma, LocalDate.of(1970, 3, 1)) != null);
        assertTrue(TransferGates.allowed(argentine, river, roma, LocalDate.of(1981, 3, 1)), "reopened with a quota of one");
        assertNull(TransferGates.closedEntryLine(roma, LocalDate.of(1981, 3, 1)));
    }

    @Test
    void spainIsClosedFrom1962To1973OriundosAllowed() {
        Club river = club("River", "argentina");
        Club madrid = club("Real Madrid", "spain");
        Player argentine = man(river, "argentina", 1940);
        assertTrue(TransferGates.allowed(argentine, river, madrid, LocalDate.of(1961, 7, 1)), "before the ban");
        TransferGates.Result r = TransferGates.check(argentine, river, madrid, OCT_1965);
        allLinesWritten(r);
        assertEquals("The Spanish federation registers no new foreign players.", r.why());
        Player oriundo = man(river, "argentina", 1940);
        oriundo.getPerson().setParentsOrigin("spain");
        assertFalse(TransferGates.allowed(oriundo, river, madrid, OCT_1965), "registered nationality decides (Q-ER66-4)");
        assertTrue(TransferGates.allowed(man(river, "spain", 1940), river, madrid, OCT_1965));
        assertNull(TransferGates.closedEntryLine(river, OCT_1965), "Argentina is open");
        assertTrue(TransferGates.closedEntryLine(madrid, OCT_1965).contains("registers no new foreign players"));
        assertNull(TransferGates.closedEntryLine(madrid, LocalDate.of(1974, 1, 1)), "Spain 1974 accepts");
        assertTrue(TransferGates.allowed(argentine, river, madrid, LocalDate.of(1973, 10, 1)), "reopened 1973");
    }

    @Test
    void westGermanyTakesTwoForeignersAClub() {
        Club inter = club("Inter", "italy");
        Club koln = club("Koln", "west-germany");
        man(koln, "austria", 1938);
        assertTrue(TransferGates.allowed(man(inter, "italy", 1940), inter, koln, OCT_1965), "one place left");
        man(koln, "netherlands", 1938);
        assertFalse(TransferGates.allowed(man(inter, "italy", 1940), inter, koln, OCT_1965), "two: full");
    }

    @Test
    void stateFootballLetsNoManOutAndNoneIn() {
        Club dynamo = club("Dynamo", "soviet-union");
        Club milan = club("Milan", "italy");
        TransferGates.Result out = TransferGates.check(man(dynamo, "soviet-union", 1935), dynamo, milan, OCT_1965);
        allLinesWritten(out);
        assertEquals(TransferGates.EXIT, out.refusal().gate());
        assertEquals("The Soviet football federation lets no player sign for a club abroad.", out.why());
        Club ferencvaros = club("Ferencvaros", "hungary");
        assertEquals(TransferGates.EXIT, TransferGates.check(man(ferencvaros, "hungary", 1935), ferencvaros, milan,
                OCT_1965).refusal().gate());
        TransferGates.Result in = TransferGates.check(man(milan, "italy", 1940), milan, dynamo, OCT_1965);
        assertEquals(TransferGates.ENTRY, in.refusal().gate());
    }

    @Test
    void yugoslaviaLetsAManGoFromTwentyEight() {
        Club partizan = club("Partizan", "yugoslavia");
        Club ajax = club("Ajax", "netherlands");
        TransferGates.Result young = TransferGates.check(man(partizan, "yugoslavia", 1940), partizan, ajax, OCT_1965);
        assertFalse(young.allowed());
        assertEquals("The Yugoslav FA lets a player sign abroad only from the age of 28; he is 25.", young.why());
        TransferGates.Result old = TransferGates.check(man(partizan, "yugoslavia", 1935), partizan, ajax, OCT_1965);
        assertTrue(old.allowed(), old.whyLines().toString());
        assertTrue(gate(old, TransferGates.EXIT).why().contains("he is 30"));
    }

    @Test
    void scandinavianAmateursAreFreeToLeave() {
        Club ifk = club("IFK", "sweden");
        Club milan = club("Milan", "italy");
        TransferGates.Result r = TransferGates.check(man(ifk, "sweden", 1935), ifk, milan, OCT_1965);
        allLinesWritten(r);
        assertTrue(gate(r, TransferGates.EXIT).passed());
        assertTrue(gate(r, TransferGates.EXIT).why().startsWith("The football association of"), r.whyLines().toString());
    }

    @Test
    void portugalCountsItsColoniesAndFranceToo() {
        assertTrue(TransferGates.ownMan(man(null, "mozambique", 1942), "portugal", List.of("citizen", "colonial"),
                "portugal"), "Eusebio counts as Portuguese");
        assertFalse(TransferGates.ownMan(man(null, "brazil", 1942), "portugal", List.of("citizen", "colonial"),
                "portugal"));
        assertTrue(TransferGates.ownMan(man(null, "algeria", 1942), "france", List.of("colonial"), "france"));
        // nationality unknown: taken as the country of the club he plays for
        assertTrue(TransferGates.ownMan(man(null, null, 1942), "portugal", List.of("citizen"), "portugal"));
    }

    // ------------------------------------------------------------------------------------------------ clearance

    @Test
    void clearanceBeforeFifaOutsideFifaAndTheBars() {
        Club genoa = club("Genoa", "italy");
        Club queens = club("Queen's Park", "scotland");
        Club millonarios = club("Millonarios", "colombia");
        Club arsenal = club("Arsenal", "england");
        // 1890: no FIFA, no clearance needed; an SFA bar closes Scotland to him
        Player scot = man(genoa, "scotland", 1865);
        TransferGates.Result before = TransferGates.check(scot, genoa, queens, LocalDate.of(1890, 9, 1));
        assertTrue(before.allowed());
        assertTrue(gate(before, TransferGates.CLEARANCE).why().contains("before FIFA"));
        Bars.barBySfa(scot, LocalDate.of(1889, 9, 1));
        TransferGates.Result barred = TransferGates.check(scot, genoa, queens, LocalDate.of(1890, 9, 1));
        assertEquals(TransferGates.CLEARANCE, barred.refusal().gate());
        assertTrue(barred.why().startsWith("No clearance. Barred by the SFA"), barred.why());
        assertTrue(TransferGates.allowed(scot, genoa, arsenal, LocalDate.of(1890, 9, 1)), "the SFA bars only Scotland");
        // a FIFA bar closes every country
        Player defector = man(genoa, "hungary", 1927);
        defector.getPerson().getBars().add(new PersonBar(PersonBar.KIND_PROFESSIONAL, "fifa",
                LocalDate.of(1957, 1, 1), LocalDate.of(1958, 7, 1), "defected"));
        assertFalse(TransferGates.allowed(defector, genoa, arsenal, LocalDate.of(1957, 9, 1)));
        assertTrue(TransferGates.allowed(defector, genoa, millonarios, LocalDate.of(1958, 9, 1)), "the ban lifted");
        // 1950: the DiMayor is outside FIFA: he goes without clearance, an outlaw at home
        TransferGates.Result dorado = TransferGates.check(man(arsenal, "england", 1920), arsenal, millonarios,
                LocalDate.of(1950, 5, 1));
        assertTrue(dorado.allowed());
        assertTrue(gate(dorado, TransferGates.CLEARANCE).why().contains("outside FIFA")
                && gate(dorado, TransferGates.CLEARANCE).why().contains("outlaw"), dorado.whyLines().toString());
        assertTrue(gate(TransferGates.check(man(millonarios, "argentina", 1926), millonarios, arsenal,
                LocalDate.of(1952, 9, 1)), TransferGates.CLEARANCE).why().contains("outside FIFA"));
        assertTrue(gate(TransferGates.check(man(millonarios, "argentina", 1926), millonarios, genoa,
                LocalDate.of(1955, 9, 1)), TransferGates.CLEARANCE).why().contains("through FIFA"), "back in FIFA");
    }

    // ------------------------------------------------------------------------------------------------ move paths

    @Test
    void anApproachDueAfterTheDoorClosesEndsWithHimStaying() {
        Club river = club("River", "argentina");
        Club roma = club("Roma", "italy");
        Player p = man(river, "argentina", 1940);
        LocalDateTime made = LocalDateTime.of(1966, 6, 27, 4, 0);
        Approach a = Poaching.make(game, roma, river, p, 6000, made);
        Poaching.letGo(a);
        Poaching.resolve(game, made.plusDays(Poaching.ANSWER_DAYS), RandomSource.seeded(3L));
        assertEquals(Approach.STAYED, a.getStatus(), "the FIGC closed on 1 July: he cannot be registered");
        assertTrue(river.getPlayers().contains(p) && !roma.getPlayers().contains(p));
    }

    @Test
    void aSigningFromAClubAbroadIsRefusedByTheGates() {
        Club dynamo = club("Dynamo", "soviet-union");
        Club milan = club("Milan", "italy");
        Player p = man(dynamo, "soviet-union", 1935);
        assertTrue(Signings.gateRefuses(game, milan, p, OCT_1965));
        Club spurs = club("Spurs", "england");
        Player free = man(null, "soviet-union", 1935);
        assertFalse(Signings.gateRefuses(game, spurs, free, OCT_1965), "a free man asks no gate");
        assertFalse(Signings.gateRefuses(game, milan, man(club("Torino", "italy"), "italy", 1940), OCT_1965),
                "domestic");
    }
}

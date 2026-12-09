package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.recruitment.ForeignSheet;
import com.rndmodgames.futtoboru.engine.recruitment.Registrations;
import com.rndmodgames.futtoboru.engine.recruitment.Residency;
import com.rndmodgames.futtoboru.engine.recruitment.TransferFees;
import com.rndmodgames.futtoboru.engine.recruitment.TransferGates;
import com.rndmodgames.futtoboru.engine.recruitment.TransferMarkets;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * TRF-13 (D73, TRANSFERS_ABROAD 6.1): Argentina's professional era. Strict amateurism to the professional league of
 * 31 May 1931 (amateur.status from the market row, not the AAFL's amateurUntil day); from then the top division pays
 * and holds its men by the pase (a fee passes), the amateur association below it stays amateur; the merger of
 * 3 November 1934 makes every level professional, with a foreigners' quota from the market row. And the gap TRF-12
 * left: a free foreigner joining a club under RESIDENCY(n) starts his clock on arrival and is registered to play once
 * n years have run. England and the Scots of an English start are unchanged.
 */
class ArgentinaProfessionalEraTests extends BaseTest {

    private static final LocalDate DEC_1930 = LocalDate.of(1930, 12, 1);
    private static final LocalDate JUN_1931 = LocalDate.of(1931, 6, 1);
    private static final LocalDate MERGER = LocalDate.of(1934, 11, 3);

    private final SaveGame game = new SaveGame();
    private long ids = 950_000L;

    private static Country country(String id) {
        Country c = new Country();
        c.setDataId(id);
        return c;
    }

    private Club club(String name, String countryId) {
        Club c = new Club(name);
        c.setId(ids++);
        c.setDataId(name);
        c.setCountry(country(countryId));
        c.setClubBalance(new BigDecimal("5000"));
        return c;
    }

    private Player man(Club at, String nationality) {
        Player p = new Player();
        p.setId(ids++);
        Person person = new Person();
        person.setId(p.getId());
        person.setName("Man");
        person.setLastname(nationality + p.getId());
        person.setBirthDate(LocalDateTime.of(1905, 1, 1, 0, 0));
        person.setCountry(country(nationality));
        p.setPerson(person);
        if (at != null) {
            at.getPlayers().add(p);
        }
        return p;
    }

    private static League league(String dataId, int level, Club... clubs) {
        League l = new League();
        l.setDataId(dataId);
        l.setName(dataId);
        l.setLevel(level);
        l.setLeagueClubs(new ArrayList<>(List.of(clubs)));
        return l;
    }

    /** a world of two Argentine divisions: River in the top one, Lanus below it */
    private Club[] argentineWorld() {
        Club river = club("River", "argentina");
        Club lanus = club("Lanus", "argentina");
        Authority main = new Authority();
        main.setLeagues(new ArrayList<>(List.of(league("argentine-primera-division", 1, river),
                league("trf13-argentine-second", 2, lanus))));
        game.setMainAuthority(main);
        game.setAllClubs(new ArrayList<>(List.of(river, lanus)));
        return new Club[] { river, lanus };
    }

    @Test
    void before1931EveryArgentineClubIsStrictlyAmateur() {
        Club[] w = argentineWorld();
        for (Club c : w) {
            assertTrue(Amateurism.strict(game, c, DEC_1930), c.getName());
            assertFalse(TransferFees.retainAndTransfer(game, c, DEC_1930), "members are free to leave");
            assertFalse(Registrations.professionalsAllowed(game, c, DEC_1930), "no professionals");
        }
        assertTrue(Amateurism.strict(game, w[0], LocalDate.of(1931, 5, 30)),
                "amateur.status holds to the professional league, past the AAFL's amateurUntil year");
        assertEquals("STRICT", TransferMarkets.at("argentina", DEC_1930).amateur());
    }

    @Test
    void the1931ProfessionalLeagueBringsThePaseAndAFee() {
        Club[] w = argentineWorld();
        Club river = w[0];
        Club lanus = w[1];
        TransferMarkets.Market row = TransferMarkets.at("argentina", JUN_1931);
        assertEquals("PASE", row.system());
        assertEquals("NONE", row.amateur(), "amateur.status off");
        assertEquals(1, row.professionalLevels(), "two bodies: only the top division is the professional league's");

        assertEquals(Amateurism.NONE, Amateurism.status(game, river, JUN_1931));
        assertTrue(TransferFees.retainAndTransfer(game, river, JUN_1931), "the club owns his pase: a sale needs a fee");
        assertTrue(Registrations.professionalsAllowed(game, river, JUN_1931));

        assertTrue(Amateurism.strict(game, lanus, JUN_1931), "the amateur association below the professional league");
        assertFalse(TransferFees.retainAndTransfer(game, lanus, JUN_1931));
        assertTrue(Amateurism.strict(game, club("Nowhere", "argentina"), JUN_1931), "a club in no league likewise");
    }

    @Test
    void the1934MergerMakesEveryLevelProfessionalWithAQuota() {
        Club[] w = argentineWorld();
        Club lanus = w[1];
        assertFalse(Amateurism.strict(game, lanus, MERGER), "one professional body at every level");
        assertTrue(TransferFees.retainAndTransfer(game, lanus, MERGER), "the pase everywhere");
        assertTrue(Amateurism.strict(game, lanus, MERGER.minusDays(1)), "the day before, still two bodies");

        TransferMarkets.Market row = TransferMarkets.at("argentina", MERGER);
        assertEquals("QUOTA", row.foreignImport());
        assertEquals(0, row.professionalLevels());
        int quota = row.foreignQuota();
        Club penarol = club("Penarol", "uruguay");
        Player uruguayan = man(penarol, "uruguay");
        assertTrue(TransferGates.allowed(uruguayan, penarol, lanus, MERGER), "room under the quota");
        for (int i = 0; i < quota; i++) {
            man(lanus, "paraguay");
        }
        TransferGates.Gate refused = TransferGates.check(uruguayan, penarol, lanus, MERGER).refusal();
        assertEquals(TransferGates.ENTRY, refused.gate(), "the quota is full");
        assertTrue(TransferGates.allowed(man(penarol, "argentina"), penarol, lanus, MERGER), "an Argentine always");
        assertTrue(TransferGates.allowed(uruguayan, penarol, lanus, DEC_1930.plusYears(1)),
                "no quota between 1931 and the merger");
    }

    @Test
    void argentina1965HasNoForeignSigningBlockButASourcedCapStillBlocks() {
        LocalDate day = LocalDate.of(1965, 8, 1);
        Club[] w = argentineWorld();
        Club lanus = w[1];
        Club penarol = club("Penarol", "uruguay");
        Player uruguayan = man(penarol, "uruguay");
        assertEquals("OPEN", TransferMarkets.at("argentina", day).foreignImport());
        for (int i = 0; i < 8; i++) { // a 4th and an 8th foreigner: the gate AI offers and the player share
            assertTrue(TransferGates.allowed(uruguayan, penarol, lanus, day), "foreigner no. " + (i + 1));
            man(lanus, "paraguay");
        }
        Club inter = club("Inter", "italy");
        Club ifk = club("IFK", "sweden");
        Player swede = man(ifk, "sweden");
        LocalDate it = LocalDate.of(1965, 9, 1);
        assertEquals("QUOTA", TransferMarkets.at("italy", it).foreignImport());
        for (int i = 0; i < TransferMarkets.at("italy", it).foreignQuota(); i++) {
            man(inter, "sweden");
        }
        assertFalse(TransferGates.allowed(swede, ifk, inter, it), "a sourced-cap country still blocks");
    }

    @Test
    void englandAndTheScotsOfAnEnglishStartAreUnchanged() {
        Club villa = club("Aston Villa", "england");
        Club queens = club("Queen's Park", "scotland");
        assertFalse(Amateurism.strict(game, villa, LocalDate.of(1890, 1, 1)));
        assertFalse(Amateurism.strict(game, villa, JUN_1931));
        // SCOT-PLAY-2 (BOOK3PRO, merged after TRF-13 branched): the Scots are amateur in English careers too (SFA until 1893)
        assertTrue(Amateurism.strict(game, queens, LocalDate.of(1890, 1, 1)),
                "the SFA's amateurism holds for Scottish clubs in an English career as well (SCOT-PLAY-2)");
    }

    // ------------------------------------------------------------------------------------------------ free men

    @Test
    void aFreeForeignerStartsHisClockOnArrivalAndRegistersAfterTwoYears() {
        Club arsenal = club("Arsenal", "england");
        LocalDate arrival = LocalDate.of(1932, 8, 1);
        Player german = man(null, "germany");
        Residency.arrive(game, german, null, arsenal, arrival);
        arsenal.getPlayers().add(german);
        assertEquals("england", german.getPerson().getResidentIn(), "his clock starts in England");
        assertEquals(arrival.atStartOfDay(), german.getPerson().getResidentSince());
        assertTrue(ForeignSheet.residencyBarred(german, arsenal, arrival.plusYears(1)), "one year of two");
        assertFalse(Residency.registered(german, arsenal, arrival.plusYears(2).minusDays(1)));
        assertTrue(Residency.registered(german, arsenal, arrival.plusYears(2)), "two years run: registered to play");
    }

    @Test
    void aFreeManWhoLivesHereOrNeedsNoResidenceStartsNothing() {
        Club arsenal = club("Arsenal", "england");
        Club spurs = club("Spurs", "england");
        game.setAllClubs(new ArrayList<>(List.of(arsenal, spurs)));
        LocalDate day = LocalDate.of(1932, 8, 1);

        Player scot = man(null, "scotland");
        Residency.arrive(game, scot, null, arsenal, day);
        assertNull(scot.getPerson().getResidentIn(), "a home-nations man is not foreign");

        Player early = man(null, "germany");
        Residency.arrive(game, early, null, arsenal, LocalDate.of(1930, 8, 1));
        assertNull(early.getPerson().getResidentIn(), "before the 1931 rule nothing is read");

        Player settled = man(null, "germany");
        settled.getPerson().setPreviousClubId(spurs.getId());
        Residency.arrive(game, settled, null, arsenal, day);
        assertNull(settled.getPerson().getResidentIn(), "his last club played in England: he lives here");

        Player resident = man(null, "germany");
        resident.getPerson().setResidentIn("england");
        resident.getPerson().setResidentSince(LocalDateTime.of(1930, 1, 1, 0, 0));
        Residency.arrive(game, resident, null, arsenal, day);
        assertEquals(LocalDateTime.of(1930, 1, 1, 0, 0), resident.getPerson().getResidentSince(), "his clock runs on");
    }
}

package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * TRF-12 (D73, TRANSFERS_ABROAD 2.1, 2.2 and 5.4): the residency clock (set on a move abroad, the entry gate passes
 * once n years have run, the team sheet keeps a man out until then) and the foreigners allowed in one team sheet
 * (Italy and Spain rows, placeholders): the sheet refuses an over-quota foreigner with a why line, the kick-off sheet
 * of any club (AI alike, D31) obeys, and domestic and pre-rule play reads nothing.
 */
class ResidencyQuotaTests extends BaseTest {

    private static final LocalDate OCT_1965 = LocalDate.of(1965, 10, 2);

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
        person.setName("Man");
        person.setLastname(nationality + p.getId());
        person.setBirthDate(LocalDateTime.of(1940, 1, 1, 0, 0));
        person.setCountry(country(nationality));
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

    /** a league match of {@code club} in competition {@code dataId} on {@code day} */
    private Match leagueMatch(Club club, String dataId, LocalDate day) {
        if (game.getAllLeagues() == null) {
            game.setAllLeagues(new ArrayList<>());
        }
        Competition comp = new Competition();
        comp.setId(game.getIdAllocator().nextId());
        comp.setName(dataId);
        comp.setDataId(dataId);
        game.getAllLeagues().add(comp);
        Match m = new Match();
        m.setCompetitionId(comp.getId());
        m.setHomeClubId(club.getId());
        m.setMatchDateTime(day.atTime(15, 0));
        return m;
    }

    /** a sheet naming the club's first eleven men, in squad order */
    private static TeamSheet sheetOf(Club club, List<Player> men) {
        TeamSheet sheet = new TeamSheet(club.getId(), TeamShape.values()[0], null);
        for (int s = 0; s < TeamShape.SLOTS && s < men.size(); s++) {
            sheet.setPlayerId(s, men.get(s).getId());
        }
        return sheet;
    }

    private static void written(String why) {
        assertNotNull(why);
        assertTrue(!why.isBlank() && !why.contains("trf12_") && !why.contains("{"), why);
    }

    // ------------------------------------------------------------------------------------------------ the clock

    @Test
    void aMoveAbroadStartsTheClockAndADomesticMoveKeepsIt() {
        Club juve = club("Juventus", "italy");
        Club torino = club("Torino", "italy");
        Club arsenal = club("Arsenal", "england");
        Player italian = man(juve, "italy");
        assertEquals(Residency.ALWAYS, Residency.years(italian, juve, "italy", OCT_1965), "no clock: always lived here");
        assertEquals(0, Residency.years(italian, juve, "england", OCT_1965), "and never in England");

        Residency.arrive(italian, juve, torino, OCT_1965);
        assertNull(italian.getPerson().getResidentIn(), "a move inside one country starts nothing");
        Residency.arrive(italian, null, torino, OCT_1965);
        assertNull(italian.getPerson().getResidentIn(), "a free man joining a club at home starts nothing");

        Residency.arrive(italian, juve, arsenal, OCT_1965);
        assertEquals("england", italian.getPerson().getResidentIn());
        assertEquals(OCT_1965.atStartOfDay(), italian.getPerson().getResidentSince());
        assertEquals(0, Residency.years(italian, arsenal, "england", OCT_1965.plusYears(1).minusDays(1)));
        assertEquals(1, Residency.years(italian, arsenal, "england", OCT_1965.plusYears(1)));
        assertEquals(0, Residency.years(italian, arsenal, "italy", OCT_1965.plusYears(1)), "he left Italy");
    }

    @Test
    void theEntryGatePassesOnceTwoYearsResidenceHaveRun() {
        Club juve = club("Juventus", "italy");
        Club arsenal = club("Arsenal", "england");
        Player italian = man(juve, "italy");
        TransferGates.Gate entry = TransferGates.check(italian, juve, arsenal, OCT_1965).refusal();
        assertNotNull(entry, "never lived in England: refused");
        assertEquals(TransferGates.ENTRY, entry.gate());

        // he has lived in England since summer 1963 (an amateur, the Trautmann path)
        italian.getPerson().setResidentIn("england");
        italian.getPerson().setResidentSince(LocalDateTime.of(1964, 7, 1, 0, 0));
        assertFalse(TransferGates.allowed(italian, juve, arsenal, OCT_1965), "one year of two");
        italian.getPerson().setResidentSince(LocalDateTime.of(1963, 7, 1, 0, 0));
        TransferGates.Result r = TransferGates.check(italian, juve, arsenal, OCT_1965);
        assertTrue(r.allowed(), "two years run: " + r.why());
        String why = r.whyLines().get(2);
        assertTrue(why != null && !why.contains("trf10_") && !why.contains("{"), why);
    }

    @Test
    void theEnglishSheetKeepsOutAForeignerWhoseTwoYearsHaveNotRun() {
        Club arsenal = club("Arsenal", "england");
        List<Player> men = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            men.add(man(arsenal, i == 0 ? "west-germany" : i == 1 ? "scotland" : "england"));
        }
        Player german = men.get(0);
        Match match = leagueMatch(arsenal, "football-league", OCT_1965);
        assertFalse(ForeignSheet.residencyBarred(german, arsenal, OCT_1965), "no clock: he has always lived here");

        german.getPerson().setResidentIn("england");
        german.getPerson().setResidentSince(LocalDateTime.of(1965, 7, 1, 0, 0));
        assertTrue(ForeignSheet.residencyBarred(german, arsenal, OCT_1965), "arrived this summer");
        assertFalse(ForeignSheet.residencyBarred(men.get(1), arsenal, OCT_1965), "a Scot is a home-nations man");
        assertFalse(ForeignSheet.residencyBarred(german, arsenal, LocalDate.of(1930, 10, 1)), "before the 1931 rule");
        assertFalse(ForeignSheet.residencyBarred(german, arsenal, LocalDate.of(1967, 7, 1)), "two years run");

        TeamSheet sheet = sheetOf(arsenal, men);
        TeamSheets.Check check = TeamSheets.check(sheet, arsenal, game, match);
        assertTrue(check.unavailable().stream()
                .anyMatch(u -> u.player() == german && u.reason() == Availability.Reason.FOREIGN), "named");
        String why = ForeignSheet.whyLine(german, arsenal, game, match);
        written(why);
        assertTrue(why.contains("2"), why);
        written(ForeignSheet.refusal(sheet, arsenal, game, match, 0, german));

        ForeignSheet.enforce(sheet, match, arsenal, game);
        assertFalse(sheet.isSelected(german.getId()), "he leaves the eleven");
        assertTrue(sheet.isSelected(men.get(11).getId()), "the twelfth man takes his place");
    }

    // ------------------------------------------------------------------------------------------------ the quota

    private List<Player> italianSquad(Club club, int foreigners) {
        List<Player> men = new ArrayList<>();
        for (int i = 0; i < foreigners; i++) {
            men.add(man(club, "brazil"));
        }
        for (int i = 0; i < 13 - foreigners; i++) {
            men.add(man(club, "italy"));
        }
        return men;
    }

    @Test
    void theItalianSheetRefusesAThirdForeignerWithWhy() {
        Club inter = club("Inter", "italy");
        List<Player> men = italianSquad(inter, 3);
        Match match = leagueMatch(inter, "serie-a", OCT_1965);
        assertEquals(2, ForeignSheet.limit(game, inter, match), "Italy's row: 2 foreigners a sheet (placeholder)");
        assertEquals(0, ForeignSheet.limit(game, inter, null), "no match read: no limit");

        TeamSheet sheet = sheetOf(inter, men.subList(1, 12)); // two Brazilians, nine Italians
        assertTrue(ForeignSheet.overQuota(sheet, inter, game, match).isEmpty(), "two is within the limit");
        Player third = men.get(0);
        int place = 5; // an Italian's place
        String why = ForeignSheet.refusal(sheet, inter, game, match, place, third);
        written(why);
        assertTrue(why.contains("2"), why);
        assertNull(ForeignSheet.refusal(sheet, inter, game, match, 0, third), "in a Brazilian's place he may go");
        assertNull(ForeignSheet.refusal(sheet, inter, game, match, place, men.get(12)), "an Italian always");

        sheet.setPlayerId(place, third.getId()); // forced past the editor (an old sheet): named, and dropped
        assertEquals(List.of(place), ForeignSheet.overQuota(sheet, inter, game, match));
        assertTrue(TeamSheets.check(sheet, inter, game, match).unavailable().stream()
                .anyMatch(u -> u.player() == third && u.reason() == Availability.Reason.FOREIGN));
    }

    @Test
    void anAiKickOffSheetObeysTheQuota() {
        Club milan = club("Milan", "italy");
        List<Player> men = italianSquad(milan, 4);
        Match match = leagueMatch(milan, "serie-a", OCT_1965);
        TeamSheet sheet = sheetOf(milan, men); // four Brazilians picked, as an AI pick might
        ForeignSheet.enforce(sheet, match, milan, game);
        int foreigners = 0;
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Long id = sheet.getPlayerId(s);
            assertNotNull(id, "every place filled");
            if (ForeignSheet.foreigner(TeamSheets.squadById(milan).get(id), milan, OCT_1965)) {
                foreigners++;
            }
        }
        assertEquals(2, foreigners, "the kick-off sheet keeps two foreigners");
        assertTrue(sheet.isSelected(men.get(0).getId()) && sheet.isSelected(men.get(1).getId()),
                "the first two named keep their places");
    }

    @Test
    void spainLimitsTheSheetWhileClosedAndAFriendlyReadsNothing() {
        Club madrid = club("Real Madrid", "spain");
        List<Player> men = new ArrayList<>();
        for (int i = 0; i < 13; i++) {
            men.add(man(madrid, i < 3 ? "hungary" : "spain"));
        }
        Match league = leagueMatch(madrid, "la-liga", OCT_1965);
        TeamSheet sheet = sheetOf(madrid, men);
        assertEquals(List.of(2), ForeignSheet.overQuota(sheet, madrid, game, league), "the third Hungarian");
        Match friendly = new Match();
        friendly.setHomeClubId(madrid.getId());
        friendly.setMatchDateTime(OCT_1965.atTime(15, 0));
        assertTrue(ForeignSheet.overQuota(sheet, madrid, game, friendly).isEmpty(), "a friendly: no rule");
        TeamSheet before = sheetOf(madrid, men);
        Match early = leagueMatch(madrid, "la-liga", LocalDate.of(1960, 10, 2));
        assertTrue(ForeignSheet.overQuota(before, madrid, game, early).isEmpty(), "no Spanish row before 1962");
    }

    @Test
    void domesticPlayReadsNothing() {
        Club villa = club("Aston Villa", "england");
        List<Player> men = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            men.add(man(villa, i < 4 ? "scotland" : "england"));
        }
        Match match = leagueMatch(villa, "football-league", LocalDate.of(1888, 10, 6));
        TeamSheet sheet = sheetOf(villa, men);
        TeamSheet copy = sheet.copy();
        assertEquals(0, ForeignSheet.limit(game, villa, match));
        assertTrue(ForeignSheet.barredIds(game, villa, match).isEmpty());
        ForeignSheet.enforce(sheet, match, villa, game);
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            assertEquals(copy.getPlayerId(s), sheet.getPlayerId(s));
        }
    }
}

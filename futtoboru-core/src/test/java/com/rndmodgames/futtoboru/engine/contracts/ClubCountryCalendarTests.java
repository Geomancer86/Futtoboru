package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.CalendarRules;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;

/**
 * FIX-CAL-COUNTRY: one world, two calendars. In an Argentine 1893 career (engagements on the calendar year) an Irish
 * club keeps England's May-to-April year: its engagements end on 30 April, its retained list opens on 16 April and it
 * rolls over on 1 May, while the Argentine club's end on 31 December, its list opening on 17 December. An England
 * career keeps every British club on May to April.
 */
class ClubCountryCalendarTests extends BaseTest {

    private Club argentine;
    private Club irish;
    private EngineTestWorld world;

    @BeforeEach
    void argentineCareer() {
        assertTrue(CalendarRules.hasOwn("argentina"), "the data gives Argentina its calendar-year season");
        ContractCalendar.useCalendarYear("argentina", Month.APRIL, Month.AUGUST);
        world = new EngineTestWorld(application, 2);
        argentine = world.club(0);
        irish = world.club(1);
        argentine.setCountry(DatabaseLoader.getInstance().getCountryByDataId("argentina"));
        irish.setCountry(DatabaseLoader.getInstance().getCountryByDataId("ireland"));
    }

    @AfterEach
    void england() {
        ContractCalendar.useEngland();
    }

    @Test
    void eachClubsEngagementsFollowItsCountry() {
        assertTrue(ContractCalendar.onCareerCalendar(argentine));
        assertFalse(ContractCalendar.onCareerCalendar(irish));
        assertEquals(LocalDateTime.of(1893, 12, 31, 23, 59, 59), ContractCalendar.seasonEnd(argentine, 1893));
        assertEquals(LocalDateTime.of(1893, 4, 30, 23, 59, 59), ContractCalendar.seasonEnd(irish, 1892));
        assertEquals(LocalDate.of(1893, 12, 17), ContractCalendar.retainedListOpens(argentine, 1893));
        assertEquals(LocalDate.of(1893, 4, 16), ContractCalendar.retainedListOpens(irish, 1892));
        assertEquals(1892, ContractCalendar.seasonOf(irish, LocalDate.of(1893, 1, 1)));
        assertEquals(1893, ContractCalendar.seasonOf(argentine, LocalDate.of(1893, 1, 1)));
        assertTrue(ContractCalendar.isCloseSeason(irish, LocalDate.of(1893, 6, 15)), "an Irish June is summer");
        assertFalse(ContractCalendar.isCloseSeason(argentine, LocalDate.of(1893, 6, 15)), "the Argentine league");
        assertEquals("1893-94", ContractCalendar.seasonName(irish, 1893));
        assertEquals("1893", ContractCalendar.seasonName(argentine, 1893));
        // a question without a club follows the career
        assertEquals(LocalDateTime.of(1893, 12, 31, 23, 59, 59), ContractCalendar.seasonEnd(1893));
    }

    @Test
    void anEnglandCareerKeepsMayToAprilForBritishClubs() {
        ContractCalendar.useEngland();
        Club english = world.club(0);
        english.setCountry(DatabaseLoader.getInstance().getCountryByDataId("england"));
        assertTrue(ContractCalendar.onCareerCalendar(english));
        assertTrue(ContractCalendar.onCareerCalendar(irish));
        assertEquals(LocalDateTime.of(1894, 4, 30, 23, 59, 59), ContractCalendar.seasonEnd(english, 1893));
        assertEquals(LocalDateTime.of(1894, 4, 30, 23, 59, 59), ContractCalendar.seasonEnd(irish, 1893));
    }

    @Test
    void theIrishClubRollsOverOnItsOwnFirstOfMay() {
        engage(argentine, 1893);
        engage(irish, 1892);
        start(argentine);
        assertEquals(LocalDateTime.of(1893, 4, 30, 23, 59, 59), endOf(irish), "not 31 December 1893");

        day(LocalDate.of(1893, 4, 30));
        assertEquals(1892, season(irish), "still the Irish 1892-93 engagements on 30 April");
        day(LocalDate.of(1893, 5, 1));
        assertEquals(1893, season(irish), "the Irish club rolled over to 1893-94");
        assertEquals(LocalDateTime.of(1894, 4, 30, 23, 59, 59), endOf(irish));
        assertEquals(1893, season(argentine), "the Argentine engagements run on");
        assertEquals(LocalDateTime.of(1893, 12, 31, 23, 59, 59), endOf(argentine));
        assertEquals(Integer.valueOf(1893), world.game.getContractsSeason(), "the career's season did not move");
    }

    @Test
    void theRetainedListsOpenInEachCountrysOwnMonth() {
        engage(argentine, 1893);
        engage(irish, 1892);
        start(argentine);
        assertEquals(0, retainedLetters(), "no April list for an Argentine club");
        day(LocalDate.of(1893, 4, 16));
        assertEquals(0, retainedLetters());
        day(LocalDate.of(1893, 12, 17));
        assertEquals(1, retainedLetters(), "the Argentine list opens on 17 December");

        ContractCalendar.useCalendarYear("argentina", Month.APRIL, Month.AUGUST);
        world = new EngineTestWorld(application, 2);
        argentine = world.club(0);
        irish = world.club(1);
        argentine.setCountry(DatabaseLoader.getInstance().getCountryByDataId("argentina"));
        irish.setCountry(DatabaseLoader.getInstance().getCountryByDataId("ireland"));
        engage(argentine, 1893);
        engage(irish, 1892);
        start(irish);
        day(LocalDate.of(1893, 4, 15));
        assertEquals(0, retainedLetters());
        day(LocalDate.of(1893, 4, 16));
        assertEquals(1, retainedLetters(), "the Irish list opens on 16 April");
        assertTrue(world.engine.getContractManager().isRetainedListOpen());
    }

    private void engage(Club club, int season) {
        RandomSource rng = RandomSource.seeded(1893L).fork("club:" + club.getId());
        for (Player p : club.getPlayers()) {
            p.setId(p.getPerson().getId());
            p.getPerson().setName("Man");
            p.getPerson().setLastname("Test");
            p.getPerson().setBirthDate(LocalDateTime.of(1868, 1, 1, 0, 0));
            p.getPerson().setCurrentClubId(club.getId());
            p.getPerson().setCountry(club.getCountry());
            new PlayerAttributeGenerator().generatePlayerAttributes(p, p.getPerson(),
                    LocalDateTime.of(1893, 1, 1, 0, 0), rng.fork("man:" + p.getId()));
            PlayerContract c = new PlayerContract();
            c.setId(world.game.getIdAllocator().nextId());
            c.setPlayerId(p.getId());
            c.setClubId(club.getId());
            c.setContractType(ContractType.PROFESSIONAL);
            c.setSeason(season);
            c.setStartDate(LocalDateTime.of(1893, 1, 1, 0, 0));
            c.setEndDate(ContractCalendar.seasonEnd(club, season));
            c.setWeeklyWage(ContractBand.ofShillings(30));
            c.setSummerWage(ContractBand.ofShillings(0));
            c.setIsActive(true);
            club.addPlayerContract(c);
        }
    }

    private void start(Club mine) {
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
        world.game.setGameStartDate(LocalDateTime.of(1893, 1, 1, 4, 0));
        world.game.setGameDate(LocalDateTime.of(1893, 1, 1, 4, 0));
        assertEquals(1893, world.engine.getContractManager().runningSeason(world.game),
                "the career's season is the Argentine 1893, not the Irish 1892");
    }

    private void day(LocalDate day) {
        LocalDateTime now = day.atTime(4, 0);
        world.game.setGameDate(now);
        world.engine.getContractManager().afterDay(now);
    }

    private static int season(Club club) {
        List<Integer> seasons = new ArrayList<>();
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c != null && c.getSeason() != null && !seasons.contains(c.getSeason())) {
                seasons.add(c.getSeason());
            }
        }
        assertEquals(1, seasons.size(), club.getName() + " engagements of one season: " + seasons);
        return seasons.get(0);
    }

    private static LocalDateTime endOf(Club club) {
        return club.getPlayerContracts().get(0).getEndDate();
    }

    private int retainedLetters() {
        int n = 0;
        for (Message m : world.game.getAllMessages()) {
            if (ContractManager.MESSAGE_RETAINED_LIST.equals(m.getMessageType())) {
                n++;
            }
        }
        return n;
    }
}

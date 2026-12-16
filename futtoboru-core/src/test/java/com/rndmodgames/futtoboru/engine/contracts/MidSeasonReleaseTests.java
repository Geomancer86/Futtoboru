package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateSources;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.finances.Budget;

/**
 * SQD-01: a man released outside April costs his pay to the end of the month, leaves the squad and the books, and is
 * a free agent any club may approach; an AI club deep in debt lets its least-picked man go the same way; no club goes
 * under eleven men.
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class MidSeasonReleaseTests extends BaseTest {

    private static final Position[] TWO_THREE_FIVE = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK,
            Position.HALF_BACK, Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
            Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING };

    private EngineTestWorld world;
    private ContractManager contracts;
    private Club mine;
    private Club ai;
    private final LocalDateTime tenOctober = LocalDateTime.of(1888, 10, 10, 4, 0);

    @BeforeEach
    void setUp() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 4);
        contracts = world.engine.getContractManager();
        mine = world.club(0);
        ai = world.club(1);
        for (Club club : new Club[] { mine, ai }) {
            for (int i = 0; i < (club == ai ? 8 : 3); i++) { // men over the eleven (the League band keeps 16)
                Person person = new Person();
                person.setId(world.game.getIdAllocator().nextId());
                Player extra = new Player();
                extra.setPerson(person);
                club.getPlayers().add(extra);
            }
            for (int i = 0; i < club.getPlayers().size(); i++) {
                Player p = club.getPlayers().get(i);
                p.setId(p.getPerson().getId());
                p.getPerson().setName("Man");
                p.getPerson().setLastname(club.getName() + " " + i);
                p.getPerson().setCurrentClubId(club.getId());
                p.setPosition(i < TWO_THREE_FIVE.length ? TWO_THREE_FIVE[i] : Position.CENTRE_FORWARD);
                PlayerContract c = new PlayerContract();
                c.setId(world.game.getIdAllocator().nextId());
                c.setPlayerId(p.getId());
                c.setClubId(club.getId());
                c.setContractType(ContractType.PROFESSIONAL);
                c.setSeason(1888);
                c.setStartDate(LocalDateTime.of(1888, 5, 1, 4, 0));
                c.setEndDate(ContractCalendar.seasonEnd(1889));
                c.setWeeklyWage(ContractBand.ofShillings(30));
                c.setSummerWage(ContractBand.ofShillings(0));
                club.addPlayerContract(c);
            }
        }
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
        mine.setClubBalance(BigDecimal.valueOf(1000));
        world.game.setGameDate(tenOctober);
    }

    private Player lastMan(Club club) {
        return club.getPlayers().get(club.getPlayers().size() - 1);
    }

    @Test
    void payUpIsWagesToTheEndOfTheMonth() {
        Player man = lastMan(mine);
        PlayerContract c = mine.getContractForPlayer(man.getId());
        // 10 October: 22 days left, four weeks of 30s; a week's pay at least
        assertEquals(30 * 4 * 12, MidSeasonRelease.payUpPence(c, tenOctober.toLocalDate()));
        assertEquals(30 * 12, MidSeasonRelease.payUpPence(c, java.time.LocalDate.of(1888, 10, 31)));
    }

    @Test
    void aClubPaidTheYearRoundPaysThePlayingWageInTheCloseSeason() {
        Player man = lastMan(mine);
        PlayerContract c = mine.getContractForPlayer(man.getId());
        c.setSummerWage(ContractBand.ofShillings(10));
        java.time.LocalDate june = java.time.LocalDate.of(1889, 6, 30); // close season, one week left
        assertEquals(10 * 12, MidSeasonRelease.payUpPence(mine, c, june), "summer pay in the close season");
        mine.setWageScale(BigDecimal.ONE); // PLAY65-01: a pack's stated wage bill, paid year round (FIX-ARG-WAGES)
        assertEquals(30 * 12, MidSeasonRelease.payUpPence(mine, c, june), "the playing wage the year round");
    }

    @Test
    void theCostIsBookedAndHeLeavesTheBooksAndJoinsTheFreeAgents() {
        Player man = lastMan(mine);
        int before = mine.getPlayers().size();
        BigDecimal balance = mine.getClubBalance();
        assertNull(MidSeasonRelease.whyNot(mine, man));
        assertTrue(MidSeasonRelease.release(world.game, mine, man, tenOctober, true));
        assertEquals(before - 1, mine.getPlayers().size());
        assertNull(mine.getContractForPlayer(man.getId()), "his wages stop: no engagement");
        assertEquals(balance.subtract(Shortlists.pounds(1440)), mine.getClubBalance());
        assertTrue(world.game.getFreeAgents().contains(man), "any club may approach him");
        assertNull(man.getPerson().getCurrentClubId());
        assertEquals(mine.getId(), man.getPerson().getPreviousClubId());
    }

    @Test
    void aClubThatCannotPayDoesNotRelease() {
        Player man = lastMan(mine);
        mine.setClubBalance(BigDecimal.ZERO);
        assertFalse(CandidateSources.canAfford(mine, 1440 + 1_000_000));
        mine.setClubBalance(BigDecimal.valueOf(-5000));
        assertFalse(MidSeasonRelease.release(world.game, mine, man, tenOctober, true));
        assertTrue(mine.getPlayers().contains(man), "nothing changed");
        assertNotNull(mine.getContractForPlayer(man.getId()));
    }

    @Test
    void noClubGoesUnderElevenMen() {
        while (mine.getPlayers().size() > MidSeasonRelease.MIN_MEN) {
            assertTrue(MidSeasonRelease.release(world.game, mine, lastMan(mine), tenOctober, true));
        }
        Player man = lastMan(mine);
        assertEquals("release_short_squad", MidSeasonRelease.whyNot(mine, man));
        assertFalse(MidSeasonRelease.release(world.game, mine, man, tenOctober, true));
        assertEquals(MidSeasonRelease.MIN_MEN, mine.getPlayers().size());
    }

    @Test
    void anAiClubDeepInDebtReleasesOneMan() {
        Budget budget = new Budget();
        budget.setFacilityLimit(BigDecimal.valueOf(100));
        ai.setBudget(budget);
        ai.setClubBalance(BigDecimal.valueOf(-150)); // over the facility: level 3
        LocalDateTime firstMonday = LocalDateTime.of(1888, 10, 1, 4, 0);
        world.game.setGameDate(firstMonday);
        int before = ai.getPlayers().size();
        contracts.afterDay(firstMonday);
        assertEquals(before - 1, ai.getPlayers().size());
        assertEquals(14, mine.getPlayers().size(), "the player is asked first, never released for");
        assertEquals(1, world.game.getFreeAgents().size());
        // a month later still in debt: another goes, never below the minimum
        for (int day = 8; day < 29; day++) { // not a first Monday: nobody
            contracts.afterDay(LocalDateTime.of(1888, 10, day, 4, 0));
        }
        assertEquals(before - 1, ai.getPlayers().size());
    }

    @Test
    void aClubInDebtWithAFullSideOfElevenKeepsThem() {
        while (ai.getPlayers().size() > MidSeasonRelease.MIN_MEN) {
            ai.getPlayers().remove(ai.getPlayers().size() - 1);
        }
        Budget budget = new Budget();
        budget.setFacilityLimit(BigDecimal.valueOf(100));
        ai.setBudget(budget);
        ai.setClubBalance(BigDecimal.valueOf(-150));
        assertEquals(0, MidSeasonRelease.aiDaily(world.game, 1888, LocalDateTime.of(1888, 10, 1, 4, 0)));
        assertEquals(MidSeasonRelease.MIN_MEN, ai.getPlayers().size());
    }

    /** FIX-ARGM-07: an AI club in debt with a bill over its means takes at most a tenth off a month; the player's never */
    @Test
    void anAiClubInDebtOverItsMeansTrimsItsBillByAtMostATenth() {
        for (Club club : new Club[] { mine, ai }) {
            for (PlayerContract c : club.getPlayerContracts()) {
                c.setWeeklyWage(ContractBand.ofShillings(200));
            }
        }
        LocalDateTime firstMonday = LocalDateTime.of(1888, 10, 1, 4, 0);
        world.game.setGameDate(firstMonday);
        int season = ContractCalendar.seasonOf(firstMonday.toLocalDate());
        BigDecimal aiBill = ContractTerms.wageBill(ai, false);
        BigDecimal myBill = ContractTerms.wageBill(mine, false);
        ai.setClubBalance(BigDecimal.valueOf(500));
        assertFalse(AiWageTrim.trim(world.game, ai, season, firstMonday.toLocalDate()), "in credit: nothing");
        ai.setClubBalance(BigDecimal.valueOf(-50));
        mine.setClubBalance(BigDecimal.valueOf(-50));
        AiWageTrim.daily(world.game, season, firstMonday.toLocalDate());
        BigDecimal after = ContractTerms.wageBill(ai, false);
        assertTrue(after.compareTo(aiBill) < 0, "the bill came down");
        assertTrue(after.doubleValue() >= aiBill.doubleValue() * 0.88, "by about a tenth at most: " + aiBill + " -> " + after);
        assertEquals(0, myBill.compareTo(ContractTerms.wageBill(mine, false)), "the player's club is untouched");
    }
}

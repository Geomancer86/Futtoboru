package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.finances.ClubBooksTests;
import com.rndmodgames.futtoboru.engine.injuries.InjuryManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-AIMONEY (D31): in the Alliance bot run clubs outside the League sank to £80-£500 in debt and dismissed their
 * secretaries, because every wage vote read only the ground's means, which set no limit outside the Football League:
 * Sheffield Wednesday, whose books carried nothing, turned six amateurs paid in one season. A wage vote now reads the
 * club's books as well ({@link StartingTerms#engagingMeans}), and paid terms to an amateur are voted as a signing (the
 * money in hand); an AI secretary puts no terms his committee would vote down. The same rule for the player's club.
 */
class WageMeansTests extends BaseTest {

    /** a Monday after the rollover, a year of books behind it */
    private static final LocalDateTime MONDAY = LocalDateTime.of(1889, 5, 6, 0, 0);

    /** a club outside the League (no ground means: no authority), twelve amateurs, a year of books */
    private static SaveGame world(double yearResult, BigDecimal balance) {
        SaveGame g = new SaveGame();
        Club c = new Club();
        c.setId(g.getIdAllocator().nextId());
        c.setDataId("witton");
        c.setName("Witton");
        c.setClubBalance(balance);
        g.getAllClubs().add(c);
        g.setGameDate(MONDAY);
        CommitteeManager.ensure(g, c, RandomSource.seeded(3L));
        c.getCommittee().setWageBandPence(300);
        for (int i = 0; i < 12; i++) {
            amateur(g, c, "Man" + i);
        }
        ClubBooksTests.booked(c, 40, yearResult, 4, 0.3);
        return g;
    }

    private static Player amateur(SaveGame g, Club club, String last) {
        Player p = new Player();
        p.setId(g.getIdAllocator().nextId());
        Person person = new Person();
        person.setId(p.getId());
        person.setName("Jack");
        person.setLastname(last);
        person.setBirthDate(LocalDateTime.of(1864, 3, 1, 0, 0));
        person.setCurrentClubId(club.getId());
        p.setPerson(person);
        p.setPosition(Position.values()[club.getPlayers().size() % (Position.LEFT_WING.ordinal() + 1)]); // the 2-3-5 places
        club.getPlayers().add(p);
        PlayerContract c = new PlayerContract(p.getId(), club.getId(), ContractType.AMATEUR);
        c.setId(g.getIdAllocator().nextId());
        c.setSeason(ContractCalendar.seasonOf(MONDAY.toLocalDate()));
        c.setStartDate(MONDAY);
        c.setEndDate(ContractCalendar.seasonEnd(c.getSeason()));
        c.setWeeklyExpenses(ContractBand.ofShillings(2));
        c.setIsActive(true);
        club.addPlayerContract(c);
        return p;
    }

    private static long paidMen(Club c) {
        return c.getPlayerContracts().stream().filter(x -> !x.isAmateur()).count();
    }

    private static int turnedOver40Mondays(SaveGame g) {
        Club c = g.getAllClubs().get(0);
        RandomSource root = RandomSource.seeded(11L);
        LocalDateTime monday = MONDAY;
        for (int week = 0; week < 40; week++) {
            // the game date stays on the books' day: the same year of books judged each Monday
            TurnProfessional.aiDaily(g, monday, root);
            monday = monday.plusWeeks(1);
        }
        return (int) paidMen(c);
    }

    @Test
    void aWageVoteReadsTheBooksOutsideTheLeague() {
        SaveGame lost = world(-150, new BigDecimal("300"));
        Club club = lost.getAllClubs().get(0);
        assertEquals(0, BigDecimal.ZERO.compareTo(StartingTerms.engagingMeans(lost, club, 1889, MONDAY.toLocalDate())),
                "a year that lost £150 on a £2 bill carries nothing");
        Committee.WageDecision d = Committee.approveWage(lost, club, ContractBand.ofShillings(5));
        assertTrue(d.voted(), "within the band, but beyond the books: voted on");
        assertFalse(d.approved(), "a whole excess: " + d);

        SaveGame paid = world(0, new BigDecimal("300"));
        Committee.WageDecision ok = Committee.approveWage(paid, paid.getAllClubs().get(0), ContractBand.ofShillings(5));
        assertFalse(ok.voted(), "a year that paid its way leaves room for 5s: the secretary agrees alone");
    }

    @Test
    void anAiClubWhoseBooksCarryNothingTurnsNobodyPaid() {
        assertEquals(0, turnedOver40Mondays(world(-150, new BigDecimal("300"))),
                "Sheffield Wednesday: no room in the books, no paid men");
    }

    @Test
    void anAiClubInDebtTurnsNobodyPaidEvenWithBooksToSpare() {
        assertEquals(0, turnedOver40Mondays(world(60, new BigDecimal("-80"))),
                "£80 in debt: no new wage, professional or semi-professional");
    }

    @Test
    void anAiClubWithRoomAndMoneyStillTurnsItsAmateursPaid() {
        assertTrue(turnedOver40Mondays(world(60, new BigDecimal("300"))) >= 1,
                "a year in profit and £300 in hand: the band's share of paid men is still sought");
    }

    @Test
    void thePlayersClubIsVotedDownByTheSameBooks() {
        SaveGame g = world(-150, new BigDecimal("300"));
        Club club = g.getAllClubs().get(0);
        Player p = club.getPlayers().get(0);
        TurnProfessional.Terms semi = TurnProfessional.draft(g, club, p, TurnProfessional.SEMI_PROFESSIONAL,
                MONDAY.toLocalDate());
        assertTrue(semi.weekly().signum() > 0);
        TurnProfessional.Result r = TurnProfessional.offer(g, club, p, semi, MONDAY, RandomSource.seeded(4L));
        assertEquals(TurnProfessional.VOTED_DOWN, r.code(), "the same vote as the AI's preview");
        assertFalse(TurnProfessional.forecast(g, club, p, TurnProfessional.SEMI_PROFESSIONAL,
                MONDAY.toLocalDate()).vote().approved(), "and the button's forecast says so");
        assertTrue(club.getContractForPlayer(p.getId()).isAmateur());
    }

    @Test
    void aManJoiningFromNoClubLeavesAHealedInjuryBehind() {
        Player p = new Player();
        PlayerInjury old = new PlayerInjury();
        old.setUntil(LocalDateTime.of(1889, 2, 5, 0, 0));
        p.setInjury(old);
        assertTrue(InjuryManager.overOnJoining(p, LocalDateTime.of(1890, 9, 18, 0, 0)));
        assertEquals(null, p.getInjury());

        PlayerInjury current = new PlayerInjury();
        current.setUntil(LocalDateTime.of(1890, 9, 30, 0, 0));
        p.setInjury(current);
        assertFalse(InjuryManager.overOnJoining(p, LocalDateTime.of(1890, 9, 18, 0, 0)), "still out: he keeps it");
        assertEquals(current, p.getInjury());
    }
}

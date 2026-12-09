package com.rndmodgames.futtoboru.engine.grounds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.GroundWork;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.committee.Motions;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.finances.FriendlyGuarantee;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.SaveGame;

/** ECO-14: floodlights are a ground work offered from the floodlit era; they light weekday friendlies that earn more. */
@Tag("slow")
class FloodlightsTests extends BaseTest {

    private static final LocalDateTime MAY_1889 = LocalDateTime.of(1889, 5, 8, 4, 0);
    private static final LocalDateTime MAY_1957 = LocalDateTime.of(1957, 5, 8, 4, 0);
    /** a Wednesday and a Saturday of the 1957-58 season */
    private static final LocalDate WEDNESDAY = LocalDate.of(1957, 10, 9);
    private static final LocalDate SATURDAY = LocalDate.of(1957, 10, 12);

    private SaveGame game;
    private Club club;
    private ClubCommittee committee;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        club = game.getCurrentClub();
        committee = CommitteeManager.ensure(game, club, application.random());
        committee.getMotions().clear();
        committee.getGroundWorks().clear();
        committee.getGroundBuilt().clear();
        club.setClubBalance(new BigDecimal("50000"));
        club.getStadium().setCapacity(20000);
        committee.setConfidence(90);
        for (CommitteeMember m : committee.getMembers()) {
            m.setGenerosity(1.0);
        }
    }

    /** FU-FLOODLIT: an 1888 start has no flagged ground, so no club is lit and fitting the data builds nothing. */
    @Test
    void anEightyEightStartHasNoLitGround() {
        for (Club c : ContractManager.uniqueClubs(game)) {
            assertFalse(Floodlights.lit(c), c.getName());
        }
        assertEquals(0, Floodlights.fitAll(game, com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getGameData(),
                game.getGameDate().toLocalDate()));
        assertFalse(Floodlights.lit(club));
    }

    private void lightsUp(Club c) {
        c.getCommittee().getGroundBuilt().add(new GroundWork(GroundWorks.FLOODLIGHTS, MAY_1957,
                MAY_1957.plusWeeks(12), GroundWorks.of(GroundWorks.FLOODLIGHTS).costPence(), 0));
    }

    private Club otherClub() {
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != club && c.getStadium() != null) {
                return c;
            }
        }
        throw new IllegalStateException("no other club");
    }

    @Test
    void notOfferedBeforeTheFloodlitEraWithAWhy() {
        assertEquals("motion_ground_dark", GroundWorks.whyNot(club, GroundWorks.FLOODLIGHTS, MAY_1889));
        assertEquals("motion_ground_dark", Motions.whyNot(game, club, GroundWorks.FLOODLIGHTS, MAY_1889));
        assertNull(Motions.put(game, club, GroundWorks.FLOODLIGHTS, MAY_1889, application.random()));
        assertFalse(Floodlights.allowed(club, LocalDate.of(1955, 9, 13)), "the day before the FA's cup ties");
        assertTrue(Floodlights.allowed(club, LocalDate.of(1955, 9, 14)), "FA Cup ties under lights");
        assertTrue(Floodlights.allowed(club, LocalDate.of(1956, 2, 22)), "the League's first floodlit match");
        assertNull(GroundWorks.whyNot(club, GroundWorks.FLOODLIGHTS, MAY_1957), "offered in the 1957 close season");
        assertEquals("motion_ground_season",
                GroundWorks.whyNot(club, GroundWorks.FLOODLIGHTS, LocalDateTime.of(1957, 10, 8, 4, 0)));
    }

    @Test
    void theCostIsBookedAsALedgerRecordAndTheLightsGoUpOnce() {
        BigDecimal before = club.getClubBalance();
        int records = club.getExpensesHistory().size();
        assertTrue(GroundWorks.start(club, GroundWorks.FLOODLIGHTS, MAY_1957));
        BigDecimal cost = Shortlists.pounds(GroundWorks.of(GroundWorks.FLOODLIGHTS).costPence());
        assertEquals(0, before.subtract(club.getClubBalance()).compareTo(cost), "paid from the balance");
        assertEquals(records + 1, club.getExpensesHistory().size(), "one record in the books");
        ClubExpenses e = club.getExpensesHistory().get(club.getExpensesHistory().size() - 1);
        assertEquals(0, e.getAdministrativeExpenses().compareTo(cost), "the record holds the cost");
        assertFalse(Floodlights.lit(club), "not up until built");
        GroundWorks.daily(game, MAY_1957.plusWeeks(12), null);
        assertTrue(Floodlights.lit(club), "up on its date");
        assertEquals(20000, club.getStadium().getCapacity().intValue(), "lights add no room");
        assertEquals("motion_ground_have", GroundWorks.whyNot(club, GroundWorks.FLOODLIGHTS, MAY_1957.plusYears(1)));
    }

    @Test
    void midweekEveningsOnlyWithLights() {
        assertFalse(Floodlights.midweekEvening(club, WEDNESDAY), "no lights: no evening match");
        assertEquals(15, Floodlights.kickOff(club, WEDNESDAY).getHour(), "an afternoon kick-off");
        lightsUp(club);
        assertTrue(Floodlights.midweekEvening(club, WEDNESDAY), "lights up: a Wednesday evening");
        assertEquals(LocalDateTime.of(WEDNESDAY, java.time.LocalTime.of(19, 30)), Floodlights.kickOff(club, WEDNESDAY));
        assertFalse(Floodlights.midweekEvening(club, SATURDAY), "Saturday stays an afternoon");
        assertEquals(15, Floodlights.kickOff(club, SATURDAY).getHour());
        assertFalse(Floodlights.midweekEvening(club, LocalDate.of(1889, 10, 9)), "and never before the era");
    }

    @Test
    void aFloodlitFriendlyBooksItsNightIncomeOnceAndAnAfternoonOneNone() {
        lightsUp(club);
        Club away = otherClub();
        Match night = friendly(away, Floodlights.kickOff(club, WEDNESDAY));
        BigDecimal before = club.getClubBalance();
        FriendlyGuarantee.book(game, night, club, away);
        BigDecimal income = Floodlights.nightsSince(club, null);
        assertEquals(0, income.compareTo(new BigDecimal("300.00")), "30% of a 1000 gate on top");
        BigDecimal paid = night.getGuarantee();
        assertEquals(0, club.getClubBalance().compareTo(before.add(income).subtract(paid)),
                "the night income is on the balance");
        FriendlyGuarantee.book(game, night, club, away);
        assertEquals(0, Floodlights.nightsSince(club, null).compareTo(income), "booked once");

        Match afternoon = friendly(away, SATURDAY.atTime(15, 0));
        FriendlyGuarantee.book(game, afternoon, club, away);
        assertEquals(0, Floodlights.nightsSince(club, null).compareTo(income), "an afternoon friendly earns no night");
    }

    @Test
    void aiClubsLightTheirWeekdayFriendliesByTheSameRule() {
        Club ai = otherClub();
        assertEquals(15, Floodlights.kickOff(ai, WEDNESDAY).getHour());
        lightsUp(ai);
        assertEquals(19, Floodlights.kickOff(ai, WEDNESDAY).getHour());
        assertEquals("motion_ground_dark", GroundWorks.whyNot(ai, GroundWorks.FLOODLIGHTS, MAY_1889),
                "the same why for an AI club");
    }

    @Test
    void theLightsWorthFollowsTheGround() {
        club.getStadium().setCapacity(5000);
        assertEquals("floodlit_value_1", Floodlights.valueKey(club));
        club.getStadium().setCapacity(40000);
        assertEquals("floodlit_value_5", Floodlights.valueKey(club));
        assertNotNull(GroundWorks.of(GroundWorks.FLOODLIGHTS));
    }

    private Match friendly(Club away, LocalDateTime when) {
        Match m = new Match();
        m.setId(game.getIdAllocator().nextId());
        m.setMatchType(Match.FRIENDLY_MATCH);
        m.setHomeClubId(club.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(when);
        m.setMatchRevenue(new BigDecimal("1000"));
        return m;
    }
}

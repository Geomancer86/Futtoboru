package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.ExpectedGate;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.finances.Budget;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GATE-02: season tickets priced at the annual meeting (the same rule for every club), sold and booked at the 1 May
 * rollover, and the holders counted out of the paying sale at League gates.
 */
class SeasonTicketsTests extends BaseTest {

    private static ClubEconomy economy(double leaguePence) {
        ClubEconomy e = ClubEconomy.defaults("league");
        e.setLeagueAdmissionPence(leaguePence);
        return e;
    }

    @Test
    void theUsualPriceIsTheLeagueGateAtEveryHomeMatchLessTheDiscount() {
        assertEquals(36, SeasonTickets.usualPence(economy(4)), "4d x 11 x 0.75 = 33d: the 3s step");
        assertEquals(60, SeasonTickets.usualPence(economy(6)), "6d x 11 x 0.75 = 49.5d: the 5s step");
    }

    @Test
    void theCommitteeAsksMoreInDebtOrAfterAGoodSeasonAndLessAfterAPoorOne() {
        ClubEconomy e = economy(6);
        Club club = new Club("Test");
        club.setClubBalance(new BigDecimal("100"));
        assertEquals(new SeasonTickets.Proposal(60, SeasonTickets.WHY_USUAL), SeasonTickets.propose(club, e, 6, 12));
        assertEquals(new SeasonTickets.Proposal(90, SeasonTickets.WHY_GOOD), SeasonTickets.propose(club, e, 2, 12));
        assertEquals(new SeasonTickets.Proposal(36, SeasonTickets.WHY_POOR), SeasonTickets.propose(club, e, 11, 12));
        Budget b = new Budget();
        b.setFacilityLimit(new BigDecimal("100"));
        club.setBudget(b);
        club.setClubBalance(new BigDecimal("-80"));
        assertEquals(new SeasonTickets.Proposal(90, SeasonTickets.WHY_DEBT), SeasonTickets.propose(club, e, 11, 12),
                "debt comes before the table");
        assertEquals(SeasonTickets.propose(club, e, 11, 12), SeasonTickets.propose(club, e, 11, 12), "deterministic");
    }

    @Test
    void thePlayerMovesThePriceOnlyBeforeHeAnswersTheMeeting() {
        AnnualMeetingRecord r = new AnnualMeetingRecord();
        r.setSeasonTicketPence(60);
        assertTrue(SeasonTickets.step(r, 1));
        assertEquals(90, r.getSeasonTicketPence());
        assertEquals(SeasonTickets.WHY_CHOSEN, r.getSeasonTicketWhy());
        r.setSeasonTicketPence(180);
        assertFalse(SeasonTickets.step(r, 1), "the top step");
        r.setDecided(true);
        assertFalse(SeasonTickets.step(r, -1), "settled");
        assertEquals(180, r.getSeasonTicketPence());
    }

    @Test
    void fewerBuyTheDearerThePrice() {
        ClubEconomy e = economy(4);
        Club club = new Club("Test");
        com.rndmodgames.futtoboru.data.Stadium ground = new com.rndmodgames.futtoboru.data.Stadium();
        ground.setCapacity(10000);
        club.setStadium(ground);
        int usual = SeasonTickets.holders(club, e, 36);
        assertEquals(300, usual, "3% of the ground at the usual price");
        assertTrue(SeasonTickets.holders(club, e, 60) < usual);
        assertTrue(SeasonTickets.holders(club, e, 180) < SeasonTickets.holders(club, e, 60));
        assertEquals(new BigDecimal("45.00"), SeasonTickets.money(300, 36), "300 at 3s");
    }

    @Test
    void theRolloverSellsTheTicketsOnceAndTheBooksExplainTheMoney() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club club = world.club(0);
        club.setClubBalance(new BigDecimal("10"));
        AnnualMeetingRecord r = new AnnualMeetingRecord();
        r.setClubId(club.getId());
        r.setSeasonYear(1888);
        r.setSeasonTicketPence(36);
        world.game.getAnnualMeetings().add(r);
        LocalDateTime may = LocalDateTime.of(1889, 5, 1, 0, 0);
        assertEquals(1, SeasonTickets.bookAll(world.game, 1888, may), "only the club with a meeting");
        int holders = club.getAdmissionChoice().getTicketHolders();
        assertTrue(holders > 0);
        BigDecimal money = SeasonTickets.money(holders, 36);
        assertEquals(0, new BigDecimal("10").add(money).compareTo(club.getClubBalance()));
        assertTrue(club.getExpensesHistory().stream().anyMatch(e -> Shortlists.ONE_OFF.equals(e.getPeriodType())
                && e.getOtherIncome().compareTo(money) == 0), "a one-off income record");
        assertEquals(0, SeasonTickets.bookAll(world.game, 1888, may), "once");
        assertEquals(0, new BigDecimal("10").add(money).compareTo(club.getClubBalance()));
        assertEquals(holders, SeasonTickets.holdersFor(club, LocalDate.of(1889, 10, 5)));
        assertEquals(0, SeasonTickets.holdersFor(club, LocalDate.of(1890, 10, 5)), "one season only");
        assertEquals(0, SeasonTickets.holdersFor(world.club(1), LocalDate.of(1889, 10, 5)));
        String line = SeasonTickets.line(club, LocalDate.of(1889, 10, 5));
        assertTrue(line.contains(Integer.toString(holders)) && line.contains(Money.format(money)), line);
        assertEquals(LanguageModLoader.getValue("tickets_none"), SeasonTickets.line(world.club(1), LocalDate.of(1889, 10, 5)));
    }

    @Test
    void holdersPassOnlyALeagueGateAtHomeAndAreCountedOutOfThePayingSale() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        home.setAdmissionChoice(new com.rndmodgames.futtoboru.data.AdmissionChoice());
        home.getAdmissionChoice().setTickets(1889, 100, 36);
        Match league = world.leagueMatch(home, world.club(1));
        league.setMatchDateTime(LocalDateTime.of(1889, 10, 5, 15, 0));
        assertEquals(100, SeasonTickets.holdersAt(home, league));
        assertEquals(0, SeasonTickets.holdersAt(world.club(1), league), "not at the away club");
        Match friendly = new Match();
        friendly.setMatchType(Match.FRIENDLY_MATCH);
        friendly.setHomeClubId(home.getId());
        friendly.setMatchDateTime(league.getMatchDateTime());
        assertEquals(0, SeasonTickets.holdersAt(home, friendly), "a friendly is paid for");
        int counted = 0;
        for (long d = 7; d >= 0; d--) {
            counted += SeasonTickets.holdersOnDay(100, d);
        }
        assertEquals(100, counted, "every holder counted out once over the selling days");
        assertEquals(0, SeasonTickets.payingToday(5, 100, 3), "never below nothing");
        assertEquals(88, SeasonTickets.payingToday(100, 100, 3));

        world.game.setGameDate(LocalDateTime.of(1889, 9, 20, 12, 0));
        ExpectedGate with = GateBook.forecast(world.game, league, world.game.getGameDate().toLocalDate());
        home.getAdmissionChoice().setTickets(1889, 0, 36);
        ExpectedGate without = GateBook.forecast(world.game, league, world.game.getGameDate().toLocalDate());
        assertTrue(with.getHigh().compareTo(without.getHigh()) < 0, "the gate book expects fewer paying");
    }
}

package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.AdmissionChoice;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.CharityRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.GroundBuilt;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.grounds.GroundWorks;

/**
 * DEPTH-TICKETS: the annual meeting's bands and perks, the summer sale week by week (price, finish, stature, ground,
 * perks), holders at the gate (League and, with the perk, charity ties, paid to the charity) and the AI's same rule.
 */
class DepthTicketsTests extends BaseTest {

    private static ClubEconomy economy(double leaguePence) {
        ClubEconomy e = ClubEconomy.defaults("league");
        e.setLeagueAdmissionPence(leaguePence);
        return e;
    }

    private static Club club(int capacity) {
        Club club = new Club("Test");
        club.setClubBalance(new BigDecimal("100"));
        com.rndmodgames.futtoboru.data.Stadium ground = new com.rndmodgames.futtoboru.data.Stadium();
        ground.setCapacity(capacity);
        club.setStadium(ground);
        return club;
    }

    @Test
    void bandsAndPerksPriceTheTicketAndThePlayerChoosesOnlyBeforeHeAnswers() {
        ClubEconomy e = economy(6); // usual 5s
        assertEquals(36, SeasonTickets.bandPence(e, SeasonTickets.BAND_CHEAP));
        assertEquals(60, SeasonTickets.bandPence(e, SeasonTickets.BAND_FAIR));
        assertEquals(90, SeasonTickets.bandPence(e, SeasonTickets.BAND_DEAR));
        assertEquals(SeasonTickets.BAND_DEAR, SeasonTickets.bandOf(e, 90));
        assertEquals(90, SeasonTickets.pricePence(60, true, false), "a stand seat: half as much again");
        assertEquals(99, SeasonTickets.pricePence(60, true, true));
        AnnualMeetingRecord r = new AnnualMeetingRecord();
        r.setSeasonTicketPence(60);
        r.setSeasonTicketBand(SeasonTickets.BAND_FAIR);
        r.setSeasonTicketCommitteeBand(SeasonTickets.BAND_FAIR);
        assertTrue(SeasonTickets.choose(r, e, SeasonTickets.BAND_DEAR, SeasonTickets.WHY_USUAL));
        assertEquals(90, r.getSeasonTicketPence());
        assertEquals(SeasonTickets.WHY_CHOSEN, r.getSeasonTicketWhy());
        assertTrue(SeasonTickets.choose(r, e, SeasonTickets.BAND_FAIR, SeasonTickets.WHY_USUAL));
        assertEquals(SeasonTickets.WHY_USUAL, r.getSeasonTicketWhy(), "back to the committee's band, its why");
        assertTrue(SeasonTickets.perk(r, true, true));
        assertFalse(SeasonTickets.perk(r, true, true), "no change");
        assertEquals(90, SeasonTickets.pricePence(r));
        r.setDecided(true);
        assertFalse(SeasonTickets.choose(r, e, SeasonTickets.BAND_CHEAP, null), "settled");
        assertFalse(SeasonTickets.perk(r, false, true), "settled");
    }

    @Test
    void theSaleModelFollowsPriceFinishGroundAndPerks() {
        ClubEconomy e = economy(4); // usual 3s
        Club c = club(10000);
        int fair = SeasonTickets.target(null, c, e, 36, false, false, 6, 12);
        assertEquals(300, fair, "3% of the ground, a middling finish, no works, no perks");
        assertTrue(SeasonTickets.target(null, c, e, 60, false, false, 6, 12) < fair, "dearer, fewer");
        assertTrue(SeasonTickets.target(null, c, e, 36, false, false, 1, 12) > fair, "after a good season, more");
        assertTrue(SeasonTickets.target(null, c, e, 36, false, false, 12, 12) < fair, "after a poor one, fewer");
        assertTrue(SeasonTickets.target(null, c, e, 36, false, true, 6, 12) > fair, "the charity ties draw more");
        assertEquals(SeasonTickets.PAVILION_SEATS, SeasonTickets.target(null, c, e, 36, true, false, 6, 12),
                "stand seats: no more than the pavilion without a stand");
        c.getStadium().getBuilt().add(new GroundBuilt(GroundWorks.STAND, "north", 1888, 1500));
        c.getStadium().getBuilt().add(new GroundBuilt(GroundWorks.BANKING, "south", 1888, 2000));
        assertTrue(SeasonTickets.target(null, c, e, 36, false, false, 6, 12) > fair, "a better ground, more");
        assertTrue(SeasonTickets.target(null, c, e, 36, true, false, 6, 12) > SeasonTickets.PAVILION_SEATS,
                "the stand's seats");
        assertEquals(1.0, SeasonTickets.derbyFactor(null, c), "no rivals, no derby pull");
    }

    @Test
    void theSummerSaleSellsWeeklyFrontLoadedAndBooksEveryPenny() {
        assertEquals(10, SeasonTickets.weekShare(10, 1), "the last week sells the rest");
        assertTrue(SeasonTickets.weekShare(160, 16) > 10, "people buy early");
        assertEquals(0, SeasonTickets.weekShare(0, 5));
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club club = world.club(0);
        club.setClubBalance(new BigDecimal("10"));
        AnnualMeetingRecord r = new AnnualMeetingRecord();
        r.setClubId(club.getId());
        r.setSeasonYear(1888);
        r.setPlace(2);
        r.setLeagueSize(12);
        r.setSeasonTicketPence(36);
        world.game.getAnnualMeetings().add(r);
        LocalDateTime may = LocalDateTime.of(1889, 5, 1, 10, 0);
        assertEquals(1, SeasonTickets.bookAll(world.game, 1888, may));
        AdmissionChoice c = club.getAdmissionChoice();
        int target = c.getTicketTarget();
        int first = c.getTicketHolders();
        assertTrue(target > 0 && first > 0 && first < target, first + " of " + target);
        assertEquals(0, SeasonTickets.weekly(world.game, may.plusDays(3), null), "not before a week");
        int weeks = 0;
        for (LocalDateTime d = may.plusDays(1); !d.toLocalDate().isAfter(LocalDate.of(1889, 10, 1)); d = d.plusDays(1)) {
            weeks += SeasonTickets.weekly(world.game, d, null);
        }
        assertEquals(target, c.getTicketHolders(), "all sold by the opening day");
        assertTrue(weeks >= 10, "weekly over the summer: " + weeks);
        assertEquals(0, new BigDecimal("10").add(SeasonTickets.money(target, 36)).compareTo(club.getClubBalance()),
                "every week's money booked: " + club.getClubBalance());
        String line = SeasonTickets.weekLine(12, 100, target, 36);
        assertTrue(line.contains("12") && !line.contains("{"), line);
        assertTrue(SeasonTickets.clubFact(club, LocalDate.of(1889, 10, 5)).contains(Integer.toString(target)));
    }

    @Test
    void holdersPassTheGateFreeSoAttendanceAndGateMoneyAgree() {
        int holders = 120;
        int crowd = 0;
        int paying = 0;
        for (long d = GateBook.SELLING_DAYS - 1; d >= 0; d--) {
            int sold = 300;
            int pay = SeasonTickets.payingToday(sold, holders, d);
            paying += pay;
            crowd += pay;
        }
        crowd += holders; // on the day the holders come in
        assertEquals(GateBook.SELLING_DAYS * 300, crowd, "the holders replace buyers one for one");
        assertEquals(paying, crowd - holders, "only the paying are money at the turnstile");

        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        home.setAdmissionChoice(new AdmissionChoice());
        home.getAdmissionChoice().setTickets(1889, 80, 60);
        Match tie = new Match();
        tie.setMatchType(Match.CUP_MATCH);
        tie.setHomeClubId(home.getId());
        tie.setCharity("the Infirmary");
        tie.setMatchDateTime(LocalDateTime.of(1889, 9, 14, 15, 0));
        assertEquals(0, SeasonTickets.holdersAt(home, tie), "without the perk holders pay at a charity tie");
        assertEquals(0, SeasonTickets.charityDue(world.game, home, tie).signum());
        home.getAdmissionChoice().setTicketPerks(false, true);
        assertEquals(80, SeasonTickets.holdersAt(home, tie), "the perk lets them in");
        BigDecimal due = SeasonTickets.charityDue(world.game, home, tie);
        assertTrue(due.signum() > 0, "the club pays the charity for them");
        ClubEconomy e = ClubEconomies.of(world.game, home, tie.getMatchDateTime().toLocalDate());
        assertEquals(0, ClubEconomy.pounds(80 * GatePrice.matchPence(home, e, tie)).setScale(2,
                java.math.RoundingMode.HALF_UP).compareTo(due));
    }

    @Test
    void anAiCommitteePricesBandAndPerksByTheSameRule() {
        EngineTestWorld world = new EngineTestWorld(application, 3);
        Club plain = world.club(0);
        Club built = world.club(1);
        built.getStadium().getBuilt().add(new GroundBuilt(GroundWorks.STAND, "north", 1888, 800));
        Club charitable = world.club(2);
        CharityRecord rec = new CharityRecord();
        rec.setSeason(1888);
        rec.getAccepted().add(charitable.getId());
        world.game.getCharityRecords().add(rec);
        LocalDate day = LocalDate.of(1889, 4, 27);
        for (Club c : world.clubs) {
            AnnualMeetingRecord r = new AnnualMeetingRecord();
            r.setClubId(c.getId());
            r.setSeasonYear(1888);
            r.setPlace(c == plain ? 12 : 6);
            r.setLeagueSize(12);
            SeasonTickets.propose(world.game, c, r, day);
            world.game.getAnnualMeetings().add(r);
            assertEquals(r.getSeasonTicketBand(), r.getSeasonTicketCommitteeBand(), "an AI sells on its view");
            assertEquals(SeasonTickets.bandOf(ClubEconomies.of(world.game, c, day), r.getSeasonTicketPence()),
                    r.getSeasonTicketBand());
            assertEquals(c == built, r.isSeasonTicketStand(), c.getName() + " stand seats");
            assertEquals(c == charitable, r.isSeasonTicketCharity(), c.getName() + " charity ties");
        }
        assertEquals(SeasonTickets.BAND_CHEAP,
                com.rndmodgames.futtoboru.engine.season.AnnualMeeting.find(world.game, plain.getId(), 1888)
                        .getSeasonTicketBand(), "a poor season: the cheap band");
        assertEquals(3, SeasonTickets.bookAll(world.game, 1888, LocalDateTime.of(1889, 5, 1, 10, 0)));
        AdmissionChoice b = built.getAdmissionChoice();
        assertTrue(b.isTicketsStand() && !b.isTicketsCharity());
        assertEquals(SeasonTickets.pricePence(SeasonTickets.propose(built,
                ClubEconomies.of(world.game, built, day), 6, 12).pence(), true, false), b.getTicketPence(),
                "the stand price is what the holders pay");
        assertTrue(charitable.getAdmissionChoice().isTicketsCharity());
    }
}

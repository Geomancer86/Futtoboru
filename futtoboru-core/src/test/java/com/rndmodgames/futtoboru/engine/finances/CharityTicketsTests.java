package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.AdmissionChoice;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.cup.CharityCupData;
import com.rndmodgames.futtoboru.engine.cup.CharityCupData.Rules;
import com.rndmodgames.futtoboru.engine.fans.Supporters;

/**
 * CHARITY-01: the season-ticket extras: holders at cup and friendly matches by the era's flags, the refund when many
 * home League matches were postponed, and the supporters' view of the price against the club's stature.
 */
class CharityTicketsTests extends BaseTest {

    private static final Rules RULES = CharityCupData.DEFAULTS;

    private static Match home(EngineTestWorld world, Club home, int type, boolean charity) {
        Match m = new Match();
        m.setId(world.game.getIdAllocator().nextId());
        m.setMatchType(type);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(world.club(1).getId());
        m.setMatchDateTime(LocalDateTime.of(1889, 10, 5, 15, 0));
        if (charity) {
            m.setCharity("the Test infirmary");
        }
        return m;
    }

    @Test
    void theEraFlagsDecideWhetherHoldersPassTheGateOfCupAndFriendlyMatches() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club club = world.club(0);
        club.setAdmissionChoice(new AdmissionChoice());
        club.getAdmissionChoice().setTickets(1889, 100, 36);
        Match cup = home(world, club, Match.CUP_MATCH, false);
        Match friendly = home(world, club, Match.FRIENDLY_MATCH, false);
        assertEquals(0, SeasonTickets.holdersAt(club, cup), "no flag set at the sale: only the League");
        assertEquals(0, SeasonTickets.holdersAt(club, friendly));
        club.getAdmissionChoice().setTicketAdmits(true, false);
        assertEquals(100, SeasonTickets.holdersAt(club, cup), "cup flag");
        assertEquals(0, SeasonTickets.holdersAt(club, friendly));
        club.getAdmissionChoice().setTicketAdmits(false, true);
        assertEquals(0, SeasonTickets.holdersAt(club, cup));
        assertEquals(100, SeasonTickets.holdersAt(club, friendly), "friendly flag");
        club.getAdmissionChoice().setTicketAdmits(true, true);
        assertEquals(0, SeasonTickets.holdersAt(club, home(world, club, Match.CUP_MATCH, true)),
                "a charity cup gate is the charity's: holders pay");
        Match away = home(world, world.club(1), Match.CUP_MATCH, false);
        assertEquals(0, SeasonTickets.holdersAt(club, away), "not at another club's ground");
        Match neutral = home(world, club, Match.CUP_MATCH, false);
        neutral.setVenue("Kennington Oval");
        assertEquals(0, SeasonTickets.holdersAt(club, neutral), "not at a neutral ground");
    }

    @Test
    void theSaleKeepsTheEraFlagsOnTheClubsTickets() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club club = world.club(0);
        club.setClubBalance(BigDecimal.TEN);
        AnnualMeetingRecord r = new AnnualMeetingRecord();
        r.setClubId(club.getId());
        r.setSeasonYear(1888);
        r.setSeasonTicketPence(36);
        world.game.getAnnualMeetings().add(r);
        SeasonTickets.bookAll(world.game, 1888, LocalDateTime.of(1889, 5, 1, 0, 0), null, null);
        assertTrue(club.getAdmissionChoice().isTicketsCup(), "the default: cup yes");
        assertTrue(!club.getAdmissionChoice().isTicketsFriendly(), "the default: friendly no");
    }

    @Test
    void manyPostponedHomeLeagueMatchesRefundPartOfThePriceOnceThePlayerClubIsTold() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club club = world.club(0);
        club.setClubBalance(new BigDecimal("100"));
        club.setSeasonExpenditure(BigDecimal.ZERO);
        club.setMonthExpenditure(BigDecimal.ZERO);
        club.setAdmissionChoice(new AdmissionChoice());
        club.getAdmissionChoice().setTickets(1888, 200, 60);
        for (int i = 0; i < 4; i++) { // 4 postponed home League matches in the 1888 season, a 5th away and one cup
            Match m = home(world, club, Match.LEAGUE_MATCH, false);
            m.setMatchDateTime(LocalDateTime.of(1889, 1, 5 + i, 15, 0));
            m.setPostponements(1);
            club.getPlayedMatches().add(m);
        }
        Match away = home(world, world.club(1), Match.LEAGUE_MATCH, false);
        away.setMatchDateTime(LocalDateTime.of(1889, 1, 20, 15, 0));
        away.setPostponements(2);
        club.getPlayedMatches().add(away);
        assertEquals(4, SeasonTickets.postponedHome(club, 1888));
        BigDecimal paid = SeasonTickets.refund(world.game, club, club.getAdmissionChoice(), 1888, RULES,
                LocalDateTime.of(1889, 5, 1, 0, 0), null);
        // 4 postponed, after 3: (4 - 3 + 1) x 5% = 10% of 200 x 5s (= 60d) = 10% of £50
        assertEquals(0, new BigDecimal("5.00").compareTo(paid), paid.toString());
        assertEquals(0, new BigDecimal("95.00").compareTo(club.getClubBalance()));
        assertEquals(0, new BigDecimal("5.00").compareTo(club.getSeasonExpenditure()));
        // fewer than the threshold: nothing
        Club other = world.club(1);
        other.setClubBalance(new BigDecimal("100"));
        other.setSeasonExpenditure(BigDecimal.ZERO);
        other.setMonthExpenditure(BigDecimal.ZERO);
        other.setAdmissionChoice(new AdmissionChoice());
        other.getAdmissionChoice().setTickets(1888, 200, 60);
        assertEquals(0, BigDecimal.ZERO.compareTo(SeasonTickets.refund(world.game, other, other.getAdmissionChoice(), 1888,
                RULES, LocalDateTime.of(1889, 5, 1, 0, 0), null)));
        // and the cap
        Rules capped = new Rules(28, 7, 7, 2, 3, 1, 4, 1, 1, 240, true, false, 1, 20, 25, 135, 85, 2, 1);
        BigDecimal most = SeasonTickets.refund(world.game, club, club.getAdmissionChoice(), 1888, capped,
                LocalDateTime.of(1889, 5, 1, 0, 0), null);
        assertEquals(0, new BigDecimal("12.50").compareTo(most), "capped at 25% of £50");
    }

    @Test
    void thePriceAgainstTheStatureMovesTheSupportersMoodAndASaleAppliesIt() {
        // a fair price for a middling club (stature 50): the usual x 1.0; the bands are 85% and 135% of it
        assertEquals(0, SeasonTickets.moodDelta(RULES, 60, 60, 50));
        assertEquals(-RULES.moodDear(), SeasonTickets.moodDelta(RULES, 90, 60, 50), "dear");
        assertEquals(RULES.moodCheap(), SeasonTickets.moodDelta(RULES, 36, 60, 50), "cheap");
        // the same price weighs less on a great club than on a small one
        assertTrue(SeasonTickets.moodDelta(RULES, 75, 60, 90) >= SeasonTickets.moodDelta(RULES, 75, 60, 5));
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club club = world.club(0);
        club.setStature(5.0);
        club.setClubBalance(BigDecimal.TEN);
        club.getStadium().setCapacity(10000);
        AnnualMeetingRecord r = new AnnualMeetingRecord();
        r.setClubId(club.getId());
        r.setSeasonYear(1888);
        r.setSeasonTicketPence(180); // 15s for a small club
        world.game.getAnnualMeetings().add(r);
        int mood = Supporters.of(club).getMood();
        SeasonTickets.bookAll(world.game, 1888, LocalDateTime.of(1889, 5, 1, 0, 0), null, null);
        assertEquals(mood - RULES.moodDear(), Supporters.of(club).getMood(), "a dear ticket sours the holders");
        assertEquals(SeasonTickets.CAUSE_DEAR, Supporters.of(club).getCauses().get(0).getCause());
    }
}

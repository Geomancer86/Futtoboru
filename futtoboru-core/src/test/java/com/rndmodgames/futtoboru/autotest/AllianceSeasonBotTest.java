package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.season.AnnualMeeting;
import com.rndmodgames.futtoboru.engine.season.FoundingRule;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ALL-01c: {@link PlayerBot} at Nottingham Forest from the new game into 1890-91, every invariant checked daily (one
 * league per club among them): the Alliance founded in 1889 completes 1889-90 with its own table and champion, holds
 * its meeting after the League's, and both leagues' 1890-91 seasons are generated from their members.
 */
@Tag("slow")
class AllianceSeasonBotTest extends BaseTest {

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void bothLeaguesCompleteTheirSeasonsAndTheAllianceMeetsAfterTheLeague() {
        GameplayRun.Plan p = GameplayRun.Plan.of(1888L);
        p.strategy.clubDataId = "nottingham-forest";
        p.days = 900; // 1 April 1888 to mid-September 1890
        GameplayRun run = GameplayRun.play(p);
        SaveGame g = run.bot.game();

        League alliance = Leagues.byDataId(g, FoundingRule.ALLIANCE);
        League fl = Leagues.topOf(g, Leagues.ENGLAND_FL);
        assertNotNull(alliance, "the Alliance exists");
        assertNotNull(fl);
        assertTrue(Leagues.inTwoLeagues(g).isEmpty(), "a club in two leagues");

        CompetitionEdition a89 = edition(alliance, 1889);
        CompetitionEdition f89 = edition(fl, 1889);
        assertNotNull(a89, "the Alliance's 1889-90 season");
        assertNotNull(f89, "the League's 1889-90 season");
        assertFalse(a89.getFinalStandings().isEmpty(), "the Alliance's season completed with its table");
        assertNotNull(a89.getChampionsId(), "the Alliance has a champion");
        assertFalse(f89.getFinalStandings().isEmpty(), "the League's season completed");

        ReElection av = a89.getReElection();
        ReElection fv = f89.getReElection();
        assertNotNull(av, "the Alliance held a re-election");
        assertTrue(av.isHeld());
        assertTrue(!av.getRetiringIds().isEmpty() && av.getRetiringIds().size() <= 4,
                "its bottom four sought re-election (less any gone to the League): " + av.getRetiringIds());
        if (fv != null) {
            assertTrue(fv.isHeld());
            assertTrue(av.getMeeting().toLocalDate().isAfter(fv.getMeeting().toLocalDate()),
                    "the Alliance met after the League: " + av.getMeeting() + " / " + fv.getMeeting());
        }

        CompetitionEdition a90 = edition(alliance, 1890);
        CompetitionEdition f90 = edition(fl, 1890);
        assertNotNull(a90, "the Alliance's 1890-91 season is generated");
        assertNotNull(f90, "the League's 1890-91 season is generated");
        assertEquals(alliance.getLeagueClubs().size(), a90.getParticipantClubsIds().size(), "size follows members");
        assertTrue(alliance.getLeagueClubs().size() >= 6 && alliance.getLeagueClubs().size() <= 12,
                alliance.getLeagueClubs().size() + " Alliance clubs");
        for (Long id : a90.getParticipantClubsIds()) {
            assertFalse(f90.getParticipantClubsIds().contains(id), "a club in both 1890-91 seasons");
        }

        // ALL-01e probe: Sheffield Wednesday's books (a tenant at Olive Grove, £200 a year, outside the League)
        Club wednesday = null;
        for (Club c : g.getAllClubs()) {
            if (c != null && "sheffield-wednesday".equals(c.getDataId())) {
                wednesday = c;
            }
        }
        assertNotNull(wednesday);
        com.rndmodgames.futtoboru.system.Log.info(com.rndmodgames.futtoboru.system.Log.ENGINE_GAME,
                "ALL01E-PROBE " + books(g, wednesday, alliance));
        // seed 1888 measured: the £200 estimate cut to about £93-95 a year (GroundRent), Sept 1890 balance -£87
        // (was -£332 paying the full rent); outside both leagues (it declined the Alliance while in debt)
        java.math.BigDecimal rent = java.math.BigDecimal.ZERO;
        for (com.rndmodgames.futtoboru.data.ClubExpenses e : wednesday.getExpensesHistory()) {
            if (e != null && e.getPeriodStart() != null && e.getPeriodStart().getYear() == 1889
                    && e.getPeriodStart().getMonthValue() >= 9) {
                rent = rent.add(e.getStadiumRent());
            }
        }
        assertTrue(rent.compareTo(new java.math.BigDecimal("100")) < 0, "Olive Grove's rent bears on the gates: " + rent);
        assertTrue(wednesday.getClubBalance().compareTo(new java.math.BigDecimal("-150")) > 0,
                "a frugal club outside the League is not sunk by its rent: " + books(g, wednesday, alliance));

        Club own = g.getCurrentClub();
        if (own != null && a89.getParticipantClubsIds().contains(own.getId())) {
            AnnualMeetingRecord r = AnnualMeeting.find(g, own.getId(), 1889);
            assertNotNull(r, "the player's Alliance club held its annual meeting");
            assertEquals(alliance.getName(), r.getLeagueName());
        }
    }

    /** One line per football year (May-April): gates by kind, subscriptions, rent, wages, all costs; then today. */
    static String books(SaveGame g, Club club, League alliance) {
        StringBuilder sb = new StringBuilder(club.getName()).append(Leagues.lists(alliance, club) ? " (Alliance)" : "");
        for (int year = 1888; year <= 1890; year++) {
            java.time.LocalDateTime from = java.time.LocalDateTime.of(year, 5, 1, 0, 0);
            java.time.LocalDateTime to = from.plusYears(1);
            java.math.BigDecimal league = java.math.BigDecimal.ZERO;
            java.math.BigDecimal friendly = java.math.BigDecimal.ZERO;
            int leagueGames = 0;
            int friendlies = 0;
            for (com.rndmodgames.futtoboru.data.MatchIncome i : club.getMatchIncomes()) {
                if (i == null || i.getMatchDate() == null || i.getMatchDate().isBefore(from) || !i.getMatchDate().isBefore(to)) {
                    continue;
                }
                if (i.getMatchType() != null && i.getMatchType() == com.rndmodgames.futtoboru.data.Match.LEAGUE_MATCH) {
                    league = league.add(i.getTicketRevenue());
                    leagueGames++;
                } else {
                    friendly = friendly.add(i.getTicketRevenue());
                    friendlies++;
                }
            }
            java.math.BigDecimal subs = java.math.BigDecimal.ZERO;
            java.math.BigDecimal rent = java.math.BigDecimal.ZERO;
            java.math.BigDecimal wages = java.math.BigDecimal.ZERO;
            java.math.BigDecimal costs = java.math.BigDecimal.ZERO;
            for (com.rndmodgames.futtoboru.data.ClubExpenses e : club.getExpensesHistory()) {
                if (e == null || e.getPeriodStart() == null || e.getPeriodStart().isBefore(from)
                        || !e.getPeriodStart().isBefore(to)) {
                    continue;
                }
                subs = subs.add(e.getSubscriptions());
                rent = rent.add(e.getStadiumRent());
                wages = wages.add(e.getPlayerWages());
                costs = costs.add(e.getTotalExpenses());
            }
            sb.append(" | ").append(year).append(": league gates ").append(league).append(" (").append(leagueGames)
                    .append("), other gates ").append(friendly).append(" (").append(friendlies).append("), subs ")
                    .append(subs).append(", rent ").append(rent).append(", men's wages ").append(wages)
                    .append(", costs ").append(costs);
        }
        int paid = 0;
        for (com.rndmodgames.futtoboru.data.PlayerContract c : club.getPlayerContracts()) {
            if (c != null && !c.isAmateur() && c.getWeeklyWage() != null && c.getWeeklyWage().signum() > 0) {
                paid++;
            }
        }
        return sb.append(" | ").append(g.getGameDate().toLocalDate()).append(" balance ").append(club.getClubBalance())
                .append(", paid men ").append(paid).append(" of ").append(club.getPlayers().size()).toString();
    }

    private static CompetitionEdition edition(League league, int year) {
        for (CompetitionEdition e : league.getEditions()) {
            if (e != null && e.getStartDate() != null && e.getStartDate().getYear() == year) {
                return e;
            }
        }
        return null;
    }
}

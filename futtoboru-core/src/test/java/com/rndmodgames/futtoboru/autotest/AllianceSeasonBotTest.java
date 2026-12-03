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
        p.dismissalsPerSeason = 12; // two leagues hold annual meetings now (about 24 clubs judged); not this test's subject
        GameplayRun run = GameplayRun.play(p);
        SaveGame g = run.bot.game();

        League alliance = Leagues.byDataId(g, FoundingRule.ALLIANCE);
        League fl = Leagues.footballLeague(g);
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

        Club own = g.getCurrentClub();
        if (own != null && a89.getParticipantClubsIds().contains(own.getId())) {
            AnnualMeetingRecord r = AnnualMeeting.find(g, own.getId(), 1889);
            assertNotNull(r, "the player's Alliance club held its annual meeting");
            assertEquals(alliance.getName(), r.getLeagueName());
        }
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

package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.engine.season.LeagueFoundingDay;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.newgame.Detail;
import com.rndmodgames.futtoboru.system.newgame.DetailPresets;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetail;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * LD-05 (D73): applications and offers read the league-detail resolver's playable dial: a club of an AI-only level is
 * never listed, applied to, offered or approached; the Historical world lists every English opening as before.
 */
@Tag("slow") // D111: 18 s, over the 2 s of a per-merge test
class PlayableGateJobsTests extends JobGameTestBase {

    private void englandAiOnly() {
        WorldOptions.recordLeagueDetail(game, DetailPresets.TIERS, Map.of("england", Detail.SQUADS));
    }

    private JobOpening anEnglishOpening() {
        becomeJobSeeker();
        List<JobOpening> listed = jobs.getAvailableJobs(manager);
        assertFalse(listed.isEmpty(), "the board lists English posts");
        return listed.get(0);
    }

    @Test
    void theHistoricalWorldListsEveryOpening() {
        becomeJobSeeker();
        long open = game.getActiveJobOpenings().stream()
                .filter(j -> j.isAcceptingApplications(game.getGameDate())
                        && game.getClubById(j.getClubId()).isPositionVacant(j.getProfessionId()))
                .count();
        assertTrue(open > 0);
        assertEquals(open, jobs.getAvailableJobs().size(), "no English post hidden in the Historical world");
        for (JobOpening job : jobs.getAvailableJobs()) {
            assertTrue(jobs.playerMayHold(game.getClubById(job.getClubId())));
        }
    }

    @Test
    void anAiOnlyLevelIsNotListedAndTakesNoApplication() {
        JobOpening opening = anEnglishOpening();
        englandAiOnly();
        assertFalse(jobs.getAvailableJobs().isEmpty(), "Welsh and Irish posts stay");
        for (JobOpening job : jobs.getAvailableJobs()) {
            assertFalse("england".equals(game.getClubById(job.getClubId()).getCountry().getDataId()),
                    "England made AI only: no English post on the board");
        }
        assertNull(jobs.applyForJob(owner, opening), "no application to an AI-only level");
        assertTrue(jobs.getPlayerApplications(owner).isEmpty());
        assertTrue(game.getActiveJobOpenings().contains(opening), "the post stays open for the AI men");
    }

    @Test
    void anAiOnlyLevelMakesNoOfferOrApproach() {
        JobOpening opening = anEnglishOpening();
        englandAiOnly();
        assertNull(jobs.makeOffer(opening, owner), "no offer to the player");
        assertNull(jobs.makeApproach(opening, owner, Approaches.WHY_NAME, "x"), "no approach letter");
        assertTrue(jobs.getPlayerOffers(owner).isEmpty());
        WorldOptions.recordLeagueDetail(game, DetailPresets.TIERS, Map.of());
        assertNotNull(jobs.makeOffer(opening, owner), "back in the Historical world the club may offer");
    }

    @Test
    void scotlandIsPlayableInAnEnglishCareerUnlessMadeAiOnly() {
        Club scottish = new Club();
        scottish.setName("Test Thistle");
        scottish.setCountry(DatabaseLoader.getInstance().getCountryByDataId("scotland"));
        // FIX-LDSTART: the Historical world reproduces today: Scottish posts are open to an English career
        assertTrue(LeagueDetail.playable(game, scottish));
        assertTrue(jobs.playerMayHold(scottish));
        assertEquals("", LeagueDetail.whyNotPlayable(game, scottish));
        Club english = new Club();
        english.setCountry(DatabaseLoader.getInstance().getCountryByDataId("england"));
        assertTrue(LeagueDetail.playable(game, english));
        // a hand change makes Scotland AI only: the why line says so
        WorldOptions.recordLeagueDetail(game, DetailPresets.TIERS, Map.of("scotland", Detail.SQUADS));
        assertFalse(jobs.playerMayHold(scottish));
        String why = LeagueDetail.whyNotPlayable(game, scottish);
        assertTrue(why.contains("AI only") && why.contains("Scotland"), why);
        // a career started in Scotland (SCOT-PLAY-1): the recorded start wins over the preset row
        WorldOptions.recordLeagueDetail(game, DetailPresets.TIERS, Map.of());
        WorldOptions.recordStartCountry(game, "scotland");
        assertTrue(LeagueDetail.playable(game, scottish), "a Scottish career keeps its Scottish clubs");
        assertTrue(LeagueDetail.playable(game, english), "England stays playable by its row");
    }

    @Test
    void anEnglishCareersBoardListsAScottishOpening() {
        // the English career reaches 1890-91: the Scottish League is founded on 30 April 1890 and its clubs enter
        LeagueFoundingDay.Context ctx = new LeagueFoundingDay.Context(game, DatabaseLoader.getInstance(),
                application.random(), null);
        game.setGameDate(LocalDateTime.of(1890, 4, 30, 0, 0));
        // DC-03c: a league founds only in a country the career ticked; this English career ticked Scotland too
        game.getSelectedCountries().add(DatabaseLoader.getInstance().getCountryByDataId("scotland"));
        League sl = null;
        for (League l : LeagueFoundingDay.daily(ctx, game.getGameDate())) {
            sl = "scottish-league".equals(l.getDataId()) ? l : sl;
        }
        assertNotNull(sl, "the Scottish League is founded");
        for (Club club : sl.getLeagueClubs()) {
            staff.leavePost(club, manager); // a Scottish secretary's post falls vacant
        }
        becomeJobSeeker();
        boolean scottish = false;
        for (JobOpening job : jobs.getAvailableJobs()) {
            Club club = game.getClubById(job.getClubId());
            scottish |= club.getCountry() != null && "scotland".equals(club.getCountry().getDataId());
        }
        assertTrue(scottish, "FIX-LDSTART: a Scottish post is on an English career's board, as before LD-05");
    }
}

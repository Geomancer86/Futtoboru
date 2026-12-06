package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.newgame.Detail;
import com.rndmodgames.futtoboru.system.newgame.DetailPresets;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetail;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * LD-05 (D73): applications and offers read the league-detail resolver's playable dial: a club of an AI-only level is
 * never listed, applied to, offered or approached; the Historical world lists every English opening as before.
 */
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
    void scotlandIsAiOnlyInAnEnglishCareerWithAWhyLine() {
        Club scottish = new Club();
        scottish.setName("Test Thistle");
        scottish.setCountry(DatabaseLoader.getInstance().getCountryByDataId("scotland"));
        assertFalse(LeagueDetail.playable(game, scottish));
        assertFalse(jobs.playerMayHold(scottish));
        String why = LeagueDetail.whyNotPlayable(game, scottish);
        assertTrue(why.contains("AI only") && why.contains("Scotland"), why);
        Club english = new Club();
        english.setCountry(DatabaseLoader.getInstance().getCountryByDataId("england"));
        assertTrue(LeagueDetail.playable(game, english));
        assertEquals("", LeagueDetail.whyNotPlayable(game, english));
        // a career started in Scotland (SCOT-PLAY-1): its own country is playable, the recorded start wins
        WorldOptions.recordStartCountry(game, "scotland");
        assertTrue(LeagueDetail.playable(game, scottish), "a Scottish career keeps its Scottish clubs");
        assertTrue(LeagueDetail.playable(game, english), "England stays playable by its row");
    }
}

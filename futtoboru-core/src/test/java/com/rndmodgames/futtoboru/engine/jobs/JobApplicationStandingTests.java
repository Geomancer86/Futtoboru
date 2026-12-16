package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.ApplicationStatus;
import com.rndmodgames.futtoboru.data.jobs.JobApplication;
import com.rndmodgames.futtoboru.data.jobs.JobConstants;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;

/**
 * BUG-10: every job application succeeded ({@code calculateMinReputation} returned null). Now a club asks a man of
 * its standing: a leading club turns a small-club secretary down with a reason, a small club takes him, and AI clubs
 * appoint by the same rule (D31).
 */
@Tag("slow") // D111: 16 s, over the 2 s of a per-merge test
class JobApplicationStandingTests extends JobGameTestBase {

    private Club standing(String dataId, String standing) {
        Club club = DatabaseLoader.getInstance().getClubByDataId(dataId);
        CommitteeManager.ensure(game, club, Futtoboru.randomOf(application)).setStanding(standing);
        return club;
    }

    private List<Message> refusals() {
        return game.getAllMessages().stream().filter(m -> JobManager.MSG_REFUSED_STANDING.equals(m.getMessageType()))
                .collect(Collectors.toList());
    }

    @Test
    void theStandingAClubAsks() {
        assertEquals(JobConstants.MIN_REPUTATION_LEADING, JobManager.minStanding(game, standing("bolton-wanderers", "leading")));
        assertEquals(JobConstants.MIN_REPUTATION_MIDDLING, JobManager.minStanding(game, standing("derby-county", "middling")));
        assertNull(JobManager.minStanding(game, standing("stoke", "small")));
        // before the League is formed a club has no table of sizes: "small"
        Club fresh = DatabaseLoader.getInstance().getClubByDataId("accrington");
        fresh.setCommittee(null);
        assertEquals("small", CommitteeManager.standingOf(game, fresh));
    }

    @Test
    void aSmallClubSecretaryIsRefusedByALeadingClubWithAReason() throws java.io.IOException {
        becomeJobSeeker();
        owner.setReputation(50); // a small club's secretary
        Club bolton = standing("bolton-wanderers", "leading");
        JobOpening job = opening("bolton-wanderers", manager);
        assertNotNull(job);

        JobApplication application = jobs.applyForJob(owner, job);
        assertNotNull(application);
        assertEquals(ApplicationStatus.REJECTED, application.getStatus(), "every application succeeded");
        assertEquals(JobConstants.MIN_REPUTATION_LEADING, job.getMinReputation());
        assertTrue(jobs.getPlayerOffers(owner).isEmpty(), "no offer");
        List<Message> letters = refusals();
        assertEquals(1, letters.size(), "the reason, in a letter");
        assertTrue(letters.get(0).getTitle().contains(bolton.getName()));
        assertTrue(letters.get(0).getPlainTextMessage().contains(bolton.getName()));
        assertTrue(letters.get(0).getPlainTextMessage().contains(String.valueOf(JobConstants.MIN_REPUTATION_LEADING)));
        LanguageBundleKeysTest.assertKeyInAllBundles("job_refused_standing");
        LanguageBundleKeysTest.assertKeyInAllBundles("job_refused_standing_title");
    }

    @Test
    void aClubOfHisStandingMakesAnOffer() {
        becomeJobSeeker();
        owner.setReputation(50);
        standing("bolton-wanderers", "small");
        JobApplication application = jobs.applyForJob(owner, opening("bolton-wanderers", manager));
        assertEquals(ApplicationStatus.OFFER_RECEIVED, application.getStatus());
        assertTrue(refusals().isEmpty());

        standing("derby-county", "leading");
        owner.setReputation(JobConstants.MIN_REPUTATION_LEADING); // a man of standing
        assertEquals(ApplicationStatus.OFFER_RECEIVED, jobs.applyForJob(owner, opening("derby-county", manager)).getStatus());
    }

    @Test
    void anAiLeadingClubAppointsOnlyAManOfItsStanding() {
        Club bolton = standing("bolton-wanderers", "leading");
        // an out-of-work manager of no standing is passed over
        Person nobody = new Person();
        nobody.setName("Low");
        nobody.setLastname("Standing");
        nobody.setPrimaryProfession(manager);
        nobody.setReputation(30);
        game.assignId(nobody);
        game.getAllPersons().add(nobody);

        Person appointed = staff.appointCandidate(bolton, manager, Futtoboru.randomOf(application).fork("test"));
        assertNotNull(appointed);
        assertTrue(appointed != nobody, "not the man of no standing");
        assertTrue(appointed.getReputation() >= JobConstants.MIN_REPUTATION_LEADING, "standing " + appointed.getReputation());
        assertEquals(appointed.getId(), bolton.getStaffId(manager.getId()));
    }
}

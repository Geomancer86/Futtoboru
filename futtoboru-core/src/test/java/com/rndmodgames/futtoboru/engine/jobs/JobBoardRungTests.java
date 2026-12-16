package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.jobs.ApplicationStatus;
import com.rndmodgames.futtoboru.data.jobs.JobApplication;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.engine.club.PostAdvert;
import com.rndmodgames.futtoboru.engine.club.RoleTitles;
import com.rndmodgames.futtoboru.engine.club.TopPost;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MGR-08 (D73): in a new 1888-89 game the job board lists each club's top post under its rung's title with its powers
 * in words; no manager's post before England reaches that rung; a secretary's application one rung up is taken, two
 * rungs up refused (with the reason) unless he has the name for it.
 */
@Tag("slow") // D111: 14 s, over the 2 s of a per-merge test
class JobBoardRungTests extends JobGameTestBase {

    @Test
    void aSecretaryManagersPostIsAdvertisedPastTheClubsRungWithItsPowers() {
        JobOpening wolves = opening("wolverhampton-wanderers", manager);
        assertNotNull(wolves, "Wolves advertise their top post");
        Club club = game.getClubById(wolves.getClubId());
        assertEquals("Secretary-manager", RoleTitles.postName(game, club, manager));
        String line = PostAdvert.line(game, club);
        assertTrue(line.contains(LanguageModLoader.getValue("mgr08_power_sign")), line);
        assertTrue(line.startsWith("Decides: "), line);
        assertFalse(line.contains("mgr08_"), "no raw key: " + line);
    }

    @Test
    void noManagersPostBeforeTheRungAndSecretaryPostsDecideNothingAlone() {
        boolean sawSecretary = false;
        for (JobOpening job : jobs.getAvailableJobs()) {
            Club club = game.getClubById(job.getClubId());
            String rung = TopPost.rungToday(game, club);
            assertFalse("manager".equals(rung), "no manager's post in England in 1888: " + club.getName());
            if ("secretary".equals(rung)) {
                sawSecretary = true;
                assertEquals("Secretary", RoleTitles.postName(game, club, manager));
                assertTrue(PostAdvert.line(game, club).startsWith(LanguageModLoader.getValue("mgr08_decides_none")));
            }
        }
        assertTrue(sawSecretary, "some clubs are still on the secretary's rung in 1888");
    }

    @Test
    void aSecretaryMayApplyOneRungUpButNotTwoWithoutAName() throws java.io.IOException {
        becomeJobSeeker();
        owner.setContractTitle("secretary");
        owner.setReputation(40);
        Club up = null;
        Club skip = null;
        for (JobOpening job : jobs.getAvailableJobs()) {
            Club club = game.getClubById(job.getClubId());
            if (JobManager.minStanding(game, club) == null) {
                if (up == null) {
                    up = club;
                } else if (skip == null) {
                    skip = club;
                }
            }
        }
        assertNotNull(skip, "two small clubs advertise");
        up.setRung("secretary-manager");
        skip.setRung("manager");

        JobApplication one = jobs.applyForJob(owner, jobs.getOpenOpening(up, manager));
        assertNotNull(one);
        assertEquals(ApplicationStatus.OFFER_RECEIVED, one.getStatus(), "one rung up is taken");

        int before = game.getAllMessages().size();
        JobApplication two = jobs.applyForJob(owner, jobs.getOpenOpening(skip, manager));
        assertNotNull(two);
        assertEquals(ApplicationStatus.REJECTED, two.getStatus(), "two rungs up without a name is refused");
        Message letter = game.getAllMessages().get(game.getAllMessages().size() - 1);
        assertTrue(game.getAllMessages().size() > before);
        assertEquals(LanguageModLoader.format("mgr08_refused_rung", skip.getName(), 40, PostAdvert.STEP_UP_STANDING),
                letter.getPlainTextMessage(), "the letter says why");
        assertNotNull(PostAdvert.reachLine(game, owner, skip), "the advert says it is out of reach");

        owner.setReputation(PostAdvert.STEP_UP_STANDING);
        assertTrue(PostAdvert.mayApply(game, owner, skip), "with the name he may step up two rungs");
        LanguageBundleKeysTest.assertKeyInAllBundles("mgr08_refused_rung");
        LanguageBundleKeysTest.assertKeyInAllBundles("mgr08_out_of_reach");
    }

    @Test
    void aiClubsPickNoManTwoRungsBelowWithoutAName() {
        Club bolton = DatabaseLoader.getInstance().getClubByDataId("bolton-wanderers");
        bolton.setRung("manager");
        for (com.rndmodgames.futtoboru.data.Person p : game.getAllPersons()) {
            if (p != owner && p.getCurrentClubId() == null && p.getPrimaryProfession() != null
                    && manager.getId().equals(p.getPrimaryProfession().getId())) {
                p.setContractTitle("secretary");
                p.setReputation(10);
            }
        }
        com.rndmodgames.futtoboru.data.Person pick = staff.pickCandidate(bolton, manager,
                com.rndmodgames.futtoboru.engine.random.RandomSource.seeded(7L));
        assertNotNull(pick);
        assertTrue(PostAdvert.mayApply(game, pick, bolton), "the pick may hold the post (D31)");
    }
}

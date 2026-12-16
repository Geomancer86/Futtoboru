package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.tables.person.PersonDisplay;
import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;
import com.rndmodgames.localization.LanguageModLoader;

/** D36-9b: the Job Board lists secretary posts only; AI clubs open and fill no other post; old managers stay. */
@Tag("slow") // D111: 14 s, over the 2 s of a per-merge test
class JobBoardSecretaryOnlyTests extends JobGameTestBase {

    @Test
    void theBoardListsSecretaryPostsOnly() {
        becomeJobSeeker();
        assertFalse(jobs.getAvailableJobs().isEmpty());
        for (JobOpening job : jobs.getAvailableJobs()) {
            assertEquals(manager.getId(), job.getProfessionId()); // "manager" is the secretary in this base class
        }
        for (JobOpening job : game.getActiveJobOpenings()) {
            assertEquals(manager.getId(), job.getProfessionId(), "no other post is advertised");
        }
    }

    @Test
    void aiClubsFillNoManagerPostAndTheOwnersStays() {
        Profession realManager = DatabaseLoader.getInstance().getProfessionByDataId(Profession.MANAGER);
        Club bolton = DatabaseLoader.getInstance().getClubByDataId("bolton-wanderers");
        passDays(60);
        assertNull(bolton.getStaffId(realManager.getId()), "nobody fills a manager post");
        assertEquals(owner.getId(), game.getCurrentClub().getStaffId(realManager.getId()), "an old save's manager stays");
        assertFalse(game.getActiveJobOpenings().stream().anyMatch(j -> realManager.getId().equals(j.getProfessionId())));
    }

    @Test
    void theOwnClubsSecretaryPostIsNeverAdvertised() {
        passDays(5);
        assertNull(opening(game.getCurrentClub().getDataId(), manager));
        assertTrue(staff.getVacantPositions(game.getCurrentClub()).isEmpty());
    }

    @Test
    void theOwnersPostReadsSecretary() throws java.io.IOException {
        assertEquals(LanguageModLoader.getValue("role_secretary_display"), PersonDisplay.postName(owner, owner));
        LanguageBundleKeysTest.assertKeyInAllBundles("role_secretary_display");
        LanguageBundleKeysTest.assertKeyInAllBundles("jobs_secretary_only_note");
    }
}

package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.ApplicationStatus;
import com.rndmodgames.futtoboru.data.jobs.JobApplication;
import com.rndmodgames.futtoboru.data.jobs.JobConstants;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.engine.career.AbroadMoves;
import com.rndmodgames.futtoboru.engine.career.CareerLanguages;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MGR-11 (D73): the job board's application and the AI secretaries' weighing read a man's name as the club abroad
 * hears it: a name that passes a club's standing at home falls short across an ocean, with a letter that says so, and
 * an AI man is weighed by the same rule (D31).
 */
@Tag("slow") // D111: 8 s, over the 2 s of a per-merge test
class AbroadJobTests extends JobGameTestBase {

    private Club abroad;
    private Country was;

    @AfterEach
    void restore() {
        if (abroad != null) {
            abroad.setCountry(was);
        }
    }

    /** an advertising club, its committee made a middling one (it asks a standing), moved to Argentina */
    private Club askingClubAbroad() {
        for (JobOpening job : jobs.getAvailableJobs()) {
            Club club = game.getClubById(job.getClubId());
            if (club != null && club.getCommittee() != null && jobs.playerMayHold(club)) {
                club.getCommittee().setStanding("middling");
                abroad = club;
                was = club.getCountry();
                club.setCountry(DatabaseLoader.getInstance()
                        .getCountryByDataId("argentina"));
                return club;
            }
        }
        return null;
    }

    @Test
    void aNameThatServesAtHomeFallsShortAbroadAndTheLetterSaysSo() throws java.io.IOException {
        becomeJobSeeker();
        // an Argentine without a spell in England applies to an English club (LD-05: English posts are the player's)
        owner.setCountry(DatabaseLoader.getInstance().getCountryByDataId("argentina"));
        owner.getSpells().clear();
        owner.setContractTitle("secretary");
        Club club = null;
        for (JobOpening job : jobs.getAvailableJobs()) {
            Club c = game.getClubById(job.getClubId());
            if (c != null && c.getCommittee() != null && jobs.playerMayHold(c)) {
                c.getCommittee().setStanding("middling");
                club = c;
                break;
            }
        }
        assertNotNull(club, "a club asking a standing advertises");
        int min = JobManager.minStandingFor(game, owner, JobManager.minStanding(game, club));
        owner.setReputation(Math.min(100, min + 5));
        assertTrue(AbroadMoves.fameAbroad(game, owner, club) < min, "heard at half across the ocean");

        int before = game.getAllMessages().size();
        JobApplication app = jobs.applyForJob(owner, jobs.getOpenOpening(club, manager));
        assertNotNull(app);
        assertEquals(ApplicationStatus.REJECTED, app.getStatus(), "short of the club's standing abroad");
        assertTrue(game.getAllMessages().size() > before);
        Message letter = game.getAllMessages().get(game.getAllMessages().size() - 1);
        assertTrue(letter.getPlainTextMessage().startsWith(LanguageModLoader.format("job_refused_standing",
                club.getName(), AbroadMoves.fameAbroad(game, owner, club), min)), "the letter names his name abroad");
        LanguageBundleKeysTest.assertKeyInAllBundles("mgr11_refused_foreign");
        LanguageBundleKeysTest.assertKeyInAllBundles("mgr11_abroad_fame");
        LanguageBundleKeysTest.assertKeyInAllBundles("mgr11_settle");
        LanguageBundleKeysTest.assertKeyInAllBundles("mgr11_foreign_closed");
    }

    @Test
    void anAiSecretaryIsWeighedByTheSameRuleAsThePlayer() {
        Club club = askingClubAbroad();
        assertNotNull(club);
        Club own = DatabaseLoader.getInstance().getClubByDataId("wolverhampton-wanderers");
        Person ai = new Person();
        ai.setCountry(DatabaseLoader.getInstance().getCountryByDataId("england"));
        ai.setReputation(JobConstants.MIN_REPUTATION_LEADING);
        ai.setCurrentClubId(own.getId());
        int atHome = SecretaryMoves.weighed(game, ai, own);
        int there = SecretaryMoves.weighedAt(game, ai, own, club);
        assertEquals(atHome - AbroadMoves.fameShort(game, ai, club) + CareerLanguages.fit(club, ai), there);
        assertTrue(there < atHome, "abroad he weighs less: " + there + " < " + atHome);
        // the player, the same man in the same chair, weighs the same
        owner.setCountry(ai.getCountry());
        owner.setReputation(ai.getReputation());
        owner.setLanguages(new java.util.ArrayList<>());
        owner.setCurrentClubId(own.getId());
        owner.getSpells().clear();
        ai.getSpells().clear();
        assertEquals(there, SecretaryMoves.weighedAt(game, owner, own, club));
    }
}

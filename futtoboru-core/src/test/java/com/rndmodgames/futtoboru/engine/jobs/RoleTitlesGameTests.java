package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.engine.club.RoleTitles;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.person.PersonDisplay;
import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;

/**
 * MGR-03 (D73): in a new 1888-89 game the job board's post, the player's post and an AI club's top post read the
 * club's rung today (Wolves: "Secretary-manager" from August 1885), not a fixed "Secretary".
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class RoleTitlesGameTests extends BaseTest {

    private SaveGame game;
    private Profession secretary;
    private Club wolves;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        application.getJobManager().setStaffDeparturePerDay(0.0);
        secretary = DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY);
        wolves = DatabaseLoader.getInstance().getClubByDataId("wolverhampton-wanderers");
        assertNotNull(wolves);
    }

    @Test
    void theJobBoardsPostUsesTheClubsRung() {
        application.getClubStaffManager().leavePost(wolves, secretary);
        application.getJobManager().updateJobOpenings();
        JobOpening post = null;
        for (JobOpening job : application.getJobManager().getAvailableJobs(wolves)) {
            post = secretary.getId().equals(job.getProfessionId()) ? job : post;
        }
        assertNotNull(post, "Wolves advertise their top post");
        assertEquals("Secretary-manager", RoleTitles.postName(game, wolves, secretary));
        Profession trainer = DatabaseLoader.getInstance().getProfessionByDataId(Profession.TRAINER);
        assertEquals(trainer.getName(), RoleTitles.postName(game, wolves, trainer), "other posts keep their name");
        // the same club before its sourced date reads as the lower rung (MGR-03b: once it has not latched the higher)
        LocalDateTime today = game.getGameDate();
        String latched = wolves.getRung();
        assertEquals("secretary-manager", latched, "MGR-03b: Wolves latched their rung");
        game.setGameDate(LocalDateTime.of(1885, 7, 1, 12, 0));
        try {
            assertEquals("Secretary-manager", RoleTitles.postName(game, wolves, secretary), "the latch never steps back");
            wolves.setRung(null);
            assertEquals("Secretary", RoleTitles.postName(game, wolves, secretary));
        } finally {
            game.setGameDate(today);
            wolves.setRung(latched);
        }
    }

    @Test
    void theOwnersAndAnAiClubsTopPostReadTheirClubsRung() throws java.io.IOException {
        Person owner = game.getOwner();
        Club mine = game.getCurrentClub();
        assertEquals(RoleTitles.shown(game, mine), PersonDisplay.postName(owner, owner, game));
        Person wolvesMan = StaffRoles.topPostOf(game, wolves);
        assertNotNull(wolvesMan, "Wolves have a man in their top post");
        assertEquals("Secretary-manager", PersonDisplay.postName(wolvesMan, owner, game), "AI clubs read the same (D31)");
        Person trainer = StaffRoles.trainerOf(game, wolves);
        if (trainer != null) {
            assertEquals(PersonDisplay.postName(trainer, owner), PersonDisplay.postName(trainer, owner, game));
        }
        assertTrue(game.getGameDate().getYear() >= 1888);
        LanguageBundleKeysTest.assertKeyInAllBundles("role_title_native");
        LanguageBundleKeysTest.assertKeyInAllBundles("topbar_owner_title");
        LanguageBundleKeysTest.assertKeyInAllBundles("jobs_top_post_note");
    }
}
